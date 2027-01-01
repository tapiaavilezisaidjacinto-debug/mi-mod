package com.mimod.client;

import com.mimod.Waves;
import com.mimod.ship.SamuraiShip;
import com.mimod.ship.ShipLayout;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.BiomeColors;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.inventory.InventoryMenu;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RenderLevelStageEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.joml.Matrix3f;
import org.joml.Matrix4f;

/** Olas con volumen sobre el mar cercano: una capa animada encima del agua, sin shaders. */
@Mod.EventBusSubscriber(modid = "mi_mod", value = Dist.CLIENT)
public final class WaveRenderer {
    private WaveRenderer() {}

    private static final int R = 32;                 // bloques alrededor
    private static final int SIZE = R * 2;
    private static final double HEIGHT = 0.42;       // altura de ola con buen tiempo

    private static final boolean[][] open = new boolean[SIZE][SIZE];
    private static final int[][] color = new int[SIZE][SIZE];
    private static final int[][] lights = new int[SIZE][SIZE];
    private static int originX, originZ;
    private static long scanned = Long.MIN_VALUE;
    private static ClientLevel scannedLevel;

    /** Mira que columnas son mar abierto (se repite cada tanto, no en cada cuadro). */
    private static void scan(ClientLevel level, int cx, int cz, int sea) {
        long now = level.getGameTime();
        if (level == scannedLevel && now - scanned < 30
                && Math.abs(cx - R - originX) < 5 && Math.abs(cz - R - originZ) < 5) return;
        scannedLevel = level;
        scanned = now;
        originX = cx - R;
        originZ = cz - R;
        BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
        for (int i = 0; i < SIZE; i++) {
            for (int j = 0; j < SIZE; j++) {
                pos.set(originX + i, sea, originZ + j);
                boolean water = level.getFluidState(pos).is(FluidTags.WATER) && level.getFluidState(pos).isSource();
                pos.setY(sea + 1);
                open[i][j] = water && level.getBlockState(pos).isAir();
                if (open[i][j]) {
                    color[i][j] = BiomeColors.getAverageWaterColor(level, pos);
                    lights[i][j] = LevelRenderer.getLightColor(level, pos);
                }
            }
        }
    }

    private static final java.util.List<double[]> hulls = new java.util.ArrayList<>();

    private static final double[][] rise = new double[SIZE + 1][SIZE + 1];   // altura de cada esquina

    /** Dentro de un barco no hay olas: taparian el piso de la bodega. */
    private static boolean inShip(double x, double z) {
        for (double[] ship : hulls) {       // x, z, seno, coseno
            double dx = x - ship[0], dz = z - ship[1];
            if (dx * dx + dz * dz > 200) continue;
            double across = dx * ship[3] + dz * ship[2], along = -dx * ship[2] + dz * ship[3];
            if (along > ShipLayout.STERN - 0.8 && along < ShipLayout.BOW + 0.8
                    && Math.abs(across) < ShipLayout.halfWidth(along) + 0.8) return true;
        }
        return false;
    }

    private static boolean open(int i, int j) {
        return i >= 0 && j >= 0 && i < SIZE && j < SIZE && open[i][j];
    }

    /** Altura de la ola en una esquina: cero junto a la orilla y lejos del jugador. */
    private static double rise(int i, int j, Vec3 camera, double time, float strength) {
        if (!open(i, j) || !open(i - 1, j) || !open(i, j - 1) || !open(i - 1, j - 1)) return 0;
        double x = originX + i, z = originZ + j;
        if (inShip(x, z)) return 0;
        double fade = Math.max(0, Math.min(1, (R - 2 - Math.hypot(x - camera.x, z - camera.z)) / 10));
        return Waves.shape(x, z, time) * HEIGHT * strength * fade;
    }

    @SubscribeEvent
    public static void onRender(RenderLevelStageEvent event) {
        if (event.getStage() != RenderLevelStageEvent.Stage.AFTER_TRANSLUCENT_BLOCKS) return;
        Minecraft mc = Minecraft.getInstance();
        ClientLevel level = mc.level;
        if (level == null) return;
        Vec3 camera = event.getCamera().getPosition();
        int sea = level.getSeaLevel() - 1;
        if (camera.y < sea + 1 || camera.y > sea + 48) return;

        scan(level, (int) Math.floor(camera.x), (int) Math.floor(camera.z), sea);
        hulls.clear();
        for (SamuraiShip ship : level.getEntitiesOfClass(SamuraiShip.class,
                new net.minecraft.world.phys.AABB(camera, camera).inflate(48))) {
            double yaw = Math.toRadians(ship.getYRot());
            hulls.add(new double[]{ship.getX(), ship.getZ(), Math.sin(yaw), Math.cos(yaw)});
        }
        double time = level.getGameTime() + event.getPartialTick();
        float strength = Waves.strength(level);
        double surface = sea + 8.0 / 9.0 + 0.012;

        TextureAtlasSprite sprite = mc.getTextureAtlas(InventoryMenu.BLOCK_ATLAS)
                .apply(new ResourceLocation("block/water_still"));
        RenderType type = RenderType.entityTranslucent(InventoryMenu.BLOCK_ATLAS);
        MultiBufferSource.BufferSource buffers = mc.renderBuffers().bufferSource();
        VertexConsumer out = buffers.getBuffer(type);
        PoseStack pose = event.getPoseStack();
        pose.pushPose();
        pose.translate(-camera.x, -camera.y, -camera.z);
        Matrix4f matrix = pose.last().pose();
        Matrix3f normal = pose.last().normal();
        org.joml.Vector3f look = event.getCamera().getLookVector();

        int[][] corners = {{0, 0}, {0, 1}, {1, 1}, {1, 0}};
        for (int i = 0; i <= SIZE; i++) {       // cada esquina se calcula una sola vez
            for (int j = 0; j <= SIZE; j++) rise[i][j] = rise(i, j, camera, time, strength);
        }
        double[] h = new double[4];
        for (int i = 0; i < SIZE; i++) {
            for (int j = 0; j < SIZE; j++) {
                if (!open[i][j]) continue;
                // lo que queda a la espalda no se ve
                double ax = originX + i + 0.5 - camera.x, az = originZ + j + 0.5 - camera.z;
                if (ax * look.x() + (surface - camera.y) * look.y() + az * look.z() < -2.0) continue;
                double total = 0;
                for (int c = 0; c < 4; c++) {
                    h[c] = rise[i + corners[c][0]][j + corners[c][1]];
                    total += h[c];
                }
                if (total < 0.01) continue;
                int light = lights[i][j];
                int rgb = color[i][j];
                for (int c = 0; c < 4; c++) {
                    // solo el color del agua: un poco mas oscuro en el valle, sin brillos ni espuma
                    float crest = (float) Math.max(0, Math.min(1, h[c] / (HEIGHT * strength)));
                    float shade = 0.62F + 0.3F * crest;
                    int r = (int) (((rgb >> 16) & 255) * shade);
                    int g = (int) (((rgb >> 8) & 255) * shade);
                    int b = (int) ((rgb & 255) * shade);
                    int alpha = (int) (Math.min(1, h[c] * 8) * 120);
                    out.vertex(matrix, originX + i + corners[c][0], (float) (surface + h[c]), originZ + j + corners[c][1])
                            .color(r, g, b, alpha)
                            .uv(corners[c][0] == 0 ? sprite.getU0() : sprite.getU1(),
                                    corners[c][1] == 0 ? sprite.getV0() : sprite.getV1())
                            .overlayCoords(OverlayTexture.NO_OVERLAY).uv2(light)
                            .normal(normal, 0, 1, 0).endVertex();
                }
            }
        }
        pose.popPose();
        buffers.endBatch(type);
    }
}
