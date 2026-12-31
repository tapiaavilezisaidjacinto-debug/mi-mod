package com.mimod.client;

import com.mimod.ship.SamuraiShip;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import org.joml.Matrix3f;
import org.joml.Matrix4f;

import java.io.BufferedReader;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;

/** Dibuja el casco (malla propia) y las velas y banderas simuladas. */
public class ShipRenderer extends EntityRenderer<SamuraiShip> {
    private static final ResourceLocation TEXTURE = new ResourceLocation("mi_mod", "textures/entity/samurai_ship.png");
    private static final ResourceLocation MESH = new ResourceLocation("mi_mod", "ship/hull.txt");

    // zonas de la textura (pixeles de 1024): x, y, ancho, alto
    private static final float[] SAIL = {0, 512, 384, 512};
    private static final float[] FLAG = {384, 512, 256, 256};
    private static final float[] PENNANT = {640, 512, 256, 128};

    private static final class Rig {
        final Cloth[] cloths = {
                new Cloth(false, 0, 7.58F, -2.05F, 3.0F, 3.5F, 11, 13),
                new Cloth(false, 0, 8.78F, 0.65F, 4.2F, 5.0F, 13, 17),
                new Cloth(false, 0, 6.58F, 3.35F, 2.8F, 3.1F, 10, 11),
                new Cloth(true, 0, 8.25F, -2.3F, 1.5F, 0.42F, 9, 4),
                new Cloth(true, 0, 9.55F, 0.4F, 2.0F, 0.5F, 11, 4),
                new Cloth(true, 0, 7.15F, 3.1F, 1.3F, 0.38F, 8, 4),
                new Cloth(true, 1.2F, 5.55F, -4.9F, 1.5F, 1.45F, 9, 8)};
        int time = Integer.MIN_VALUE;
        float furl;
    }

    private final Map<SamuraiShip, Rig> rigs = new WeakHashMap<>();
    private List<float[]> hull;

    public ShipRenderer(EntityRendererProvider.Context context) {
        super(context);
        this.shadowRadius = 2.0F;
    }

    @Override
    public ResourceLocation getTextureLocation(SamuraiShip ship) {
        return TEXTURE;
    }

    private List<float[]> hull() {
        if (hull == null) {
            hull = new ArrayList<>();
            try (BufferedReader reader = Minecraft.getInstance().getResourceManager().openAsReader(MESH)) {
                String line;
                while ((line = reader.readLine()) != null) {
                    String[] parts = line.trim().split(" ");
                    float[] v = new float[parts.length];
                    for (int i = 0; i < parts.length; i++) v[i] = Float.parseFloat(parts[i]);
                    hull.add(v);
                }
            } catch (IOException e) {
                throw new IllegalStateException("No se pudo leer el modelo del barco", e);
            }
        }
        return hull;
    }

    @Override
    public void render(SamuraiShip ship, float yaw, float partialTick, PoseStack pose,
                       MultiBufferSource buffers, int light) {
        pose.pushPose();
        pose.mulPose(Axis.YP.rotationDegrees(-yaw));
        // balanceo suave con el mar
        float t = ship.tickCount + partialTick;
        pose.mulPose(Axis.ZP.rotationDegrees(Mth.sin(t * 0.045F) * 1.3F));
        pose.mulPose(Axis.XP.rotationDegrees(Mth.sin(t * 0.031F) * 0.8F));

        Matrix4f matrix = pose.last().pose();
        Matrix3f normal = pose.last().normal();
        VertexConsumer out = buffers.getBuffer(RenderType.entityCutoutNoCull(TEXTURE));
        for (float[] v : hull()) {
            vertex(out, matrix, normal, v[0], v[1], v[2], v[3], v[4], v[5], v[6], v[7], light);
        }

        Rig rig = update(ship);
        for (int n = 0; n < rig.cloths.length; n++) {
            float[] area = n < 3 ? SAIL : n < 6 ? PENNANT : FLAG;
            draw(out, matrix, normal, rig.cloths[n], area, partialTick, light);
        }
        pose.popPose();
        super.render(ship, yaw, partialTick, pose, buffers, light);
    }

    private Rig update(SamuraiShip ship) {
        Rig rig = rigs.computeIfAbsent(ship, s -> new Rig());
        if (rig.time == Integer.MIN_VALUE) {
            rig.time = ship.tickCount - 40;          // empieza ya inflada
            rig.furl = ship.sailsOpen() ? 0 : 1;
        }
        rig.time = Math.max(rig.time, ship.tickCount - 40);

        // movimiento del barco respecto a su proa, y cuanto esta girando
        float radians = ship.getYRot() * Mth.DEG_TO_RAD;
        double dx = ship.getX() - ship.xOld, dz = ship.getZ() - ship.zOld;
        float speed = (float) (-Mth.sin(radians) * dx + Mth.cos(radians) * dz);
        float turning = Mth.wrapDegrees(ship.getYRot() - ship.yRotO);

        while (rig.time < ship.tickCount) {
            rig.time++;
            rig.furl = Mth.approach(rig.furl, ship.sailsOpen() ? 0 : 1, 0.04F);
            float breeze = 0.0075F + 0.002F * Mth.sin(rig.time * 0.013F);
            for (int n = 0; n < rig.cloths.length; n++) {
                Cloth cloth = rig.cloths[n];
                float side = turning * 0.0012F;
                float ahead = n < 3 ? breeze + speed * 0.006F : -Math.max(0, speed) * 0.004F;
                cloth.step(rig.time, side, ahead, n < 3 ? rig.furl : 0);
            }
        }
        return rig;
    }

    private void draw(VertexConsumer out, Matrix4f matrix, Matrix3f normal, Cloth c,
                      float[] area, float partialTick, int light) {
        float[][] p = new float[c.pos.length][3];
        for (int k = 0; k < p.length; k++) {
            for (int a = 0; a < 3; a++) p[k][a] = Mth.lerp(partialTick, c.last[k][a], c.pos[k][a]);
        }
        for (int j = 0; j < c.rows - 1; j++) {
            for (int i = 0; i < c.cols - 1; i++) {
                int[] quad = {j * c.cols + i, j * c.cols + i + 1, (j + 1) * c.cols + i + 1, (j + 1) * c.cols + i};
                float[] a = p[quad[0]], b = p[quad[2]], d = p[quad[1]], e = p[quad[3]];
                float ux = b[0] - a[0], uy = b[1] - a[1], uz = b[2] - a[2];
                float vx = e[0] - d[0], vy = e[1] - d[1], vz = e[2] - d[2];
                float nx = uy * vz - uz * vy, ny = uz * vx - ux * vz, nz = ux * vy - uy * vx;
                float len = Mth.sqrt(nx * nx + ny * ny + nz * nz) + 1.0E-6F;
                for (int q = 0; q < 4; q++) {
                    int k = quad[q];
                    float u = (k % c.cols) / (float) (c.cols - 1), v = (k / c.cols) / (float) (c.rows - 1);
                    vertex(out, matrix, normal, p[k][0], p[k][1], p[k][2],
                            (area[0] + 1 + u * (area[2] - 2)) / 1024.0F, (area[1] + 1 + v * (area[3] - 2)) / 1024.0F,
                            nx / len, ny / len, nz / len, light);
                }
            }
        }
    }

    private static void vertex(VertexConsumer out, Matrix4f matrix, Matrix3f normal, float x, float y, float z,
                               float u, float v, float nx, float ny, float nz, int light) {
        out.vertex(matrix, x, y, z).color(255, 255, 255, 255).uv(u, v)
                .overlayCoords(OverlayTexture.NO_OVERLAY).uv2(light).normal(normal, nx, ny, nz).endVertex();
    }
}
