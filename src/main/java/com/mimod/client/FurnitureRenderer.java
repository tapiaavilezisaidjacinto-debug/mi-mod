package com.mimod.client;

import com.mimod.furniture.Fishing;
import com.mimod.furniture.Furniture;
import com.mimod.furniture.FurnitureBlock;
import com.mimod.furniture.FurnitureBlockEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.core.BlockPos;
import net.minecraft.world.phys.Vec3;

import java.util.Map;
import java.util.WeakHashMap;

/** El sedal de la pesca colocada en el mundo (el resto es un modelo de bloque). */
public class FurnitureRenderer implements BlockEntityRenderer<FurnitureBlockEntity> {
    private final Map<FurnitureBlockEntity, FishingLine> lines = new WeakHashMap<>();

    public FurnitureRenderer(BlockEntityRendererProvider.Context context) {}

    @Override
    public void render(FurnitureBlockEntity entity, float partialTick, PoseStack pose, MultiBufferSource buffers,
                       int light, int overlay) {
        if (!(entity.getBlockState().getBlock() instanceof FurnitureBlock block) || block.type != Furniture.FISHER
                || entity.getLevel() == null) return;
        BlockPos at = entity.getBlockPos();
        Vec3 tip = entity.rodTip();
        Double water = Fishing.waterUnder(entity.getLevel(), tip);
        Vec3 local = tip.subtract(at.getX(), at.getY(), at.getZ());

        FishingLine line = lines.computeIfAbsent(entity, e -> new FishingLine());
        line.update(local, water == null ? Double.NaN : water - at.getY(), entity.fishingState(),
                entity.fishingProgress(), (int) entity.getLevel().getGameTime(), 0);
        VertexConsumer out = buffers.getBuffer(RenderType.entityCutoutNoCull(Meshes.PROPS));
        line.draw(out, pose, partialTick, light);
    }

    @Override
    public boolean shouldRenderOffScreen(FurnitureBlockEntity entity) {
        return true;
    }
}
