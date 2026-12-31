package com.mimod.client;

import com.mimod.ship.SamuraiShip;
import com.mimod.ship.ShipLayout;
import com.mimod.ship.ShipNetwork;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.InputEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/** Detecta que estacion del barco estas mirando, muestra su nombre y la usa con clic derecho. */
@Mod.EventBusSubscriber(modid = "mi_mod", value = Dist.CLIENT)
public final class ShipControls {
    private ShipControls() {}

    private record Target(SamuraiShip ship, ShipLayout.Station station) {}

    private static Target aimed() {
        LocalPlayer player = Minecraft.getInstance().player;
        if (player == null || player.isPassenger() || player.isSpectator()) return null;
        Target best = null;
        double nearest = 4.5 * 4.5;
        for (SamuraiShip ship : player.level().getEntitiesOfClass(SamuraiShip.class,
                player.getBoundingBox().inflate(24))) {
            Vec3 eye = ship.toLocal(player.getEyePosition());
            Vec3 end = ship.toLocal(player.getEyePosition().add(player.getLookAngle().scale(4.5)));
            for (ShipLayout.Station station : ShipLayout.Station.values()) {
                var hit = station.box().clip(eye, end);
                if (hit.isPresent() && hit.get().distanceToSqr(eye) < nearest) {
                    nearest = hit.get().distanceToSqr(eye);
                    best = new Target(ship, station);
                }
            }
        }
        return best;
    }

    @SubscribeEvent
    public static void onUse(InputEvent.InteractionKeyMappingTriggered event) {
        if (!event.isUseItem()) return;
        Target target = aimed();
        if (target == null) return;
        event.setCanceled(true);
        event.setSwingHand(event.getHand() == InteractionHand.MAIN_HAND);
        if (event.getHand() == InteractionHand.MAIN_HAND) {
            ShipNetwork.CHANNEL.sendToServer(
                    new ShipNetwork.UseStation(target.ship().getId(), target.station().ordinal()));
        }
    }

    @SubscribeEvent
    public static void onTick(TickEvent.ClientTickEvent event) {
        Minecraft mc = Minecraft.getInstance();
        if (event.phase != TickEvent.Phase.END || mc.player == null || mc.player.tickCount % 5 != 0) return;
        Target target = aimed();
        if (target != null) {
            mc.player.displayClientMessage(Component.translatable(
                    "station.mi_mod." + target.station().name().toLowerCase(java.util.Locale.ROOT)), true);
        }
    }
}
