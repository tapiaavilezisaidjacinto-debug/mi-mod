package com.mimod.ship;

import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import com.mimod.furniture.Furniture;
import java.util.List;

/** Medidas del barco en bloques. x: costado, y: altura sobre el fondo, z: hacia la proa. */
public final class ShipLayout {
    private ShipLayout() {}

    public static final float SCALE = 2.5F;      // escala del dibujo
    public static final double DRAFT = 0.9;      // cuanto se hunde
    public static final double STERN = -11.6;
    public static final double BOW = 12.2;
    public static final double[] MASTS = {-5.75, 1.0, 7.75};

    // ---------- bodega ----------
    public static final double HOLD_FLOOR = 1.15;
    public static final double HOLD_STERN = -10, HOLD_BOW = 9.5;
    private static final double[] HOLD_Z = {-10, -8, -6, -3, 0, 3, 5, 7, 8, 9.5};
    private static final double[] HOLD_X = {2.2, 2.9, 3.33, 3.71, 3.72, 3.67, 3.36, 2.76, 2.43, 1.51};
    /** Cosas fijas de la bodega: mesa de popa y viveres de proa (x1, z1, x2, z2). */
    public static final double[][] HOLD_SOLIDS = {
            {-0.6, -8.6, 0.6, -7.6}, {-2.45, 6.1, -0.55, 8.1}, {0.5, 5.7, 2.45, 8.7},
            {-1.1, 8.1, -0.3, 8.9}, {1.3, 4.2, 2.7, 5.6}};

    public static double holdHalf(double z) {
        return table(HOLD_Z, HOLD_X, z);
    }

    /** Altura del piso de un nivel: 0 cubierta, 1 bodega, 2 cofre apilado en la bodega. */
    public static double floor(int level, double z) {
        return level == 0 ? deck(z) : level == 1 ? HOLD_FLOOR : HOLD_FLOOR + 0.9;
    }

    // niveles colgantes: bajo el techo de popa y bajo la cubierta (dentro de la bodega)
    public static final int ROOF = 3, HOLD_CEILING = 4;
    private static final double HANG_LENGTH = 1.25;     // de la punta de la cadena a la base

    public static boolean below(int level) {
        return level == 1 || level == 2 || level == HOLD_CEILING;
    }

    public static boolean hanging(int level) {
        return level >= ROOF;
    }

    public static double ceiling(int level, double x, double z) {
        return level == ROOF ? 9.3 - Math.abs(x) * 0.346 : deck(z) - 0.1;
    }

    /** Altura de la base de una cosa colocada, este apoyada o colgada. */
    public static double base(int level, double x, double z) {
        return hanging(level) ? ceiling(level, x, z) - HANG_LENGTH : floor(level, z);
    }

    /** Si en ese punto hay techo del que colgar algo de ese medio ancho. */
    public static boolean hasCeiling(int level, double x, double z, double half) {
        if (level == ROOF) return z >= -11.6 && z <= -8.75 && Math.abs(x) + half <= 3.25;
        if (z - half < HOLD_STERN + 0.1 || z + half > HOLD_BOW - 0.2) return false;
        if (Math.abs(x) + half > Math.min(holdHalf(z - half), holdHalf(z + half)) - 0.05) return false;
        if (Math.abs(x) - half < 0.8 && z + half > -4.6 && z - half < -1.5) return false;   // la escotilla
        for (double mast : MASTS) {
            if (Math.abs(x) - half < 0.55 && Math.abs(z - mast) - half < 0.55) return false;
        }
        return true;
    }

    /** El hueco de la escalera en la cubierta. */
    public static boolean overHatch(double x, double z) {
        return Math.abs(x) < 0.8 && z > -4.5 && z < -1.5;
    }

    public static boolean onStairs(double x, double z) {
        return Math.abs(x) <= 0.75 && z >= -4.6 && z <= -1.5;
    }

    public static double stairY(double z) {
        double t = Math.max(0, Math.min(1, (-1.5 - z) / 3.0));
        return HOLD_FLOOR + t * (deck(-4.5) - HOLD_FLOOR);
    }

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

    /** Cosas fijas del barco. */
    public enum Station {
        HELM(0, -8.6, 0.8, 0.8, 2.1, false),
        REST(0, -10.6, 0.75, 0.9, 0.6, false),
        ANCHOR(0, 10.0, 0.85, 0.85, 1.2, false),
        SAILS(1.7, 1.0, 0.8, 0.8, 1.2, false),
        BUNK_LEFT(-2.31, -7.7, 0.62, 1.2, 0.75, true),
        BUNK_RIGHT(2.31, -7.7, 0.62, 1.2, 0.75, true);

        public final double x, z, halfX, halfZ, height;
        public final boolean below;

        Station(double x, double z, double halfX, double halfZ, double height, boolean below) {
            this.x = x;
            this.z = z;
            this.halfX = halfX;
            this.halfZ = halfZ;
            this.height = height;
            this.below = below;
        }

        public AABB box() {
            double y = floor(below ? 1 : 0, z);
            return new AABB(x - halfX, y, z - halfZ, x + halfX, y + height, z + halfZ);
        }

        public Vec3 local() {
            return new Vec3(x, floor(below ? 1 : 0, z), z);
        }
    }

    public static final int MAX_MODULES = 64;

    /** Si un mueble cabe ahi: dentro del barco y sin chocar con nada. */
    public static boolean canPlace(List<ShipModule> modules, Furniture type, double x, double z, int rot, int level, int ignore) {
        double hx = ShipModule.halfX(type, rot), hz = ShipModule.halfZ(type, rot);
        if (level == 2) return canStack(modules, type, x, z, rot, ignore);
        if (hanging(level)) {
            if (!type.hangs || !hasCeiling(level, x, z, hx)) return false;
            AABB spot = new AABB(x - hx, 0, z - hz, x + hx, 1, z + hz);
            for (ShipModule m : modules) {
                if (m.id != ignore && m.level == level && spot.intersects(flat(m.box()))) return false;
            }
            return true;
        }
        if (level == 0) {
            if (z - hz < STERN + 0.2 || z + hz > BOW - 0.6) return false;
            if (Math.abs(x) + hx > Math.min(halfWidth(z - hz), halfWidth(z + hz)) - 0.1) return false;
        } else {
            if (z - hz < HOLD_STERN + 0.1 || z + hz > HOLD_BOW - 0.2) return false;
            if (Math.abs(x) + hx > Math.min(holdHalf(z - hz), holdHalf(z + hz)) - 0.05) return false;
        }
        AABB box = new AABB(x - hx, 0, z - hz, x + hx, 1, z + hz);
        for (ShipModule m : modules) {
            if (m.id != ignore && m.level == level && box.intersects(flat(m.box()))) return false;
        }
        for (Station s : Station.values()) {
            if (s.below == (level == 1) && box.intersects(flat(s.box()))) return false;
        }
        for (double mast : MASTS) {
            if (box.intersects(new AABB(-0.55, 0, mast - 0.55, 0.55, 1, mast + 0.55))) return false;
        }
        if (level == 0) return !box.intersects(new AABB(-0.8, 0, -4.5, 0.8, 1, -1.5));
        if (box.intersects(new AABB(-0.8, 0, -4.6, 0.8, 1, -1.3))) return false;
        for (double[] solid : HOLD_SOLIDS) {
            if (box.intersects(new AABB(solid[0], 0, solid[1], solid[2], 1, solid[3]))) return false;
        }
        return true;
    }

    /** Un cofre encima de otro cofre de la bodega. */
    private static boolean canStack(List<ShipModule> modules, Furniture type, double x, double z, int rot, int ignore) {
        if (type != Furniture.CHEST) return false;
        boolean base = false;
        for (ShipModule m : modules) {
            if (m.id == ignore) continue;
            boolean same = Math.abs(m.x - x) < 0.05 && Math.abs(m.z - z) < 0.05;
            if (m.level == 1 && same && m.type == Furniture.CHEST && ((m.rot ^ rot) & 1) == 0) base = true;
            if (m.level == 2 && box2d(type, x, z, rot).intersects(flat(m.box()))) return false;
        }
        return base;
    }

    private static AABB box2d(Furniture type, double x, double z, int rot) {
        return flat(ShipModule.box(type, x, z, rot, 1));
    }

    private static AABB flat(AABB b) {
        return new AABB(b.minX, 0, b.minZ, b.maxX, 1, b.maxZ);
    }
}
