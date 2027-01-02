package com.mimod.flag;

import com.mimod.ship.SamuraiShip;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;

import java.util.List;

/** Tu bandera: clic derecho junto a un barco terminado para izarla; agachado, se quita. */
public class CustomFlagItem extends Item {
    public CustomFlagItem(Properties properties) {
        super(properties);
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (level.isClientSide) return InteractionResultHolder.success(stack);
        SamuraiShip near = null;
        for (SamuraiShip ship : level.getEntitiesOfClass(SamuraiShip.class, player.getBoundingBox().inflate(24))) {
            if (!ship.building() && (near == null || ship.distanceToSqr(player) < near.distanceToSqr(player))) near = ship;
        }
        if (near == null) {
            player.displayClientMessage(Component.translatable("item.mi_mod.custom_flag.no_ship"), true);
            return InteractionResultHolder.fail(stack);
        }
        if (player.isShiftKeyDown()) near.removeFlag(player);
        else near.hoistFlag(player, stack);
        return InteractionResultHolder.consume(stack);
    }

    @Override
    public void appendHoverText(ItemStack stack, Level level, List<Component> text, TooltipFlag flag) {
        text.add(Component.translatable("item.mi_mod.custom_flag.hoist").withStyle(ChatFormatting.GOLD));
        text.add(Component.translatable("item.mi_mod.custom_flag.remove").withStyle(ChatFormatting.GRAY));
    }
}
