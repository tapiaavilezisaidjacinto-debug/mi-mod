package com.mimod.workshop;

import com.mimod.KatanaMod;
import net.minecraft.world.Container;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;

import java.util.function.Predicate;

/** La mesa japonesa: solo fabrica piezas del barco. Casillas: 0 resultado, 1-9 cuadricula, 10-45 inventario. */
public class ShipWorkshopMenu extends AbstractContainerMenu {
    private final SimpleContainer grid = new SimpleContainer(9) {
        @Override
        public void setChanged() {
            super.setChanged();
            ShipWorkshopMenu.this.slotsChanged(this);
        }
    };
    private final SimpleContainer result = new SimpleContainer(1);
    private final Predicate<Player> valid;

    public ShipWorkshopMenu(int id, Inventory inventory) {
        this(id, inventory, player -> true);
    }

    public ShipWorkshopMenu(int id, Inventory inventory, Predicate<Player> valid) {
        super(KatanaMod.WORKSHOP_MENU.get(), id);
        this.valid = valid;
        addSlot(new Slot(result, 0, 124, 35) {
            @Override
            public boolean mayPlace(ItemStack stack) {
                return false;
            }

            @Override
            public void onTake(Player player, ItemStack stack) {
                for (int i = 0; i < 9; i++) {
                    if (!grid.getItem(i).isEmpty()) grid.removeItem(i, 1);
                }
                super.onTake(player, stack);
            }
        });
        for (int i = 0; i < 9; i++) addSlot(new Slot(grid, i, 30 + i % 3 * 18, 17 + i / 3 * 18));
        for (int row = 0; row < 3; row++) {
            for (int col = 0; col < 9; col++) {
                addSlot(new Slot(inventory, 9 + row * 9 + col, 8 + col * 18, 84 + row * 18));
            }
        }
        for (int col = 0; col < 9; col++) addSlot(new Slot(inventory, col, 8 + col * 18, 142));
    }

    @Override
    public void slotsChanged(Container container) {
        if (container == grid) result.setItem(0, ShipRecipes.result(grid));
    }

    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        Slot slot = slots.get(index);
        if (!slot.hasItem()) return ItemStack.EMPTY;
        ItemStack stack = slot.getItem();
        ItemStack copy = stack.copy();
        if (index == 0) {
            if (!moveItemStackTo(stack, 10, 46, true)) return ItemStack.EMPTY;
        } else if (index < 10) {
            if (!moveItemStackTo(stack, 10, 46, false)) return ItemStack.EMPTY;
        } else if (!moveItemStackTo(stack, 1, 10, false)) {
            boolean moved = index < 37 ? moveItemStackTo(stack, 37, 46, false) : moveItemStackTo(stack, 10, 37, false);
            if (!moved) return ItemStack.EMPTY;
        }
        if (stack.isEmpty()) slot.setByPlayer(ItemStack.EMPTY);
        else slot.setChanged();
        if (stack.getCount() == copy.getCount()) return ItemStack.EMPTY;
        slot.onTake(player, stack);
        if (index == 0 && !stack.isEmpty()) player.drop(stack, false);   // lo que no cupo
        return copy;
    }

    @Override
    public boolean canTakeItemForPickAll(ItemStack stack, Slot slot) {
        return slot.container != result && super.canTakeItemForPickAll(stack, slot);
    }

    @Override
    public boolean stillValid(Player player) {
        return valid.test(player);
    }

    @Override
    public void removed(Player player) {
        super.removed(player);
        if (!player.level().isClientSide) clearContainer(player, grid);
    }
}
