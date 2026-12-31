package com.mimod.client;

import com.mimod.water.WaterForces;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.vehicle.Boat;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.HashMap;
import java.util.Map;

/**
 * Simulacion fisica de la superficie (ecuacion de onda) alrededor del jugador.
 * Lo que se mueve en el agua crea ondas, que se propagan, rebotan en la orilla y se apagan.
 */
@Mod.EventBusSubscriber(modid = "mi_mod", value = Dist.CLIENT)
public final class WaterSimulation {
    private WaterSimulation() {}

    static final int RES = 4;             // celdas por bloque
    static final int BLOCKS = 40;         // lado del area simulada
    static final int N = BLOCKS * RES;

    static float[] height = new float[N * N];
    static float[] previous = new float[N * N];
    private static float[] next = new float[N * N];
    static final boolean[] water = new boolean[BLOCKS * BLOCKS];
    static int originX, originZ, surfaceY;
    static boolean active;

    private static ClientLevel currentLevel;
    private static int ticks;
    private static final Map<Integer, Boolean> WAS_IN_WATER = new HashMap<>();

    static boolean isWater(int i, int j) {
        return water[(j / RES) * BLOCKS + i / RES];
    }

    @SubscribeEvent
    public static void onTick(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.END) return;
        Minecraft mc = Minecraft.getInstance();
        LocalPlayer player = mc.player;
        ClientLevel level = mc.level;
        if (player == null || level == null) {
            active = false;
            currentLevel = null;
            WAS_IN_WATER.clear();
            return;
        }
        if (mc.isPaused()) return;

        // fisica sobre el jugador (o el bote que maneja)
        Entity vehicle = player.getVehicle();
        if (vehicle instanceof Boat boat && boat.getControllingPassenger() == player) {
            WaterForces.push(boat, 0.9);
        } else if (vehicle == null && player.isInWater() && !player.getAbilities().flying) {
            WaterForces.push(player, 0.7);
        }

        if (level != currentLevel || ticks++ % 10 == 0) {
            currentLevel = level;
            recentre(level, player);
        }
        if (!active) return;
        disturb(level, player);
        step();
        step();
    }

    private static void recentre(ClientLevel level, LocalPlayer player) {
        Integer found = findSurface(level, player);
        if (found == null) {
            active = false;
            return;
        }
        int ox = player.getBlockX() - BLOCKS / 2, oz = player.getBlockZ() - BLOCKS / 2;
        if (!active || found != surfaceY) {
            height = new float[N * N];
            previous = new float[N * N];
        } else if (ox != originX || oz != originZ) {
            height = shift(height, (ox - originX) * RES, (oz - originZ) * RES);
            previous = shift(previous, (ox - originX) * RES, (oz - originZ) * RES);
        }
        originX = ox;
        originZ = oz;
        surfaceY = found;
        active = true;

        BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
        for (int z = 0; z < BLOCKS; z++) {
            for (int x = 0; x < BLOCKS; x++) {
                pos.set(originX + x, surfaceY, originZ + z);
                boolean open = level.getFluidState(pos).is(FluidTags.WATER) && level.getFluidState(pos).isSource();
                pos.set(originX + x, surfaceY + 1, originZ + z);
                water[z * BLOCKS + x] = open && level.getBlockState(pos).isAir();
            }
        }
    }

    /** Busca la superficie de agua mas cercana al jugador. */
    private static Integer findSurface(ClientLevel level, LocalPlayer player) {
        BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
        for (int radius = 0; radius <= 16; radius += 4) {
            for (int dx = -radius; dx <= radius; dx += 4) {
                for (int dz = -radius; dz <= radius; dz += 4) {
                    for (int dy = 8; dy >= -10; dy--) {
                        pos.set(player.getBlockX() + dx, player.getBlockY() + dy, player.getBlockZ() + dz);
                        if (level.getFluidState(pos).is(FluidTags.WATER)
                                && level.getBlockState(pos.above()).isAir()) {
                            return pos.getY();
                        }
                    }
                }
            }
        }
        return null;
    }

    private static float[] shift(float[] source, int dx, int dz) {
        float[] out = new float[N * N];
        for (int j = 0; j < N; j++) {
            for (int i = 0; i < N; i++) {
                int a = i + dx, b = j + dz;
                if (a >= 0 && a < N && b >= 0 && b < N) out[j * N + i] = source[b * N + a];
            }
        }
        return out;
    }

    /** Todo lo que toca la superficie la empuja; al caer al agua hace una salpicadura grande. */
    private static void disturb(ClientLevel level, LocalPlayer player) {
        double top = surfaceY + 0.9;
        for (Entity entity : level.entitiesForRendering()) {
            if (entity.distanceToSqr(player) > 24 * 24) continue;
            boolean touching = entity.isInWater() && entity.getY() < top + 0.3
                    && entity.getY() + entity.getBbHeight() > top - 0.5;
            Boolean before = WAS_IN_WATER.put(entity.getId(), touching);
            if (!touching) continue;

            double vx = entity.getX() - entity.xOld, vy = entity.getY() - entity.yOld, vz = entity.getZ() - entity.zOld;
            double speed = Math.sqrt(vx * vx + vz * vz);
            double radius = Math.max(0.35, entity.getBbWidth() * 0.7);

            if (before != null && !before && vy < -0.15) {
                float power = (float) Math.min(0.45, -vy * 0.5);
                press(entity.getX(), entity.getZ(), radius * 1.8, -power);
                splash(level, entity, top, power);
            } else {
                float power = (float) Math.min(0.09, speed * 0.3 + Math.abs(vy) * 0.2);
                if (power > 0.004F) {
                    press(entity.getX(), entity.getZ(), radius, -power);
                    press(entity.getX() + vx * 3, entity.getZ() + vz * 3, radius, power * 0.6F); // estela
                }
                if (speed > 0.15 && level.random.nextInt(3) == 0) {
                    level.addParticle(ParticleTypes.SPLASH, entity.getX(), top + 0.1, entity.getZ(), 0, 0.1, 0);
                }
            }
        }
        if (ticks % 200 == 0) WAS_IN_WATER.clear();
    }

    private static void splash(ClientLevel level, Entity entity, double top, float power) {
        int drops = (int) (power * 140);
        for (int k = 0; k < drops; k++) {
            Vec3 p = new Vec3(level.random.nextGaussian() * 0.4, 0, level.random.nextGaussian() * 0.4);
            level.addParticle(ParticleTypes.SPLASH, entity.getX() + p.x, top + 0.1 + level.random.nextDouble() * power * 3,
                    entity.getZ() + p.z, p.x * 0.3, 0.3, p.z * 0.3);
        }
        level.playLocalSound(entity.getX(), top, entity.getZ(), SoundEvents.PLAYER_SPLASH_HIGH_SPEED,
                SoundSource.AMBIENT, Math.min(1.0F, power * 2.5F), 0.9F, false);
    }

    private static void press(double x, double z, double radius, float amount) {
        int ci = (int) ((x - originX) * RES), cj = (int) ((z - originZ) * RES);
        int r = (int) Math.ceil(radius * RES);
        for (int j = cj - r; j <= cj + r; j++) {
            for (int i = ci - r; i <= ci + r; i++) {
                if (i < 1 || j < 1 || i >= N - 1 || j >= N - 1 || !isWater(i, j)) continue;
                double d = Math.sqrt((i - ci) * (i - ci) + (j - cj) * (j - cj)) / r;
                if (d < 1) {
                    int k = j * N + i;
                    height[k] = clamp(height[k] + amount * 0.5F * (float) (1 + Math.cos(Math.PI * d)));
                }
            }
        }
    }

    private static float clamp(float v) {
        return Math.max(-0.45F, Math.min(0.45F, v));
    }

    /** Un paso de la ecuacion de onda. La tierra refleja las ondas. */
    private static void step() {
        for (int j = 1; j < N - 1; j++) {
            for (int i = 1; i < N - 1; i++) {
                int k = j * N + i;
                if (!isWater(i, j)) {
                    next[k] = 0;
                    continue;
                }
                float h = height[k];
                float left = isWater(i - 1, j) ? height[k - 1] : h;
                float right = isWater(i + 1, j) ? height[k + 1] : h;
                float up = isWater(i, j - 1) ? height[k - N] : h;
                float down = isWater(i, j + 1) ? height[k + N] : h;
                float velocity = h - previous[k];
                next[k] = clamp((h + velocity * 0.985F + 0.24F * (left + right + up + down - 4 * h)) * 0.998F);
            }
        }
        float[] old = previous;
        previous = height;
        height = next;
        next = old;
    }
}
