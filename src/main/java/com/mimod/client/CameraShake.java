package com.mimod.client;

import net.minecraft.client.Minecraft;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.ViewportEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/** Temblor breve de camara en los impactos grandes. */
@Mod.EventBusSubscriber(modid = "mi_mod", value = Dist.CLIENT)
public final class CameraShake {
    private static final long DURATION_MS = 350;
    private static long until;
    private static float strength;

    private CameraShake() {}

    static void start(double x, double y, double z, float size) {
        var player = Minecraft.getInstance().player;
        if (player == null || player.distanceToSqr(x, y, z) > 20 * 20) return;
        until = System.currentTimeMillis() + DURATION_MS;
        strength = Math.min(size * 0.6F, 2.2F);
    }

    @SubscribeEvent
    public static void onCamera(ViewportEvent.ComputeCameraAngles event) {
        long left = until - System.currentTimeMillis();
        if (left <= 0) return;
        float power = strength * left / DURATION_MS;
        double t = System.currentTimeMillis() * 0.09;
        event.setPitch(event.getPitch() + (float) Math.sin(t) * power);
        event.setYaw(event.getYaw() + (float) Math.cos(t * 1.3) * power * 0.6F);
        event.setRoll(event.getRoll() + (float) Math.sin(t * 0.7) * power * 0.8F);
    }
}
