package com.mimod.client;

import com.mimod.furniture.Fishing;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import org.joml.Quaternionf;

/** Sedal con fisica de hilo (Verlet): cuelga, cae al agua, flota y se recoge. */
final class FishingLine {
    private static final int NODES = 16;

    private final double[][] pos = new double[NODES][3];
    private final double[][] old = new double[NODES][3];
    private final double[][] last = new double[NODES][3];
    private double length = 0.4;
    private int time = Integer.MIN_VALUE;
    private int bobber = NODES - 1;
    private boolean started;

    /**
     * @param tip   punta de la cana
     * @param water altura del agua en las mismas coordenadas, o NaN si no hay
     * @param now   tick actual
     * @param drift empuje hacia atras cuando el barco avanza
     */
    void update(Vec3 tip, double water, int state, int progress, int now, double drift) {
        if (!started || now < time - 1 || Math.abs(tip.x - pos[0][0]) + Math.abs(tip.z - pos[0][2]) > 1) {
            started = true;                 // nuevo o movido de sitio: empieza recogido
            length = 0.4;
            time = now - 1;
            for (int i = 0; i < NODES; i++) {
                pos[i][0] = tip.x;
                pos[i][1] = tip.y - length * i / (NODES - 1);
                pos[i][2] = tip.z;
                System.arraycopy(pos[i], 0, old[i], 0, 3);
                System.arraycopy(pos[i], 0, last[i], 0, 3);
            }
        }
        time = Math.max(time, now - 10);
        while (time < now) {
            time++;
            step(tip, water, state, progress, drift);
        }
    }

    private void step(Vec3 tip, double water, int state, int progress, double drift) {
        boolean wet = !Double.isNaN(water);
        double goal = 0.45;
        if (wet && state != Fishing.IDLE) {
            goal = tip.y - water + 0.9;
            if (state == Fishing.REELING) goal *= 1 - 0.65 * progress / 100.0;
        }
        length = goal > length ? Math.min(goal, length + 0.14) : Math.max(goal, length - 0.11);
        double segment = length / (NODES - 1);
        bobber = wet ? Mth.clamp((int) Math.round((tip.y - water) / segment), 1, NODES - 1) : NODES - 1;

        for (int i = 0; i < NODES; i++) System.arraycopy(pos[i], 0, last[i], 0, 3);
        for (int i = 1; i < NODES; i++) {
            boolean under = wet && pos[i][1] < water;
            double damp = under ? 0.7 : 0.95;
            double breeze = under ? 0 : Math.sin(time * 0.09 + i * 0.4) * 0.0015;
            for (int a = 0; a < 3; a++) {
                double now = pos[i][a];
                pos[i][a] += (pos[i][a] - old[i][a]) * damp;
                old[i][a] = now;
            }
            pos[i][0] += breeze;
            pos[i][1] -= under ? 0.006 : 0.035;
            pos[i][2] -= drift * (under ? 0.05 : 0.008);
        }
        if (wet && state != Fishing.IDLE) {
            double[] f = pos[bobber];
            if (f[1] < water + 0.05) f[1] += (water + 0.05 - f[1]) * 0.45;     // el flotador flota
            if (state == Fishing.BITE && time % 8 < 4) f[1] -= 0.22;            // el pez jala
            if (state == Fishing.REELING) {
                pos[NODES - 1][0] += Math.sin(time * 0.7) * 0.09;
                pos[NODES - 1][2] += Math.cos(time * 0.53) * 0.09;
                f[1] += Math.sin(time * 0.9) * 0.05;
            }
        }
        for (int pass = 0; pass < 12; pass++) {
            pos[0][0] = tip.x;
            pos[0][1] = tip.y;
            pos[0][2] = tip.z;
            for (int i = 0; i < NODES - 1; i++) {
                double dx = pos[i + 1][0] - pos[i][0], dy = pos[i + 1][1] - pos[i][1], dz = pos[i + 1][2] - pos[i][2];
                double d = Math.sqrt(dx * dx + dy * dy + dz * dz);
                if (d < 1.0E-6) continue;
                double k = (d - segment) / d * (i == 0 ? 1.0 : 0.5);
                if (i > 0) {
                    pos[i][0] += dx * k;
                    pos[i][1] += dy * k;
                    pos[i][2] += dz * k;
                }
                pos[i + 1][0] -= dx * k;
                pos[i + 1][1] -= dy * k;
                pos[i + 1][2] -= dz * k;
            }
        }
    }

    /** Dibuja el hilo como tramos finos y el flotador. */
    void draw(VertexConsumer out, PoseStack pose, float partialTick, int light) {
        double[][] p = new double[NODES][3];
        for (int i = 0; i < NODES; i++) {
            for (int a = 0; a < 3; a++) p[i][a] = Mth.lerp(partialTick, last[i][a], pos[i][a]);
        }
        for (int i = 0; i < NODES - 1; i++) {
            float dx = (float) (p[i + 1][0] - p[i][0]), dy = (float) (p[i + 1][1] - p[i][1]), dz = (float) (p[i + 1][2] - p[i][2]);
            float d = Mth.sqrt(dx * dx + dy * dy + dz * dz);
            if (d < 1.0E-4F) continue;
            pose.pushPose();
            pose.translate(p[i][0], p[i][1], p[i][2]);
            pose.mulPose(new Quaternionf().rotationTo(0, 1, 0, dx / d, dy / d, dz / d));
            pose.scale(0.3F, d, 0.3F);
            Meshes.draw(out, pose, "line", light);
            pose.popPose();
        }
        pose.pushPose();
        pose.translate(p[bobber][0], p[bobber][1], p[bobber][2]);
        Meshes.draw(out, pose, "bobber", light);
        pose.popPose();
    }
}
