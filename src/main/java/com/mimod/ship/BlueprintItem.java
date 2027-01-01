package com.mimod.ship;

import com.mimod.KatanaMod;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

import java.util.List;

/** El plano del barco: clic derecho en el agua empieza la obra (y no se gasta). */
public class BlueprintItem extends Item {
    public BlueprintItem(Properties properties) {
        super(properties);
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        Vec3 eye = player.getEyePosition();
        BlockHitResult hit = level.clip(new ClipContext(eye, eye.add(player.getLookAngle().scale(24)),
                ClipContext.Block.OUTLINE, ClipContext.Fluid.ANY, player));
        BlockPos pos = hit.getBlockPos();
        if (hit.getType() != HitResult.Type.BLOCK || !level.getFluidState(pos).is(FluidTags.WATER)) {
            return InteractionResultHolder.pass(stack);
        }
        if (!level.getEntitiesOfClass(SamuraiShip.class, player.getBoundingBox().inflate(24)).isEmpty()) {
            if (!level.isClientSide) {
                player.displayClientMessage(Component.translatable("entity.mi_mod.samurai_ship.too_close"), true);
            }
            return InteractionResultHolder.fail(stack);
        }
        while (level.getFluidState(pos.above()).is(FluidTags.WATER)) pos = pos.above();

        if (!level.isClientSide) {
            SamuraiShip ship = KatanaMod.SHIP.get().create(level);
            if (ship == null) return InteractionResultHolder.fail(stack);
            // de costado frente a ti, sin caerte encima
            Vec3 away = Vec3.directionFromRotation(0, player.getYRot());
            ship.moveTo(hit.getLocation().x + away.x * 5, pos.getY() + 0.9 - ShipLayout.DRAFT,
                    hit.getLocation().z + away.z * 5, player.getYRot() + 90, 0);
            ship.startBuilding();
            level.addFreshEntity(ship);
            player.displayClientMessage(Component.translatable("entity.mi_mod.samurai_ship.site"), true);
        }
        return InteractionResultHolder.sidedSuccess(stack, level.isClientSide());
    }

    @Override
    public void appendHoverText(ItemStack stack, Level level, List<Component> text, TooltipFlag flag) {
        text.add(Component.translatable("tooltip.mi_mod.blueprint").withStyle(ChatFormatting.GRAY));
    }
}
