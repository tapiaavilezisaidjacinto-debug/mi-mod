package com.mimod;

import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.OwnableEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.living.LivingFallEvent;
import net.minecraftforge.event.server.ServerStoppedEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.*;

/** Las dos habilidades especiales, ejecutadas paso a paso cada tick. */
@Mod.EventBusSubscriber(modid = KatanaMod.MODID)
public final class KatanaSkills {
    private interface Skill {
        /** Devuelve false cuando termina. */
        boolean tick();
    }

    private static final List<Skill> ACTIVE = new ArrayList<>();
    /** Jugadores sin dano de caida: id -> tick del servidor en que caduca. */
    private static final Map<UUID, Integer> NO_FALL = new HashMap<>();

    public static void swallow(ServerPlayer owner) {
        ACTIVE.add(new Swallow(owner));
    }

    public static void heavensWrath(ServerPlayer owner) {
        NO_FALL.put(owner.getUUID(), owner.server.getTickCount() + 80);
        ACTIVE.add(new HeavensWrath(owner));
    }

    @SubscribeEvent
    public static void onTick(TickEvent.ServerTickEvent event) {
        if (event.phase == TickEvent.Phase.END) {
            ACTIVE.removeIf(skill -> !skill.tick());
            int now = event.getServer().getTickCount();
            NO_FALL.values().removeIf(until -> until < now);
        }
    }

    @SubscribeEvent
    public static void onFall(LivingFallEvent event) {
        if (NO_FALL.containsKey(event.getEntity().getUUID())) event.setCanceled(true);
    }

    @SubscribeEvent
    public static void onStop(ServerStoppedEvent event) {
        ACTIVE.clear();
        NO_FALL.clear();
    }

    private static boolean gone(ServerPlayer owner, ServerLevel level) {
        return !owner.isAlive() || owner.hasDisconnected() || owner.level() != level;
    }

    private static List<LivingEntity> enemies(ServerPlayer owner, ServerLevel level, AABB area) {
        return level.getEntitiesOfClass(LivingEntity.class, area, target ->
                target != owner && target.isAlive()
                        && !(target instanceof Player other && !owner.canHarmPlayer(other))
                        && !(target instanceof OwnableEntity pet && owner.getUUID().equals(pet.getOwnerUUID())));
    }

    private static void sound(ServerLevel level, Vec3 at, SoundEvent sound, float volume, float pitch) {
        level.playSound(null, at.x, at.y, at.z, sound, SoundSource.PLAYERS, volume, pitch);
    }

    /** Golondrina: anillos de viento que giran alrededor y cortan todo lo cercano. */
    private static final class Swallow implements Skill {
        private final ServerPlayer owner;
        private final ServerLevel level;
        private int age;

        private Swallow(ServerPlayer owner) {
            this.owner = owner;
            this.level = owner.serverLevel();
        }

        @Override
        public boolean tick() {
            if (gone(owner, level)) return false;
            double x = owner.getX(), y = owner.getY(), z = owner.getZ();
            double yaw = -Math.toRadians(owner.getYRot());

            if (age % 3 == 0 && age <= 12) {
                int step = age / 3;
                double[][] rings = {{1.0, 0.15, 0.25}, {1.3, -0.45, -0.35}, {1.1, 0.35, -0.55}, {0.6, 0, 0}, {1.4, -0.2, 0.5}};
                Vfx.ribbon(level, step % 2 == 0 ? ModParticles.RIBBON.get() : ModParticles.VORTEX.get(),
                        x, y + rings[step][0], z, yaw + step * 2.1, rings[step][1], rings[step][2]);
                sound(level, owner.position(), SoundEvents.PLAYER_ATTACK_SWEEP, 1.0F, 0.7F + step * 0.2F);
                level.sendParticles(ModParticles.SPARK.get(), x, y + 1.1, z, 18, 2.0, 0.6, 2.0, 0.15);

                for (LivingEntity target : enemies(owner, level, owner.getBoundingBox().inflate(4.5, 2.0, 4.5))) {
                    target.invulnerableTime = 0;
                    if (target.hurt(level.damageSources().playerAttack(owner), 5.0F)) {
                        target.knockback(0.35, owner.getX() - target.getX(), owner.getZ() - target.getZ());
                        Vfx.burst(level, ModParticles.FLARE.get(), target.getX(),
                                target.getY() + target.getBbHeight() * 0.6, target.getZ(), 0.8);
                    }
                }
            }
            return ++age <= 14;
        }
    }

    /** Ira del Cielo: salto, destello y caida que lanza una ola de fuego. */
    private static final class HeavensWrath implements Skill {
        private static final int SLAM = 14;
        private final ServerPlayer owner;
        private final ServerLevel level;
        private final Set<Integer> hit = new HashSet<>();
        private Vec3 origin;
        private Vec3 forward;
        private int age;
        private int wave = -1;

        private HeavensWrath(ServerPlayer owner) {
            this.owner = owner;
            this.level = owner.serverLevel();
        }

        private void launch(double x, double y, double z) {
            owner.setDeltaMovement(x, y, z);
            owner.hurtMarked = true;
        }

        @Override
        public boolean tick() {
            if (wave >= 0) return tickWave();
            if (gone(owner, level)) return false;
            double x = owner.getX(), y = owner.getY(), z = owner.getZ();

            if (age == 0) {
                launch(0, 1.05, 0);
                Vfx.burst(level, ModParticles.SHOCK.get(), x, y + 0.1, z, 3.0);
                sound(level, owner.position(), SoundEvents.TRIDENT_RIPTIDE_2, 1.0F, 1.0F);
            } else if (age < 10 && age % 2 == 0) {
                Vfx.ribbon(level, ModParticles.RIBBON.get(), x, y + 0.6, z, age * 0.9, 1.2, 0.5);
            } else if (age == 10) {
                Vfx.burst(level, ModParticles.FLARE.get(), x, y + 2.2, z, 2.6);
                sound(level, owner.position(), SoundEvents.TRIDENT_THUNDER, 0.6F, 1.6F);
            } else if (age == SLAM) {
                launch(0, -1.6, 0);
            }

            age++;
            if (age > SLAM + 2 && (owner.onGround() || age > 40)) impact();
            return true;
        }

        private void impact() {
            origin = owner.position();
            Vec3 look = owner.getLookAngle();
            forward = new Vec3(look.x, 0, look.z).normalize();
            if (forward.lengthSqr() < 0.01) forward = Vec3.directionFromRotation(0, owner.getYRot());
            wave = 0;

            Vfx.burst(level, ModParticles.FLARE.get(), origin.x, origin.y + 0.8, origin.z, 3.5);
            Vfx.burst(level, ModParticles.SHOCK.get(), origin.x, origin.y + 0.15, origin.z, 7.0);
            Vfx.burst(level, ModParticles.CRACK.get(), origin.x, origin.y + 0.03, origin.z, 4.0);
            level.sendParticles(ModParticles.EMBER.get(), origin.x, origin.y + 0.3, origin.z, 60, 2.0, 0.2, 2.0, 0.08);
            level.sendParticles(ParticleTypes.FLASH, origin.x, origin.y + 1, origin.z, 1, 0, 0, 0, 0);
            level.sendParticles(ParticleTypes.EXPLOSION_EMITTER, origin.x, origin.y + 0.5, origin.z, 1, 0, 0, 0, 0);
            sound(level, origin, SoundEvents.GENERIC_EXPLODE, 1.2F, 0.8F);
            sound(level, origin, SoundEvents.LIGHTNING_BOLT_IMPACT, 1.0F, 0.8F);
            strike(enemies(owner, level, new AABB(origin, origin).inflate(3.0, 2.0, 3.0)));
        }

        private boolean tickWave() {
            if (gone(owner, level)) return false;
            double distance = 2.0 + wave * 1.3;
            double spread = 0.8 + wave * 0.45;
            Vec3 center = origin.add(forward.scale(distance));
            Vec3 side = new Vec3(-forward.z, 0, forward.x);

            for (int i = -1; i <= 1; i++) {
                Vec3 p = center.add(side.scale(i * spread));
                double size = (i == 0 ? 1.3 : 1.0) + wave * 0.2;
                Vfx.burst(level, ModParticles.FLAME.get(), p.x, p.y + size * 0.8, p.z, size);
            }
            BlockState ground = level.getBlockState(BlockPos.containing(center.x, center.y - 0.5, center.z));
            if (!ground.isAir()) {
                level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, ground),
                        center.x, center.y + 0.2, center.z, 30, spread, 0.3, spread, 0.3);
            }
            Vfx.burst(level, ModParticles.SMOKE.get(), center.x, center.y + 1.6, center.z, 1.4 + wave * 0.2);
            level.sendParticles(ModParticles.EMBER.get(), center.x, center.y + 0.6, center.z, 14, spread, 0.5, spread, 0.05);
            if (wave % 2 == 0) {
                Vfx.burst(level, ModParticles.CRACK.get(), center.x, center.y + 0.04 + wave * 0.002, center.z, 2.2);
            }
            sound(level, center, SoundEvents.BLAZE_SHOOT, 0.8F, 0.7F);
            strike(enemies(owner, level, new AABB(center, center).inflate(spread + 1.0, 2.5, spread + 1.0)));
            return ++wave < 8;
        }

        private void strike(List<LivingEntity> targets) {
            for (LivingEntity target : targets) {
                if (!hit.add(target.getId())) continue;
                if (target.hurt(level.damageSources().playerAttack(owner), 18.0F)) {
                    target.knockback(1.0, -forward.x, -forward.z);
                    target.push(0, 0.5, 0);
                    target.setSecondsOnFire(4);
                }
            }
        }
    }
}
