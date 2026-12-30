package com.mimod;

import net.minecraft.core.particles.SimpleParticleType;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;

/** Atajos para lanzar los efectos desde el servidor. */
public final class Vfx {
    private Vfx() {}

    /**
     * Cinta de corte plana en el mundo. Con cantidad 0, Minecraft envia los tres
     * valores "de velocidad" tal cual: aqui son giro, inclinacion y balanceo.
     */
    public static void ribbon(ServerLevel level, SimpleParticleType type, double x, double y, double z,
                              double yaw, double tilt, double roll) {
        for (ServerPlayer player : level.players()) {
            level.sendParticles(player, type, true, x, y, z, 0, yaw, tilt, roll, 1.0);
        }
    }

    /** Destello o llama: el primer valor es el tamano. */
    public static void burst(ServerLevel level, SimpleParticleType type, double x, double y, double z, double size) {
        ribbon(level, type, x, y, z, size, 0, 0);
    }
}
