package com.mimod.client;

import com.mimod.water.Waves;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexFormat;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.BiomeColors;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.LightLayer;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RenderLevelStageEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.joml.Matrix4f;

/** Dibuja la superficie con la forma real de la simulacion: olas, ondas y espuma. */
@Mod.EventBusSubscriber(modid = "mi_mod", value = Dist.CLIENT)
public final class WaterRenderer {
    private WaterRenderer() {}

    private static final int N = WaterSimulation.N;
    private static final int RES = WaterSimulation.RES;
    // un poco por encima del agua normal para que los valles de las olas no queden tapados
    private static final double LIFT = 8.0 / 9.0 + Waves.MAX + 0.02;

    private static final float[] y = new float[(N + 1) * (N + 1)];

    @SubscribeEvent
    public static void onRender(RenderLevelStageEvent event) {
        if (event.getStage() != RenderLevelStageEvent.Stage.AFTER_TRANSLUCENT_BLOCKS) return;
        Minecraft mc = Minecraft.getInstance();
        ClientLevel level = mc.level;
        if (level == null || !WaterSimulation.active) return;

        float partial = event.getPartialTick();
        double seconds = (level.getGameTime() + partial) / 20.0;
        Vec3 camera = event.getCamera().getPosition();
        int ox = WaterSimulation.originX, oz = WaterSimulation.originZ, sy = WaterSimulation.surfaceY;

        for (int j = 0; j <= N; j++) {
            for (int i = 0; i <= N; i++) {
                int k = Math.min(j, N - 1) * N + Math.min(i, N - 1);
                float ripple = WaterSimulation.previous[k]
                        + (WaterSimulation.height[k] - WaterSimulation.previous[k]) * partial;
                y[j * (N + 1) + i] = (float) Waves.height(ox + i / (double) RES, oz + j / (double) RES, seconds)
                        + Math.max(-0.1F, ripple);
            }
        }

        float sun = Math.max(0.2F, level.getSkyDarken(partial));
        Matrix4f matrix = event.getPoseStack().last().pose();

        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        RenderSystem.enableDepthTest();
        RenderSystem.depthMask(false);
        RenderSystem.disableCull();
        RenderSystem.setShader(GameRenderer::getPositionColorShader);
        Tesselator tesselator = Tesselator.getInstance();
        BufferBuilder buffer = tesselator.getBuilder();
        buffer.begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_COLOR);

        BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
        for (int bz = 0; bz < WaterSimulation.BLOCKS; bz++) {
            for (int bx = 0; bx < WaterSimulation.BLOCKS; bx++) {
                if (!WaterSimulation.water[bz * WaterSimulation.BLOCKS + bx]) continue;
                pos.set(ox + bx, sy + 1, oz + bz);
                int tint = BiomeColors.getAverageWaterColor(level, pos);
                float light = Math.max(level.getBrightness(LightLayer.BLOCK, pos) / 15.0F,
                        level.getBrightness(LightLayer.SKY, pos) / 15.0F * sun);
                light = 0.12F + 0.88F * light;
                for (int cz = 0; cz < RES; cz++) {
                    for (int cx = 0; cx < RES; cx++) {
                        int i = bx * RES + cx, j = bz * RES + cz;
                        corner(buffer, matrix, camera, i, j, ox, oz, sy, tint, light);
                        corner(buffer, matrix, camera, i, j + 1, ox, oz, sy, tint, light);
                        corner(buffer, matrix, camera, i + 1, j + 1, ox, oz, sy, tint, light);
                        corner(buffer, matrix, camera, i + 1, j, ox, oz, sy, tint, light);
                    }
                }
            }
        }
        tesselator.end();
        RenderSystem.enableCull();
        RenderSystem.depthMask(true);
        RenderSystem.disableBlend();
    }

    /** Un vertice: la luz, el reflejo y la espuma salen de la pendiente del agua. */
    private static void corner(BufferBuilder buffer, Matrix4f matrix, Vec3 camera, int i, int j,
                               int ox, int oz, int sy, int tint, float light) {
        int row = N + 1;
        float h = y[j * row + i];
        float sx = (y[j * row + Math.min(i + 1, N)] - y[j * row + Math.max(i - 1, 0)]) * RES * 0.5F;
        float sz = (y[Math.min(j + 1, N) * row + i] - y[Math.max(j - 1, 0) * row + i]) * RES * 0.5F;

        double wx = ox + i / (double) RES, wy = sy + LIFT + h, wz = oz + j / (double) RES;
        float px = (float) (wx - camera.x), py = (float) (wy - camera.y), pz = (float) (wz - camera.z);

        float inv = (float) (1.0 / Math.sqrt(sx * sx * 4 + 1 + sz * sz * 4));
        float nx = -sx * 2 * inv, ny = inv, nz = -sz * 2 * inv;
        float dist = (float) Math.sqrt(px * px + py * py + pz * pz) + 0.0001F;
        float vx = -px / dist, vy = -py / dist, vz = -pz / dist;
        float facing = Math.min(1.0F, Math.abs(nx * vx + ny * vy + nz * vz));
        float fresnel = (float) Math.pow(1.0F - facing, 3.0F);

        float rx = 2 * (nx * vx + ny * vy + nz * vz) * nx - vx;
        float ry = 2 * (nx * vx + ny * vy + nz * vz) * ny - vy;
        float rz = 2 * (nx * vx + ny * vy + nz * vz) * nz - vz;
        float glint = (float) Math.pow(Math.max(0.0F, rx * 0.65F + ry * 0.6F + rz * 0.47F), 60.0);

        float shade = 1.0F + (-sx * 0.9F - sz * 0.6F) + h * 1.2F;
        float r = (tint >> 16 & 255) / 255.0F * 0.55F * shade;
        float g = (tint >> 8 & 255) / 255.0F * 0.80F * shade;
        float b = (tint & 255) / 255.0F * 0.92F * shade;

        r = mix(r, 0.62F, fresnel) + glint;
        g = mix(g, 0.78F, fresnel) + glint;
        b = mix(b, 0.95F, fresnel) + glint * 0.85F;

        float foam = Math.max(0.0F, Math.min(1.0F, (h - 0.075F) * 14.0F + ((float) Math.sqrt(sx * sx + sz * sz) - 0.28F) * 1.8F));
        r = mix(r, 0.95F, foam);
        g = mix(g, 0.98F, foam);
        b = mix(b, 1.0F, foam);

        float alpha = Math.min(0.96F, 0.5F + 0.4F * fresnel + foam * 0.4F + glint);
        buffer.vertex(matrix, px, py, pz).color(sat(r * light), sat(g * light), sat(b * light), alpha).endVertex();
    }

    private static float mix(float a, float b, float t) {
        return a + (b - a) * t;
    }

    private static float sat(float v) {
        return Math.max(0.0F, Math.min(1.0F, v));
    }
}
