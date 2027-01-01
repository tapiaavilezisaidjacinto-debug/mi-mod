package com.mimod.workshop;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;

import java.util.List;

public class ShipPartItem extends Item {
    public final ShipPart part;

    public ShipPartItem(ShipPart part) {
        super(new Item.Properties());
        this.part = part;
    }

    @Override
    public void appendHoverText(ItemStack stack, Level level, List<Component> text, TooltipFlag flag) {
        text.add(Component.translatable("tooltip.mi_mod.part_needed", part.needed).withStyle(ChatFormatting.GOLD));
    }
}
