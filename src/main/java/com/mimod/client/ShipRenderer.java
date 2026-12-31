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
    private static final ResourceLocation PROPS = new ResourceLocation("mi_mod", "textures/entity/ship_props.png");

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
        float drop, lastDrop;   // cuanto ha bajado el ancla (0 a 1)
    }

    private final Map<SamuraiShip, Rig> rigs = new WeakHashMap<>();
    private final Map<String, List<float[]>> meshes = new java.util.HashMap<>();

    public ShipRenderer(EntityRendererProvider.Context context) {
        super(context);
        this.shadowRadius = 0.0F;
    }

    @Override
    public ResourceLocation getTextureLocation(SamuraiShip ship) {
        return TEXTURE;
    }

    /** Lee una malla (x y z u v nx ny nz por vertice) una sola vez. */
    private List<float[]> mesh(String name) {
        return meshes.computeIfAbsent(name, n -> {
            List<float[]> list = new ArrayList<>();
            ResourceLocation file = new ResourceLocation("mi_mod", "ship/" + n + ".txt");
            try (BufferedReader reader = Minecraft.getInstance().getResourceManager().openAsReader(file)) {
                String line;
                while ((line = reader.readLine()) != null) {
                    String[] parts = line.trim().split(" ");
                    float[] v = new float[parts.length];
                    for (int i = 0; i < parts.length; i++) v[i] = Float.parseFloat(parts[i]);
                    list.add(v);
                }
            } catch (IOException e) {
                throw new IllegalStateException("No se pudo leer el modelo del barco: " + n, e);
            }
            return list;
        });
    }

    private void drawMesh(VertexConsumer out, PoseStack pose, String name, int light) {
        Matrix4f matrix = pose.last().pose();
        Matrix3f normal = pose.last().normal();
        for (float[] v : mesh(name)) {
            vertex(out, matrix, normal, v[0], v[1], v[2], v[3], v[4], v[5], v[6], v[7], light);
        }
    }

    @Override
    public void render(SamuraiShip ship, float yaw, float partialTick, PoseStack pose,
                       MultiBufferSource buffers, int light) {
        pose.pushPose();
        pose.mulPose(Axis.YP.rotationDegrees(-yaw));
        pose.pushPose();
        pose.scale(com.mimod.ship.ShipLayout.SCALE, com.mimod.ship.ShipLayout.SCALE, com.mimod.ship.ShipLayout.SCALE);
        Matrix4f matrix = pose.last().pose();
        Matrix3f normal = pose.last().normal();
        VertexConsumer out = buffers.getBuffer(RenderType.entityCutoutNoCull(TEXTURE));
        drawMesh(out, pose, "hull", light);

        Rig rig = update(ship);
        for (int n = 0; n < rig.cloths.length; n++) {
            float[] area = n < 3 ? SAIL : n < 6 ? PENNANT : FLAG;
            draw(out, matrix, normal, rig.cloths[n], area, partialTick, light);
        }
        pose.popPose();     // lo que sigue va en tamano real (bloques)

        VertexConsumer props = buffers.getBuffer(RenderType.entityCutoutNoCull(PROPS));
        anchor(props, pose, Mth.lerp(partialTick, rig.lastDrop, rig.drop), light);
        // los muebles solo se dibujan de cerca, para no gastar rendimiento
        if (entityRenderDispatcher.distanceToSqr(ship) < 48 * 48) {
            drawMesh(props, pose, "props", light);
            drawMesh(props, pose, "glow", net.minecraft.client.renderer.LightTexture.FULL_BRIGHT);
        }
        pose.popPose();
        super.render(ship, yaw, partialTick, pose, buffers, light);
    }

    /** Ancla colgada a un costado de la proa; baja al agua cuando se echa. */
    private void anchor(VertexConsumer out, PoseStack pose, float drop, int light) {
        double y = 2.0 - 6.0 * drop;
        double top = com.mimod.ship.ShipLayout.deck(8.8) + 1.05;

        pose.pushPose();                            // cuerda desde la serviola hasta la argolla
        pose.translate(3.3, y + 2.85, 8.8);
        pose.scale(1.0F, (float) (top - (y + 2.85)), 1.0F);
        drawMesh(out, pose, "line", light);
        pose.popPose();

        pose.pushPose();
        pose.translate(3.3, y, 8.8);
        pose.mulPose(Axis.YP.rotationDegrees(90));
        drawMesh(out, pose, "anchor", light);
        pose.popPose();
    }

    private Rig update(SamuraiShip ship) {
        Rig rig = rigs.computeIfAbsent(ship, s -> new Rig());
        if (rig.time == Integer.MIN_VALUE) {
            rig.time = ship.tickCount - 40;          // empieza ya inflada
            rig.furl = ship.sailsOpen() ? 0 : 1;
            rig.drop = rig.lastDrop = ship.anchored() ? 1 : 0;
        }
        rig.time = Math.max(rig.time, ship.tickCount - 40);

        // movimiento del barco respecto a su proa, y cuanto esta girando
        float radians = ship.getYRot() * Mth.DEG_TO_RAD;
        double dx = ship.getX() - ship.xOld, dz = ship.getZ() - ship.zOld;
        float speed = (float) (-Mth.sin(radians) * dx + Mth.cos(radians) * dz) / 2.0F;
        float turning = Mth.wrapDegrees(ship.getYRot() - ship.yRotO);

        while (rig.time < ship.tickCount) {
            rig.time++;
            rig.lastDrop = rig.drop;
            rig.drop = Mth.approach(rig.drop, ship.anchored() ? 1 : 0, 0.025F);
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
