package com.mimod.water;

/** Oleaje de mar abierto. Cliente y servidor usan la misma formula y el mismo reloj. */
public final class Waves {
    private Waves() {}

    // direccion x, direccion z, longitud de onda (bloques), altura, velocidad
    private static final double[][] SWELL = {
            {1.00, 0.30, 14.0, 0.050, 1.6},
            {0.60, -0.80, 8.0, 0.028, 2.0},
            {-0.20, 1.00, 4.5, 0.016, 2.4},
            {0.90, 0.75, 2.7, 0.008, 2.9}};

    public static final double MAX = 0.102;

    /** Altura de la ola en (x, z); seconds es el tiempo del mundo en segundos. */
    public static double height(double x, double z, double seconds) {
        double h = 0;
        for (double[] w : SWELL) {
            double len = Math.sqrt(w[0] * w[0] + w[1] * w[1]);
            double along = (x * w[0] + z * w[1]) / len;
            h += w[3] * Math.sin((along - seconds * w[4]) * (Math.PI * 2 / w[2]));
        }
        return h;
    }
}
