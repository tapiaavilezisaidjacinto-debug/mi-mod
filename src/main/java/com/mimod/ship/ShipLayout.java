package com.mimod.ship;

import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import com.mimod.furniture.Furniture;
import java.util.List;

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

    /** Cosas fijas de la cubierta. */
    public enum Station {
        HELM(0, -8.6, 0.8, 0.8, 2.1),
        REST(0, -10.6, 0.75, 0.9, 0.6),
        ANCHOR(0, 10.0, 0.85, 0.85, 1.2),
        SAILS(1.7, 1.0, 0.8, 0.8, 1.2);

        public final double x, z, halfX, halfZ, height;

        Station(double x, double z, double halfX, double halfZ, double height) {
            this.x = x;
            this.z = z;
            this.halfX = halfX;
            this.halfZ = halfZ;
            this.height = height;
        }

        public AABB box() {
            double y = deck(z);
            return new AABB(x - halfX, y, z - halfZ, x + halfX, y + height, z + halfZ);
        }

        public Vec3 local() {
            return new Vec3(x, deck(z), z);
        }
    }

    public static final int MAX_MODULES = 16;

    /** Si un mueble cabe ahi: dentro de la cubierta y sin chocar con nada. */
    public static boolean canPlace(List<ShipModule> modules, Furniture type, double x, double z, int rot, int ignore) {
        double hx = ShipModule.halfX(type, rot), hz = ShipModule.halfZ(type, rot);
        if (z - hz < STERN + 0.2 || z + hz > BOW - 0.6) return false;
        if (Math.abs(x) + hx > Math.min(halfWidth(z - hz), halfWidth(z + hz)) - 0.1) return false;
        AABB box = new AABB(x - hx, 0, z - hz, x + hx, 1, z + hz);
        for (ShipModule m : modules) {
            if (m.id != ignore && box.intersects(flat(m.box()))) return false;
        }
        for (Station s : Station.values()) {
            if (box.intersects(flat(s.box()))) return false;
        }
        for (double mast : MASTS) {
            if (box.intersects(new AABB(-0.55, 0, mast - 0.55, 0.55, 1, mast + 0.55))) return false;
        }
        return true;
    }

    private static AABB flat(AABB b) {
        return new AABB(b.minX, 0, b.minZ, b.maxX, 1, b.maxZ);
    }
}
