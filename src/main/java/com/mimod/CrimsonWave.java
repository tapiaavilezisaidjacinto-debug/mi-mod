package com.mimod;

import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.OwnableEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.server.ServerStoppedEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/** La media luna que avanza y corta a los enemigos. */
@Mod.EventBusSubscriber(modid = KatanaMod.MODID)
public final class CrimsonWave {
    private static final List<CrimsonWave> ACTIVE = new ArrayList<>();
    private static final int LIFE = 12;
    private static final double SPEED = 1.4;
    private static final float DAMAGE = 14.0F;

    private final ServerPlayer owner;
    private final ServerLevel level;
    private final Vec3 direction;
    private final Set<Integer> hit = new HashSet<>();
    private Vec3 position;
    private int age;

    private CrimsonWave(ServerPlayer owner, Vec3 start, Vec3 direction) {
        this.owner = owner;
        this.level = owner.serverLevel();
        this.position = start;
        this.direction = direction.normalize();
    }

    public static void start(ServerPlayer owner, Vec3 start, Vec3 direction) {
        ACTIVE.add(new CrimsonWave(owner, start, direction));
    }

    @SubscribeEvent
    public static void onTick(TickEvent.ServerTickEvent event) {
        if (event.phase == TickEvent.Phase.END) {
            ACTIVE.removeIf(wave -> !wave.tick());
        }
    }

    @SubscribeEvent
    public static void onStop(ServerStoppedEvent event) {
        ACTIVE.clear();
    }

    /** Devuelve false cuando la onda termina. */
    private boolean tick() {
        Vec3 next = position.add(direction.scale(SPEED));
        boolean blocked = level.clip(new ClipContext(position, next, ClipContext.Block.COLLIDER,
                ClipContext.Fluid.NONE, owner)).getType() != HitResult.Type.MISS;
        position = next;
        age++;

        level.sendParticles(ModParticles.WAVE.get(), position.x, position.y, position.z, 1, 0, 0, 0, 0);
        level.sendParticles(ModParticles.SPARK.get(), position.x, position.y, position.z, 10, 1.1, 0.4, 1.1, 0.05);
        level.sendParticles(ParticleTypes.FLAME, position.x, position.y - 0.4, position.z, 6, 0.8, 0.1, 0.8, 0.02);

        AABB area = new AABB(position, position).inflate(2.0, 1.4, 2.0);
        for (LivingEntity target : level.getEntitiesOfClass(LivingEntity.class, area)) {
            if (target == owner || !target.isAlive() || !hit.add(target.getId())) continue;
            if (target instanceof Player other && !owner.canHarmPlayer(other)) continue;
            if (target instanceof OwnableEntity pet && owner.getUUID().equals(pet.getOwnerUUID())) continue;
            if (target.hurt(level.damageSources().playerAttack(owner), DAMAGE)) {
                target.knockback(1.1, -direction.x, -direction.z);
                target.setSecondsOnFire(3);
                double y = target.getY() + target.getBbHeight() * 0.6;
                level.sendParticles(ModParticles.SLASH.get(), target.getX(), y, target.getZ(), 2, 0.2, 0.2, 0.2, 0);
                level.sendParticles(ModParticles.RING.get(), target.getX(), y, target.getZ(), 1, 0, 0, 0, 0);
            }
        }

        if (age >= LIFE || blocked) {
            level.sendParticles(ModParticles.RING.get(), position.x, position.y, position.z, 3, 0.3, 0.3, 0.3, 0);
            level.sendParticles(ModParticles.SPARK.get(), position.x, position.y, position.z, 40, 1.0, 1.0, 1.0, 0.2);
            level.playSound(null, position.x, position.y, position.z,
                    SoundEvents.LIGHTNING_BOLT_IMPACT, SoundSource.PLAYERS, 0.8F, 1.4F);
            return false;
        }
        return true;
    }
}
