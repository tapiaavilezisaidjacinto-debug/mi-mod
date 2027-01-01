package com.mimod.client;

import com.mimod.ship.SamuraiShip;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/**
 * Choque del jugador con el barco despues de que todo se haya movido,
 * para que no llegue a dibujarse ni un instante dentro de la madera.
 */
@Mod.EventBusSubscriber(modid = "mi_mod", value = Dist.CLIENT)
public final class ShipLocalPhysics {
    private ShipLocalPhysics() {}

    @SubscribeEvent(priority = EventPriority.HIGH)
    public static void onTick(TickEvent.ClientTickEvent event) {
        Minecraft mc = Minecraft.getInstance();
        LocalPlayer player = mc.player;
        if (event.phase != TickEvent.Phase.END || player == null || mc.isPaused()) return;
        boolean walking = !player.isPassenger() && !player.isSpectator();
        for (SamuraiShip ship : player.level().getEntitiesOfClass(SamuraiShip.class,
                player.getBoundingBox().inflate(64))) {
            ship.settleLoose();
            if (walking && ship.distanceToSqr(player) < 24 * 24) ship.support(player);
        }
    }
}
