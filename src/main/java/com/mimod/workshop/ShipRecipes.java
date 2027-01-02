package com.mimod.workshop;

import net.minecraft.tags.ItemTags;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.Ingredient;

import java.util.LinkedHashMap;
import java.util.Map;

/** Los materiales de cada pieza del barco. */
public final class ShipRecipes {
    private ShipRecipes() {}

    public static Ingredient ingredient(char key) {
        return switch (key) {
            case 'P' -> Ingredient.of(ItemTags.PLANKS);
            case 'L' -> Ingredient.of(ItemTags.LOGS);
            case 'W' -> Ingredient.of(ItemTags.WOOL);
            case 'C' -> Ingredient.of(ItemTags.COALS);
            case 'N' -> Ingredient.of(Items.IRON_NUGGET);
            case 'I' -> Ingredient.of(Items.IRON_INGOT);
            case 'B' -> Ingredient.of(Items.IRON_BLOCK);
            case 'S' -> Ingredient.of(Items.STICK);
            case 'R' -> Ingredient.of(Items.RED_DYE);
            case 'T' -> Ingredient.of(Items.STRING);
            default -> Ingredient.EMPTY;
        };
    }

    /** Cuanto hace falta de cada material. */
    public static Map<Character, Integer> materials(ShipPart part) {
        Map<Character, Integer> out = new LinkedHashMap<>();
        for (String row : part.pattern) {
            for (char key : row.toCharArray()) {
                if (key != '.') out.merge(key, 1, Integer::sum);
            }
        }
        return out;
    }

    /** Cuanto de ese material lleva el jugador. */
    public static int count(Inventory inventory, char key) {
        Ingredient wanted = ingredient(key);
        int n = 0;
        for (ItemStack stack : inventory.items) {
            if (wanted.test(stack)) n += stack.getCount();
        }
        return n;
    }

    public static boolean enough(Inventory inventory, ShipPart part) {
        for (var need : materials(part).entrySet()) {
            if (count(inventory, need.getKey()) < need.getValue()) return false;
        }
        return true;
    }

    public static void consume(Inventory inventory, ShipPart part) {
        materials(part).forEach((key, amount) -> {
            Ingredient wanted = ingredient(key);
            int left = amount;
            for (ItemStack stack : inventory.items) {
                if (left > 0 && wanted.test(stack)) {
                    int take = Math.min(left, stack.getCount());
                    stack.shrink(take);
                    left -= take;
                }
            }
        });
        inventory.setChanged();
    }
}
