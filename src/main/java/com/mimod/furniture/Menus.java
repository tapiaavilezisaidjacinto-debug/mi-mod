package com.mimod.furniture;

import com.mimod.workshop.ShipWorkshopMenu;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ChestMenu;
import net.minecraft.world.inventory.MenuType;
import net.minecraftforge.network.NetworkHooks;

import java.util.function.Predicate;

/** Ventanas de los muebles. */
public final class Menus {
    private Menus() {}

    private static void sound(ServerPlayer player, SoundEvent sound) {
        player.level().playSound(null, player.getX(), player.getY(), player.getZ(), sound, SoundSource.BLOCKS, 1.0F, 1.0F);
    }

    public static void chest(ServerPlayer player, Storage storage) {
        sound(player, SoundEvents.CHEST_OPEN);
        player.openMenu(new SimpleMenuProvider((id, inventory, p) -> ChestMenu.sixRows(id, inventory, storage),
                Component.translatable("block.mi_mod.ship_chest")));
    }

    public static void drawers(ServerPlayer player, Storage storage) {
        sound(player, SoundEvents.BARREL_OPEN);
        player.openMenu(new SimpleMenuProvider(
                (id, inventory, p) -> new ChestMenu(MenuType.GENERIC_9x2, id, inventory, storage, 2),
                Component.translatable("entity.mi_mod.samurai_ship.drawers")));
    }

    public static void flags(ServerPlayer player, Predicate<Player> valid) {
        NetworkHooks.openScreen(player, new SimpleMenuProvider(
                (id, inventory, p) -> new com.mimod.flag.FlagTableMenu(id, inventory, valid),
                Component.translatable("block.mi_mod.flag_table")));
    }

    /** La mesa japonesa: taller de piezas del barco. */
    public static void crafting(ServerPlayer player, BlockPos at, Predicate<Player> valid) {
        NetworkHooks.openScreen(player, new SimpleMenuProvider(
                (id, inventory, p) -> new ShipWorkshopMenu(id, inventory, valid),
                Component.translatable("container.mi_mod.workshop")));
    }
}
