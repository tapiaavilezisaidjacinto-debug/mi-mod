package com.mimod.furniture;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

import java.util.function.Predicate;

/** Inventario de un mueble: se cierra solo si el mueble desaparece o te alejas. */
public class Storage extends SimpleContainer {
    private Predicate<Player> valid = p -> true;

    public Storage(int slots) {
        super(slots);
    }

    public void validWhen(Predicate<Player> check) {
        valid = check;
    }

    @Override
    public boolean stillValid(Player player) {
        return valid.test(player);
    }

    public ListTag save() {
        ListTag list = new ListTag();
        for (int i = 0; i < getContainerSize(); i++) {
            if (getItem(i).isEmpty()) continue;
            CompoundTag entry = getItem(i).save(new CompoundTag());
            entry.putByte("Slot", (byte) i);
            list.add(entry);
        }
        return list;
    }

    public void load(ListTag list) {
        clearContent();
        for (int i = 0; i < list.size(); i++) {
            CompoundTag entry = list.getCompound(i);
            int slot = entry.contains("Slot") ? entry.getByte("Slot") : i;
            if (slot >= 0 && slot < getContainerSize()) setItem(slot, ItemStack.of(entry));
        }
    }
}
