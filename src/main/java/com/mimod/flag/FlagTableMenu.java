package com.mimod.flag;

import com.mimod.KatanaMod;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraftforge.common.Tags;

import java.util.function.Predicate;

/** La mesa de banderas. Casillas: 0 bandera terminada, 1-27 inventario, 28-36 barra de acceso. */
public class FlagTableMenu extends AbstractContainerMenu {
    /** Lana, hilo, palo, tinte y, si lleva ribete, pepitas de oro. */
    public static final int[] NEEDED = {3, 2, 1, 1, 2};

    private final SimpleContainer output = new SimpleContainer(1);
    private final Inventory inventory;
    private final Predicate<Player> valid;

    public FlagTableMenu(int id, Inventory inventory) {
        this(id, inventory, player -> true);
    }

    public FlagTableMenu(int id, Inventory inventory, Predicate<Player> valid) {
        super(KatanaMod.FLAG_MENU.get(), id);
        this.inventory = inventory;
        this.valid = valid;
        addSlot(new Slot(output, 0, -2000, -2000) {
            @Override
            public boolean mayPlace(ItemStack stack) {
                return false;
            }
        });
        for (int row = 0; row < 3; row++) {
            for (int col = 0; col < 9; col++) {
                addSlot(new Slot(inventory, 9 + row * 9 + col, 170 + col * 18, 250 + row * 18));
            }
        }
        for (int col = 0; col < 9; col++) addSlot(new Slot(inventory, col, 170 + col * 18, 308));
    }

    public static Ingredient ingredient(int n) {
        return switch (n) {
            case 0 -> Ingredient.of(ItemTags.WOOL);
            case 1 -> Ingredient.of(Items.STRING);
            case 2 -> Ingredient.of(Items.STICK);
            case 3 -> Ingredient.of(Tags.Items.DYES);
            default -> Ingredient.of(Items.GOLD_NUGGET);
        };
    }

    public static int count(Inventory inventory, int n) {
        Ingredient wanted = ingredient(n);
        int total = 0;
        for (ItemStack stack : inventory.items) {
            if (wanted.test(stack)) total += stack.getCount();
        }
        return total;
    }

    public static boolean enough(Inventory inventory, boolean trim) {
        for (int n = 0; n < (trim ? 5 : 4); n++) {
            if (count(inventory, n) < NEEDED[n]) return false;
        }
        return true;
    }

    /** En el servidor: gasta los materiales y deja la bandera en su casilla. */
    public void make(ServerPlayer player, CompoundTag data, boolean trim) {
        if (!output.getItem(0).isEmpty()) {
            player.displayClientMessage(Component.translatable("gui.mi_mod.flag.take_first"), true);
            return;
        }
        if (!player.getAbilities().instabuild) {
            if (!enough(inventory, trim)) return;
            for (int n = 0; n < (trim ? 5 : 4); n++) {
                Ingredient wanted = ingredient(n);
                int left = NEEDED[n];
                for (ItemStack stack : inventory.items) {
                    if (left > 0 && wanted.test(stack)) {
                        int take = Math.min(left, stack.getCount());
                        stack.shrink(take);
                        left -= take;
                    }
                }
            }
            inventory.setChanged();
        }
        ItemStack flag = new ItemStack(KatanaMod.CUSTOM_FLAG.get());
        flag.setTag(data);
        output.setItem(0, flag);
        player.level().playSound(null, player.getX(), player.getY(), player.getZ(),
                SoundEvents.VILLAGER_WORK_SHEPHERD, SoundSource.BLOCKS, 1.0F, 1.0F);
        broadcastChanges();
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
