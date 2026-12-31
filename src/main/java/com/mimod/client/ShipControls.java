package com.mimod.client;

import com.mimod.ship.SamuraiShip;
import com.mimod.ship.ShipLayout;
import com.mimod.ship.ShipNetwork;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.phys.AABB;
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

    record Target(SamuraiShip ship, ShipLayout.Station station) {}

    /** Lo que se esta apuntando ahora; el renderizador le dibuja un contorno. */
    static Target highlighted;
    private static boolean jumpWasDown, sprintWasDown;

    /**
     * Primero lo que toca el centro de la pantalla; si no toca nada, la estacion cercana
     * que quede mas centrada, para no tener que apuntar con exactitud.
     */
    private static Target aimed() {
        LocalPlayer player = Minecraft.getInstance().player;
        if (player == null || player.isPassenger() || player.isSpectator()) return null;
        Target best = null;
        double bestScore = Double.MAX_VALUE;
        for (SamuraiShip ship : player.level().getEntitiesOfClass(SamuraiShip.class,
                player.getBoundingBox().inflate(24))) {
            Vec3 eye = ship.toLocal(player.getEyePosition());
            Vec3 look = ship.toLocal(player.getEyePosition().add(player.getLookAngle())).subtract(eye);
            Vec3 end = eye.add(look.scale(5.0));
            for (ShipLayout.Station station : ShipLayout.Station.values()) {
                AABB box = station.box().inflate(0.1);
                double score = Double.MAX_VALUE;
                var hit = box.clip(eye, end);
                if (hit.isPresent()) {
                    score = hit.get().distanceTo(eye);
                } else {
                    Vec3 to = box.getCenter().subtract(eye);
                    double distance = to.length();
                    double centered = distance > 0.01 ? to.dot(look) / distance : 1;
                    if (distance < 4.0 && centered > 0.86) score = 100 + (1 - centered) * 100;
                }
                if (score < bestScore) {
                    bestScore = score;
                    best = new Target(ship, station);
                }
            }
        }
        return best;
    }

    private static void send(SamuraiShip ship, ShipLayout.Station station) {
        ShipNetwork.CHANNEL.sendToServer(new ShipNetwork.UseStation(ship.getId(), station.ordinal()));
    }

    @SubscribeEvent
    public static void onUse(InputEvent.InteractionKeyMappingTriggered event) {
        if (!event.isUseItem()) return;
        Target target = aimed();
        if (target == null) return;
        event.setCanceled(true);
        event.setSwingHand(event.getHand() == InteractionHand.MAIN_HAND);
        if (event.getHand() == InteractionHand.MAIN_HAND) send(target.ship(), target.station());
    }

    @SubscribeEvent
    public static void onTick(TickEvent.ClientTickEvent event) {
        Minecraft mc = Minecraft.getInstance();
        if (event.phase != TickEvent.Phase.END) return;
        if (mc.player == null) {
            highlighted = null;
            return;
        }
        ShipCamera.tick(mc);

        // manejando: Espacio echa o sube el ancla, Ctrl abre o recoge las velas
        boolean jump = mc.screen == null && mc.options.keyJump.isDown();
        boolean sprint = mc.screen == null && mc.options.keySprint.isDown();
        if (mc.player.getVehicle() instanceof SamuraiShip ship) {
            if (jump && !jumpWasDown) send(ship, ShipLayout.Station.ANCHOR);
            if (sprint && !sprintWasDown) send(ship, ShipLayout.Station.SAILS);
        }
        jumpWasDown = jump;
        sprintWasDown = sprint;

        highlighted = mc.screen == null ? aimed() : null;
        if (highlighted != null && mc.player.tickCount % 5 == 0) {
            mc.player.displayClientMessage(Component.translatable(
                    "station.mi_mod." + highlighted.station().name().toLowerCase(java.util.Locale.ROOT)), true);
        }
    }
}
