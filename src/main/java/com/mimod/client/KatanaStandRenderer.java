package com.mimod.client;

import com.mimod.KatanaStandBlock;
import com.mimod.KatanaStandBlockEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;

public class KatanaStandRenderer implements BlockEntityRenderer<KatanaStandBlockEntity> {
    public KatanaStandRenderer(BlockEntityRendererProvider.Context context) {}

    @Override
    public void render(KatanaStandBlockEntity stand, float partialTick, PoseStack pose,
                       MultiBufferSource buffers, int light, int overlay) {
        ItemStack katana = stand.getKatana();
        if (katana.isEmpty()) return;
        float yaw = stand.getBlockState().getValue(KatanaStandBlock.FACING).toYRot();
        pose.pushPose();
        pose.translate(0.5, 0.0, 0.5);
        pose.mulPose(Axis.YP.rotationDegrees(180.0F - yaw));
        pose.translate(0.0, 1.05, -0.047);                 // altura de los apoyos
        pose.mulPose(Axis.YP.rotationDegrees(180.0F));     // mango a la izquierda
        pose.translate(-0.04, 0.0, 0.0);
        pose.mulPose(Axis.ZP.rotationDegrees(-45.0F));     // el modelo esta en diagonal
        Minecraft.getInstance().getItemRenderer().renderStatic(katana, ItemDisplayContext.NONE,
                light, overlay, pose, buffers, stand.getLevel(), 0);
        pose.popPose();
    }
}
