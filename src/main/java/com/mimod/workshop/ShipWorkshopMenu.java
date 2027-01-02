package com.mimod.workshop;

import com.mimod.KatanaMod;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.inventory.SimpleContainerData;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;

import java.util.function.Predicate;

/**
 * La mesa japonesa: se elige la pieza, se pulsa fabricar y sale en la casilla de piezas terminadas.
 * Casillas: 0 pieza terminada, 1-27 inventario, 28-36 barra de acceso.
 */
public class ShipWorkshopMenu extends AbstractContainerMenu {
    /** Botones: 0-49 fabricar una vez esa pieza, 50-99 fabricar todas las que se pueda. */
    public static final int ALL = 50, TAKE = 100, STORE = 101;
    public static final int TIME = 16;      // ticks que tarda una pieza

    private final SimpleContainer output = new SimpleContainer(1);
    private final ContainerData data = new SimpleContainerData(2);   // progreso y pieza+1
    private final Inventory inventory;
    private final Predicate<Player> valid;
    private boolean repeat;

    public ShipWorkshopMenu(int id, Inventory inventory) {
        this(id, inventory, player -> true);
    }

    public ShipWorkshopMenu(int id, Inventory inventory, Predicate<Player> valid) {
        super(KatanaMod.WORKSHOP_MENU.get(), id);
        this.inventory = inventory;
        this.valid = valid;
        addSlot(new Slot(output, 0, 352, 103) {
            @Override
            public boolean mayPlace(ItemStack stack) {
                return false;
            }
        });
        for (int row = 0; row < 3; row++) {
            for (int col = 0; col < 9; col++) {
                addSlot(new Slot(inventory, 9 + row * 9 + col, 146 + col * 18, 196 + row * 18));
            }
        }
        for (int col = 0; col < 9; col++) addSlot(new Slot(inventory, col, 146 + col * 18, 253));
        addDataSlots(data);
    }

    public int progress() {
        return data.get(0);
    }

    /** La pieza que se esta fabricando, o null. */
    public ShipPart crafting() {
        int i = data.get(1) - 1;
        return i >= 0 && i < ShipPart.values().length ? ShipPart.values()[i] : null;
    }

    /** Si la casilla de salida tiene sitio para otra tanda de esa pieza. */
    public boolean fits(ShipPart part) {
        ItemStack out = slots.get(0).getItem();
        return out.isEmpty() || out.is(KatanaMod.partItem(part)) && out.getCount() + part.output <= out.getMaxStackSize();
    }

    private void stop() {
        data.set(0, 0);
        data.set(1, 0);
        repeat = false;
    }

    @Override
    public boolean clickMenuButton(Player player, int id) {
        if (id == TAKE || id == STORE) {
            ItemStack out = slots.get(0).getItem();
            if (!out.isEmpty()) {
                // "recoger" la deja a mano; "guardar", en la mochila
                if (id == TAKE) moveItemStackTo(out, 28, 37, false);
                if (!out.isEmpty()) moveItemStackTo(out, 1, 28, false);
                if (!out.isEmpty() && id == STORE) moveItemStackTo(out, 28, 37, false);
                slots.get(0).setChanged();
            }
            return true;
        }
        int part = id % ALL;
        if (id < 0 || id >= TAKE || part >= ShipPart.values().length) return false;
        ShipPart wanted = ShipPart.values()[part];
        if (crafting() != null || !fits(wanted) || !ShipRecipes.enough(inventory, wanted)) return false;
        data.set(0, 0);
        data.set(1, part + 1);
        repeat = id >= ALL;
        return true;
    }

    /** El servidor llama a esto una vez por tick: aqui avanza la fabricacion. */
    @Override
    public void broadcastChanges() {
        ShipPart part = crafting();
        Player player = inventory.player;
        if (part != null && !player.level().isClientSide) {
            if (!fits(part) || !ShipRecipes.enough(inventory, part)) {
                stop();
            } else if (data.get(0) + 1 < TIME) {
                data.set(0, data.get(0) + 1);
            } else {
                ShipRecipes.consume(inventory, part);
                ItemStack out = output.getItem(0);
                if (out.isEmpty()) output.setItem(0, new ItemStack(KatanaMod.partItem(part), part.output));
                else out.grow(part.output);
                output.setChanged();
                player.level().playSound(null, player.getX(), player.getY(), player.getZ(),
                        SoundEvents.VILLAGER_WORK_TOOLSMITH, SoundSource.BLOCKS, 0.7F, 1.0F);
                if (repeat && fits(part) && ShipRecipes.enough(inventory, part)) data.set(0, 0);
                else stop();
            }
        }
        super.broadcastChanges();
    }

    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        Slot slot = slots.get(index);
        if (!slot.hasItem()) return ItemStack.EMPTY;
        ItemStack stack = slot.getItem();
        ItemStack copy = stack.copy();
        boolean moved = index == 0 ? moveItemStackTo(stack, 1, 37, true)
                : index < 28 ? moveItemStackTo(stack, 28, 37, false) : moveItemStackTo(stack, 1, 28, false);
        if (!moved) return ItemStack.EMPTY;
        if (stack.isEmpty()) slot.setByPlayer(ItemStack.EMPTY);
        else slot.setChanged();
        return copy;
    }

    @Override
    public boolean stillValid(Player player) {
        return valid.test(player);
    }

    @Override
    public void removed(Player player) {
        super.removed(player);
        if (!player.level().isClientSide) clearContainer(player, output);
    }
}
