package com.mimod;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.SwordItem;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.Tiers;
import net.minecraft.world.level.Level;

import javax.annotation.Nullable;
import java.util.List;

public class KatanaItem extends SwordItem {
    public KatanaItem(Properties properties) {
        super(Tiers.DIAMOND, 4, -2.0F, properties);
    }

    /** Clic derecho: Golondrina. Agachado + clic derecho: Ira del Cielo. */
    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (player.getCooldowns().isOnCooldown(this)) {
            return InteractionResultHolder.fail(stack);
        }
        player.swing(hand, true);
        if (player instanceof ServerPlayer serverPlayer) {
            if (player.isShiftKeyDown()) {
                KatanaSkills.heavensWrath(serverPlayer);
                player.getCooldowns().addCooldown(this, 300); // 15 segundos
            } else {
                KatanaSkills.swallow(serverPlayer);
                player.getCooldowns().addCooldown(this, 160); // 8 segundos
            }
            stack.hurtAndBreak(2, player, p -> p.broadcastBreakEvent(hand));
        }
        return InteractionResultHolder.sidedSuccess(stack, level.isClientSide());
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable("item.mi_mod.katana.ability").withStyle(ChatFormatting.AQUA));
        tooltip.add(Component.translatable("item.mi_mod.katana.ability2").withStyle(ChatFormatting.GOLD));
    }
}
