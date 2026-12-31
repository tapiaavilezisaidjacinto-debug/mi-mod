package com.mimod.ship;

import com.mimod.KatanaMod;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/** Devuelve el permiso de "volar" cuando el jugador deja la cubierta. */
@Mod.EventBusSubscriber(modid = KatanaMod.MODID)
public final class ShipEvents {
    private ShipEvents() {}

    static final String ON_DECK = "mi_mod_on_deck";
    static final String ON_DECK_TIME = "mi_mod_on_deck_time";

    private static void restore(ServerPlayer player) {
        if (!player.getPersistentData().getBoolean(ON_DECK)) return;
        player.getPersistentData().remove(ON_DECK);
        if (!player.isCreative() && !player.isSpectator()) {
            player.getAbilities().mayfly = false;
            player.getAbilities().flying = false;
            player.onUpdateAbilities();
        }
    }

    @SubscribeEvent
    public static void onTick(TickEvent.PlayerTickEvent event) {
        if (event.phase == TickEvent.Phase.END && event.player instanceof ServerPlayer player
                && player.level().getGameTime() - player.getPersistentData().getLong(ON_DECK_TIME) > 20) {
            restore(player);
        }
    }

    @SubscribeEvent
    public static void onLogout(PlayerEvent.PlayerLoggedOutEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) restore(player);
    }
}
