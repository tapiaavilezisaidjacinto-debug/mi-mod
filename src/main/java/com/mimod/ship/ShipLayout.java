package com.mimod.ship;

import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/** Medidas del barco en bloques. x: costado, y: altura sobre el fondo, z: hacia la proa. */
public final class ShipLayout {
    private ShipLayout() {}

    public static final float SCALE = 2.5F;      // escala del dibujo
    public static final double DRAFT = 1.9;      // cuanto se hunde
    public static final double STERN = -11.6;
    public static final double BOW = 12.2;
    public static final double[] MASTS = {-5.75, 1.0, 7.75};

    private static final double[] DECK_Z = {-12, -7, -4.5, 7.5, 13};
    private static final double[] DECK_Y = {5.4, 4.75, 3.75, 3.75, 6.0};
    private static final double[] BEAM_Z = {-12, -8.75, -2.5, 3.75, 8, 11, 13};
    private static final double[] BEAM_X = {2.62, 3.5, 4.12, 4.0, 3.0, 1.5, 0.2};

    private static double table(double[] at, double[] value, double z) {
        if (z <= at[0]) return value[0];
        for (int i = 1; i < at.length; i++) {
            if (z <= at[i]) return value[i - 1] + (value[i] - value[i - 1]) * (z - at[i - 1]) / (at[i] - at[i - 1]);
        }
        return value[value.length - 1];
    }

    public static double deck(double z) {
        return table(DECK_Z, DECK_Y, z);
    }

    public static double halfWidth(double z) {
        return table(BEAM_Z, BEAM_X, z);
    }

    /** Cosas de la cubierta que se usan con clic derecho. */
    public enum Station {
        HELM(0, -8.6, 1.9), CHEST_LEFT(-2.3, -1.5, 1.1), CHEST_RIGHT(2.3, -1.5, 1.1),
        CRAFT(-2.5, 3.0, 1.2), COOK(2.5, 3.0, 1.5), REST(0, -10.6, 0.6),
        ANCHOR(0, 10.0, 1.1), SAILS(1.3, 1.0, 1.1), FISH(-2.3, 5.5, 1.2);

        public final double x, z, height;

        Station(double x, double z, double height) {
            this.x = x;
            this.z = z;
            this.height = height;
        }

        public AABB box() {
            double y = deck(z);
            return new AABB(x - 0.75, y, z - 0.75, x + 0.75, y + height, z + 0.75);
        }

        public Vec3 local() {
            return new Vec3(x, deck(z), z);
        }
    }
}
