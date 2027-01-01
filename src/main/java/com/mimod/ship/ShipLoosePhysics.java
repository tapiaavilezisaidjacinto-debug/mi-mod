package com.mimod.ship;

import com.mimod.KatanaMod;
import net.minecraft.server.level.ServerLevel;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/** En el servidor, acomoda los objetos sueltos sobre cada barco al final del tick. */
@Mod.EventBusSubscriber(modid = "mi_mod")
public final class ShipLoosePhysics {
    private ShipLoosePhysics() {}

    @SubscribeEvent
    public static void onLevelTick(TickEvent.LevelTickEvent event) {
        if (event.phase != TickEvent.Phase.END || !(event.level instanceof ServerLevel level)) return;
        for (SamuraiShip ship : level.getEntities(KatanaMod.SHIP.get(), s -> true)) {
            ship.settleLoose();
        }
    }
}
