package com.mimod;

import net.minecraft.world.level.Level;

/** El oleaje: la misma formula para dibujar el mar y para mecer el barco. */
public final class Waves {
    private Waves() {}

    /** Con lluvia o tormenta el mar se pica mas. */
    public static float strength(Level level) {
        return 1.0F + 0.5F * level.getRainLevel(1.0F) + 0.5F * level.getThunderLevel(1.0F);
    }

    /** Forma de la ola en un punto, de 0 (valle) a 1 (cresta). */
    public static double shape(double x, double z, double time) {
        double w = 0.55 * Math.sin(x * 0.35 + z * 0.12 + time * 0.07)
                + 0.30 * Math.sin(-x * 0.21 + z * 0.47 + time * 0.11)
                + 0.15 * Math.sin(x * 0.9 + z * 0.7 + time * 0.19);
        return 0.5 + 0.5 * w;
    }
}
