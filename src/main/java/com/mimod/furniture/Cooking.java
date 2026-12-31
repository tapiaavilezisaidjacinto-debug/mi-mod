package com.mimod.furniture;

import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.item.crafting.SmeltingRecipe;

import java.util.Optional;

/** El horno cocina de una vez toda la comida cruda que llevas en la mano. */
public final class Cooking {
    private Cooking() {}

    public static void cook(ServerPlayer player) {
        ItemStack held = player.getMainHandItem();
        Optional<SmeltingRecipe> recipe = player.level().getRecipeManager()
                .getRecipeFor(RecipeType.SMELTING, new SimpleContainer(held.copy()), player.level());
        ItemStack result = recipe.map(r -> r.getResultItem(player.level().registryAccess())).orElse(ItemStack.EMPTY);
        if (held.isEmpty() || result.isEmpty() || !result.isEdible()) {
            player.displayClientMessage(Component.translatable("entity.mi_mod.samurai_ship.no_food"), true);
            return;
        }
        int count = held.getCount();
        held.shrink(count);
        ItemStack cooked = result.copy();
        cooked.setCount(count);
        if (!player.getInventory().add(cooked)) player.drop(cooked, false);
        player.level().playSound(null, player.getX(), player.getY(), player.getZ(),
                SoundEvents.FURNACE_FIRE_CRACKLE, SoundSource.BLOCKS, 1.0F, 1.0F);
    }
}
