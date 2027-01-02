package com.mimod.client;

import java.util.Arrays;

/**
 * Tela simulada: una malla de puntos con peso unidos por distancias fijas (integracion de Verlet).
 * El viento la empuja, la gravedad la baja y los puntos amarrados no se mueven.
 */
final class Cloth {
    final int cols, rows;
    final float[][] pos, old, last, rest;
    private final boolean[] pinned;
    private int[] ends = new int[64];       // parejas de puntos unidos
    private float[] lengths = new float[32];
    private int count;
    private final boolean flag;
    private final float phase;
    float strength = 1;     // banderas propias: cuanto las mueve el viento

    /** Vela: cuelga desde (cx, top, z). Bandera: sale de su asta en (cx, top, z) hacia +z. */
    Cloth(boolean flag, float cx, float top, float z, float width, float height, int cols, int rows) {
        this.flag = flag;
        this.cols = cols;
        this.rows = rows;
        this.phase = z * 1.7F;
        pos = new float[cols * rows][3];
        old = new float[cols * rows][3];
        last = new float[cols * rows][3];
        rest = new float[cols * rows][3];
        pinned = new boolean[cols * rows];
        for (int j = 0; j < rows; j++) {
            for (int i = 0; i < cols; i++) {
                int k = j * cols + i;
                float u = i / (float) (cols - 1), v = j / (float) (rows - 1);
                rest[k][0] = flag ? cx : cx + (u - 0.5F) * width;
                rest[k][1] = top - v * height;
                rest[k][2] = flag ? z + u * width : z;
                System.arraycopy(rest[k], 0, pos[k], 0, 3);
                System.arraycopy(rest[k], 0, old[k], 0, 3);
                System.arraycopy(rest[k], 0, last[k], 0, 3);
                pinned[k] = flag ? i == 0 : j == 0 || (j == rows - 1 && (i == 0 || i == cols - 1));
            }
        }
        for (int j = 0; j < rows; j++) {
            for (int i = 0; i < cols; i++) {
                link(i, j, i + 1, j);
                link(i, j, i, j + 1);
                link(i, j, i + 1, j + 1);
                link(i + 1, j, i, j + 1);
                // las varas de bambu hacen rigidas algunas filas de la vela
                if (!flag && j % 2 == 0) link(i, j, i + 3, j);
            }
        }
    }

    private void link(int i, int j, int a, int b) {
        if (i >= cols || a >= cols || j >= rows || b >= rows) return;
        int p = j * cols + i, q = b * cols + a;
        if (count == lengths.length) {
            lengths = Arrays.copyOf(lengths, count * 2);
            ends = Arrays.copyOf(ends, count * 4);
        }
        ends[count * 2] = p;
        ends[count * 2 + 1] = q;
        float dx = rest[p][0] - rest[q][0], dy = rest[p][1] - rest[q][1], dz = rest[p][2] - rest[q][2];
        lengths[count++] = (float) Math.sqrt(dx * dx + dy * dy + dz * dz);
    }

    /** Un tick. furl: 0 = desplegada, 1 = recogida. */
    void step(int time, float windX, float windZ, float furl) {
        float squeeze = 1.0F - 0.86F * furl;
        float top = rest[0][1];
        for (int k = 0; k < pos.length; k++) {
            System.arraycopy(pos[k], 0, last[k], 0, 3);
            if (pinned[k]) {
                pos[k][1] = top - (top - rest[k][1]) * squeeze;
                continue;
            }
            int i = k % cols, j = k / cols;
            float gust = (float) (Math.sin(time * 0.11 + i * 0.55 + j * 0.3 + phase)
                    + 0.6 * Math.sin(time * 0.047 + j * 0.7 + phase * 2));
            float ax = windX + (flag ? gust * 0.006F * strength : gust * 0.0015F);
            float ay = flag ? -0.0035F : -0.004F;
            float az = (windZ + (flag ? 0.006F : gust * 0.0028F)) * (1.0F - 0.8F * furl);
            float[] p = pos[k], o = old[k];
            float x = p[0], y = p[1], z = p[2];
            p[0] += (x - o[0]) * 0.93F + ax;
            p[1] += (y - o[1]) * 0.93F + ay;
            p[2] += (z - o[2]) * 0.93F + az;
            o[0] = x;
            o[1] = y;
            o[2] = z;
        }
        for (int pass = 0; pass < 6; pass++) {
            for (int n = 0; n < count; n++) {
                int a = ends[n * 2], b = ends[n * 2 + 1];
                float[] p = pos[a], q = pos[b];
                float length = lengths[n];
                if (!flag && Math.abs(rest[a][1] - rest[b][1]) > 0.001F) {
                    float dy = Math.abs(rest[a][1] - rest[b][1]), dx = Math.abs(rest[a][0] - rest[b][0]);
                    length = (float) Math.hypot(dx, dy * squeeze);
                }
                float dx = q[0] - p[0], dy = q[1] - p[1], dz = q[2] - p[2];
                float d = (float) Math.sqrt(dx * dx + dy * dy + dz * dz);
                if (d < 1.0E-5F) continue;
                float wa = pinned[a] ? 0 : 1, wb = pinned[b] ? 0 : 1;
                if (wa + wb == 0) continue;
                float f = (d - length) / d / (wa + wb);
                p[0] += dx * f * wa;
                p[1] += dy * f * wa;
                p[2] += dz * f * wa;
                q[0] -= dx * f * wb;
                q[1] -= dy * f * wb;
                q[2] -= dz * f * wb;
            }
        }
    }
}
