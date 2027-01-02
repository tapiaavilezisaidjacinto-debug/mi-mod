package com.mimod.workshop;

import com.mimod.KatanaMod;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.Container;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.Ingredient;

/** Compara la cuadricula de la mesa con las piezas del barco. */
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

    /** Lo que sale con lo que hay en las 9 casillas; el dibujo puede estar en cualquier esquina. */
    public static ItemStack result(Container grid) {
        int left = 3, top = 3;
        for (int i = 0; i < 9; i++) {
            if (grid.getItem(i).isEmpty()) continue;
            left = Math.min(left, i % 3);
            top = Math.min(top, i / 3);
        }
        if (left == 3) return ItemStack.EMPTY;
        for (ShipPart part : ShipPart.values()) {
            if (matches(part, grid, left, top)) {
                return new ItemStack(KatanaMod.partItem(part), part.output);
            }
        }
        return ItemStack.EMPTY;
    }

    private static boolean matches(ShipPart part, Container grid, int left, int top) {
        for (int row = 0; row < 3; row++) {
            for (int col = 0; col < 3; col++) {
                ItemStack stack = grid.getItem(row * 3 + col);
                int r = row - top, c = col - left;
                char key = r >= 0 && r < part.pattern.length && c >= 0 && c < part.pattern[r].length()
                        ? part.pattern[r].charAt(c) : '.';
                if (key == '.' ? !stack.isEmpty() : !ingredient(key).test(stack)) return false;
            }
        }
        // que el dibujo entero quepa en la cuadricula
        for (int r = 0; r < part.pattern.length; r++) {
            for (int c = 0; c < part.pattern[r].length(); c++) {
                if (part.pattern[r].charAt(c) != '.' && (r + top > 2 || c + left > 2)) return false;
            }
        }
        return true;
    }
}
