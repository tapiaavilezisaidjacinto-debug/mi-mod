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
                if (open[i][j]) color[i][j] = BiomeColors.getAverageWaterColor(level, pos);
            }
        }
    }

    private static java.util.List<SamuraiShip> ships = java.util.List.of();

    /** Dentro de un barco no hay olas: taparian el piso de la bodega. */
    private static boolean inShip(double x, double z) {
        for (SamuraiShip ship : ships) {
            Vec3 p = ship.toLocal(new Vec3(x, ship.getY(), z));
            if (p.z > ShipLayout.STERN - 0.8 && p.z < ShipLayout.BOW + 0.8
                    && Math.abs(p.x) < ShipLayout.halfWidth(p.z) + 0.8) return true;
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
        ships = level.getEntitiesOfClass(SamuraiShip.class,
                new net.minecraft.world.phys.AABB(camera, camera).inflate(48));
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
        BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();

        int[][] corners = {{0, 0}, {0, 1}, {1, 1}, {1, 0}};
        double[] h = new double[4];
        for (int i = 0; i < SIZE; i++) {
            for (int j = 0; j < SIZE; j++) {
                if (!open[i][j]) continue;
                double total = 0;
                for (int c = 0; c < 4; c++) {
                    h[c] = rise(i + corners[c][0], j + corners[c][1], camera, time, strength);
                    total += h[c];
                }
                if (total < 0.01) continue;
                pos.set(originX + i, sea + 1, originZ + j);
                int light = LevelRenderer.getLightColor(level, pos);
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
