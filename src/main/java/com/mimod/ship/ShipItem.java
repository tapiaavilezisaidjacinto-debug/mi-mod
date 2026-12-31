package com.mimod.ship;

import com.mimod.KatanaMod;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

/** Bota el barco: apunta al agua (hasta 40 bloques) y haz clic derecho. */
public class ShipItem extends Item {
    public ShipItem(Properties properties) {
        super(properties);
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        Vec3 eye = player.getEyePosition();
        BlockHitResult hit = level.clip(new ClipContext(eye, eye.add(player.getLookAngle().scale(40)),
                ClipContext.Block.OUTLINE, ClipContext.Fluid.ANY, player));
        BlockPos pos = hit.getBlockPos();
        if (hit.getType() != HitResult.Type.BLOCK || !level.getFluidState(pos).is(FluidTags.WATER)) {
            if (!level.isClientSide) {
                player.displayClientMessage(Component.translatable("entity.mi_mod.samurai_ship.need_water"), true);
            }
            return InteractionResultHolder.fail(stack);
        }
        while (level.getFluidState(pos.above()).is(FluidTags.WATER)) pos = pos.above();

        SamuraiShip ship = KatanaMod.SHIP.get().create(level);
        if (ship == null) return InteractionResultHolder.fail(stack);
        // un poco mas alla de donde apuntas, para que la popa no caiga encima de ti
        Vec3 away = Vec3.directionFromRotation(0, player.getYRot());
        Vec3 side = new Vec3(-away.z, 0, away.x);
        ship.moveTo(hit.getLocation().x + side.x * 2, pos.getY() + 0.9 - ShipLayout.DRAFT,
                hit.getLocation().z + side.z * 2, player.getYRot() + 90, 0);
        if (!level.isClientSide) {
            if (stack.hasTag() && stack.getTag().contains("Layout")) ship.applyLayout(stack.getTag().getList("Layout", 10));
            level.addFreshEntity(ship);
            if (!player.getAbilities().instabuild) stack.shrink(1);
        }
        return InteractionResultHolder.sidedSuccess(stack, level.isClientSide());
    }
}
