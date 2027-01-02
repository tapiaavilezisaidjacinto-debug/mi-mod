package com.mimod.ship;

import net.minecraft.world.phys.AABB;

import java.util.ArrayList;
import java.util.List;

/** Cajas solidas de cada pieza puesta en la obra, para no atravesarla. */
public final class HullWalls {
    private HullWalls() {}

    /** pieza, lado, fila, z inicial y z final (medidas del dibujo). En el espejo de popa z0 = z1. */
    private static final float[][] PLANKS = {{0, -1, 0, -4.800F, -4.080F},
            {1, -1, 0, -4.080F, -3.180F},
            {2, -1, 0, -3.180F, -2.430F},
            {3, -1, 0, -2.430F, -1.680F},
            {4, -1, 0, -1.680F, -0.930F},
            {5, -1, 0, -0.930F, -0.180F},
            {6, -1, 0, -0.180F, 0.570F},
            {7, -1, 0, 0.570F, 1.320F},
            {8, -1, 0, 1.320F, 2.070F},
            {9, -1, 0, 2.070F, 2.820F},
            {10, -1, 0, 2.820F, 3.553F},
            {11, -1, 0, 3.553F, 4.287F},
            {12, -1, 0, 4.287F, 5.200F},
            {13, 1, 0, -4.800F, -4.080F},
            {14, 1, 0, -4.080F, -3.180F},
            {15, 1, 0, -3.180F, -2.430F},
            {16, 1, 0, -2.430F, -1.680F},
            {17, 1, 0, -1.680F, -0.930F},
            {18, 1, 0, -0.930F, -0.180F},
            {19, 1, 0, -0.180F, 0.570F},
            {20, 1, 0, 0.570F, 1.320F},
            {21, 1, 0, 1.320F, 2.070F},
            {22, 1, 0, 2.070F, 2.820F},
            {23, 1, 0, 2.820F, 3.553F},
            {24, 1, 0, 3.553F, 4.287F},
            {25, 1, 0, 4.287F, 5.200F},
            {26, -1, 1, -4.800F, -3.720F},
            {27, -1, 1, -3.720F, -2.820F},
            {28, -1, 1, -2.820F, -2.070F},
            {29, -1, 1, -2.070F, -1.320F},
            {30, -1, 1, -1.320F, -0.570F},
            {31, -1, 1, -0.570F, 0.180F},
            {32, -1, 1, 0.180F, 0.930F},
            {33, -1, 1, 0.930F, 1.680F},
            {34, -1, 1, 1.680F, 2.430F},
            {35, -1, 1, 2.430F, 3.180F},
            {36, -1, 1, 3.180F, 3.913F},
            {37, -1, 1, 3.913F, 4.647F},
            {38, -1, 1, 4.647F, 5.200F},
            {39, 1, 1, -4.800F, -3.720F},
            {40, 1, 1, -3.720F, -2.820F},
            {41, 1, 1, -2.820F, -2.070F},
            {42, 1, 1, -2.070F, -1.320F},
            {43, 1, 1, -1.320F, -0.570F},
            {44, 1, 1, -0.570F, 0.180F},
            {45, 1, 1, 0.180F, 0.930F},
            {46, 1, 1, 0.930F, 1.680F},
            {47, 1, 1, 1.680F, 2.430F},
            {48, 1, 1, 2.430F, 3.180F},
            {49, 1, 1, 3.180F, 3.913F},
            {50, 1, 1, 3.913F, 4.647F},
            {51, 1, 1, 4.647F, 5.200F},
            {52, -1, 2, -4.800F, -4.080F},
            {53, -1, 2, -4.080F, -3.180F},
            {54, -1, 2, -3.180F, -2.430F},
            {55, -1, 2, -2.430F, -1.680F},
            {56, -1, 2, -1.680F, -0.930F},
            {57, -1, 2, -0.930F, -0.180F},
            {58, -1, 2, -0.180F, 0.570F},
            {59, -1, 2, 0.570F, 1.320F},
            {60, -1, 2, 1.320F, 2.070F},
            {61, -1, 2, 2.070F, 2.820F},
            {62, -1, 2, 2.820F, 3.553F},
            {63, -1, 2, 3.553F, 4.287F},
            {64, -1, 2, 4.287F, 5.200F},
            {65, 1, 2, -4.800F, -4.080F},
            {66, 1, 2, -4.080F, -3.180F},
            {67, 1, 2, -3.180F, -2.430F},
            {68, 1, 2, -2.430F, -1.680F},
            {69, 1, 2, -1.680F, -0.930F},
            {70, 1, 2, -0.930F, -0.180F},
            {71, 1, 2, -0.180F, 0.570F},
            {72, 1, 2, 0.570F, 1.320F},
            {73, 1, 2, 1.320F, 2.070F},
            {74, 1, 2, 2.070F, 2.820F},
            {75, 1, 2, 2.820F, 3.553F},
            {76, 1, 2, 3.553F, 4.287F},
            {77, 1, 2, 4.287F, 5.200F},
            {78, -1, 3, -4.800F, -3.720F},
            {79, -1, 3, -3.720F, -2.820F},
            {80, -1, 3, -2.820F, -2.070F},
            {81, -1, 3, -2.070F, -1.320F},
            {82, -1, 3, -1.320F, -0.570F},
            {83, -1, 3, -0.570F, 0.180F},
            {84, -1, 3, 0.180F, 0.930F},
            {85, -1, 3, 0.930F, 1.680F},
            {86, -1, 3, 1.680F, 2.430F},
            {87, -1, 3, 2.430F, 3.180F},
            {88, -1, 3, 3.180F, 3.913F},
            {89, -1, 3, 3.913F, 4.647F},
            {90, -1, 3, 4.647F, 5.200F},
            {91, 1, 3, -4.800F, -3.720F},
            {92, 1, 3, -3.720F, -2.820F},
            {93, 1, 3, -2.820F, -2.070F},
            {94, 1, 3, -2.070F, -1.320F},
            {95, 1, 3, -1.320F, -0.570F},
            {96, 1, 3, -0.570F, 0.180F},
            {97, 1, 3, 0.180F, 0.930F},
            {98, 1, 3, 0.930F, 1.680F},
            {99, 1, 3, 1.680F, 2.430F},
            {100, 1, 3, 2.430F, 3.180F},
            {101, 1, 3, 3.180F, 3.913F},
            {102, 1, 3, 3.913F, 4.647F},
            {103, 1, 3, 4.647F, 5.200F},
            {104, -1, 4, -4.800F, -4.080F},
            {105, -1, 4, -4.080F, -3.180F},
            {106, -1, 4, -3.180F, -2.430F},
            {107, -1, 4, -2.430F, -1.680F},
            {108, -1, 4, -1.680F, -0.930F},
            {109, -1, 4, -0.930F, -0.180F},
            {110, -1, 4, -0.180F, 0.570F},
            {111, -1, 4, 0.570F, 1.320F},
            {112, -1, 4, 1.320F, 2.070F},
            {113, -1, 4, 2.070F, 2.820F},
            {114, -1, 4, 2.820F, 3.553F},
            {115, -1, 4, 3.553F, 4.287F},
            {116, -1, 4, 4.287F, 5.200F},
            {117, 1, 4, -4.800F, -4.080F},
            {118, 1, 4, -4.080F, -3.180F},
            {119, 1, 4, -3.180F, -2.430F},
            {120, 1, 4, -2.430F, -1.680F},
            {121, 1, 4, -1.680F, -0.930F},
            {122, 1, 4, -0.930F, -0.180F},
            {123, 1, 4, -0.180F, 0.570F},
            {124, 1, 4, 0.570F, 1.320F},
            {125, 1, 4, 1.320F, 2.070F},
            {126, 1, 4, 2.070F, 2.820F},
            {127, 1, 4, 2.820F, 3.553F},
            {128, 1, 4, 3.553F, 4.287F},
            {129, 1, 4, 4.287F, 5.200F},
            {130, -1, 5, -4.800F, -3.720F},
            {131, -1, 5, -3.720F, -2.820F},
            {132, -1, 5, -2.820F, -2.070F},
            {133, -1, 5, -2.070F, -1.320F},
            {134, -1, 5, -1.320F, -0.570F},
            {135, -1, 5, -0.570F, 0.180F},
            {136, -1, 5, 0.180F, 0.930F},
            {137, -1, 5, 0.930F, 1.680F},
            {138, -1, 5, 1.680F, 2.430F},
            {139, -1, 5, 2.430F, 3.180F},
            {140, -1, 5, 3.180F, 3.913F},
            {141, -1, 5, 3.913F, 4.647F},
            {142, -1, 5, 4.647F, 5.200F},
            {143, 1, 5, -4.800F, -3.720F},
            {144, 1, 5, -3.720F, -2.820F},
            {145, 1, 5, -2.820F, -2.070F},
            {146, 1, 5, -2.070F, -1.320F},
            {147, 1, 5, -1.320F, -0.570F},
            {148, 1, 5, -0.570F, 0.180F},
            {149, 1, 5, 0.180F, 0.930F},
            {150, 1, 5, 0.930F, 1.680F},
            {151, 1, 5, 1.680F, 2.430F},
            {152, 1, 5, 2.430F, 3.180F},
            {153, 1, 5, 3.180F, 3.913F},
            {154, 1, 5, 3.913F, 4.647F},
            {155, 1, 5, 4.647F, 5.200F},
            {156, -1, 0, -4.800F, -4.800F},
            {157, 1, 0, -4.800F, -4.800F},
            {158, -1, 1, -4.800F, -4.800F},
            {159, 1, 1, -4.800F, -4.800F},
            {160, -1, 2, -4.800F, -4.800F},
            {161, 1, 2, -4.800F, -4.800F},
            {162, -1, 3, -4.800F, -4.800F},
            {163, 1, 3, -4.800F, -4.800F}};
    private static final float[][] BEAM = {{-4.80F, 1.050F}, {-3.50F, 1.400F}, {-1.00F, 1.650F}, {1.50F, 1.600F}, {3.20F, 1.200F}, {4.40F, 0.600F}, {5.20F, 0.080F}};
    private static final float[][] TOP = {{-4.80F, 2.550F}, {-3.40F, 2.050F}, {-1.50F, 1.600F}, {1.50F, 1.550F}, {3.20F, 1.800F}, {4.40F, 2.200F}, {5.20F, 2.750F}};
    private static final float[][] KEEL = {{-4.80F, 0.900F}, {-3.80F, 0.250F}, {-2.00F, 0.000F}, {2.00F, 0.000F}, {3.60F, 0.300F}, {4.60F, 0.950F}, {5.20F, 2.000F}};
    private static final float[][] ROWS = {{0, 0}, {0.45F, 0.03F}, {0.74F, 0.14F}, {0.92F, 0.34F}, {1, 0.58F}, {1.02F, 0.8F}, {0.97F, 1}};
    private static final double K = ShipLayout.SCALE, THICK = 0.12;

    private static final List<List<AABB>> BOXES = new ArrayList<>();

    static {
        for (int i = 0; i < HullPlanks.COUNT; i++) BOXES.add(new ArrayList<>());
        for (float[] p : PLANKS) build(BOXES.get((int) p[0]), (int) p[1], (int) p[2], p[3], p[4]);
        for (int i = HullPlanks.HULL; i < HullPlanks.COUNT; i++) {
            float[] c = HullPlanks.center(i);
            switch (HullPlanks.part(i)) {
                case HANDRAIL -> BOXES.get(i).add(new AABB(c[0] - 0.12, c[1] - 1.0, c[2] - 0.42, c[0] + 0.12, c[1] + 0.1, c[2] + 0.42));
                case LATTICE -> {
                    if (Math.abs(c[0]) > 1.8) {
                        BOXES.get(i).add(new AABB(c[0] - 0.15, c[1] - 0.7, c[2] - 1.0, c[0] + 0.15, c[1] + 0.7, c[2] + 1.0));
                    }
                }
                case MAST -> {
                    for (double m : ShipLayout.MASTS) {
                        if (Math.abs(c[2] - m) < 3) BOXES.get(i).add(new AABB(-0.45, 1.0, m - 0.45, 0.45, 18, m + 0.45));
                    }
                }
                default -> { }
            }
        }
    }

    private static double at(float[][] table, double z) {
        if (z <= table[0][0]) return table[0][1];
        for (int i = 1; i < table.length; i++) {
            if (z <= table[i][0]) {
                double t = (z - table[i - 1][0]) / (table[i][0] - table[i - 1][0]);
                return table[i - 1][1] + t * (table[i][1] - table[i - 1][1]);
            }
        }
        return table[table.length - 1][1];
    }

    /** Punto del casco: {medio ancho, altura} en bloques. */
    private static double[] point(double z, int row) {
        double keel = at(KEEL, z);
        return new double[]{at(BEAM, z) * ROWS[row][0] * K, (keel + (at(TOP, z) - keel) * ROWS[row][1]) * K};
    }

    private static void build(List<AABB> out, int side, int row, double a, double b) {
        int slices = Math.max(1, (int) Math.ceil((b - a) * K / 0.7));
        for (int i = 0; i < slices; i++) {
            double za = a + (b - a) * i / slices, zb = a + (b - a) * (i + 1) / slices;
            double[] p = point(za, row), q = point(za, row + 1), r = point(zb, row), s = point(zb, row + 1);
            int parts = 3;
            for (int j = 0; j < parts; j++) {
                double f0 = j / (double) parts, f1 = (j + 1) / (double) parts;
                double x0 = Math.min(mix(p[0], q[0], f0), mix(r[0], s[0], f0)), x1 = Math.max(mix(p[0], q[0], f1), mix(r[0], s[0], f1));
                double y0 = Math.min(mix(p[1], q[1], f0), mix(r[1], s[1], f0)), y1 = Math.max(mix(p[1], q[1], f1), mix(r[1], s[1], f1));
                double lo = Math.min(x0, x1), hi = Math.max(x0, x1);
                if (b - a < 0.001) {        // espejo de popa: de un costado al centro
                    out.add(box(side, 0, hi, Math.min(y0, y1), Math.max(y0, y1), za * K - THICK, za * K + THICK));
                } else {
                    out.add(box(side, lo - THICK, hi + THICK, Math.min(y0, y1) - THICK, Math.max(y0, y1) + THICK,
                            za * K, zb * K));
                }
            }
        }
    }

    private static double mix(double a, double b, double t) {
        return a + (b - a) * t;
    }

    private static AABB box(int side, double x0, double x1, double y0, double y1, double z0, double z1) {
        return new AABB(side * x0, y0, z0, side * x1, y1, z1);
    }

    public static List<AABB> of(int piece) {
        return BOXES.get(piece);
    }
}
