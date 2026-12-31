package com.mimod.client;

import com.mimod.ship.SamuraiShip;
import net.minecraft.client.Camera;
import net.minecraft.client.CameraType;
import net.minecraft.client.Minecraft;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.level.ClipContext;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.ViewportEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/** Al tomar el timon la camara pasa detras y se aleja; al soltarlo vuelve como estaba. */
@Mod.EventBusSubscriber(modid = "mi_mod", value = Dist.CLIENT)
public final class ShipCamera {
    private ShipCamera() {}

    private static final double EXTRA = 18.0;
    private static CameraType before;

    static void tick(Minecraft mc) {
        boolean driving = mc.player != null && mc.player.getVehicle() instanceof SamuraiShip;
        if (driving && before == null) {
            before = mc.options.getCameraType();
            mc.options.setCameraType(CameraType.THIRD_PERSON_BACK);
        } else if (!driving && before != null) {
            mc.options.setCameraType(before);
            before = null;
        }
    }

    @SubscribeEvent
    public static void onCamera(ViewportEvent.ComputeCameraAngles event) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || !(mc.player.getVehicle() instanceof SamuraiShip)
                || mc.options.getCameraType() != CameraType.THIRD_PERSON_BACK) return;
        Camera camera = event.getCamera();
        Vec3 from = camera.getPosition();
        Vec3 back = new Vec3(camera.getLookVector()).scale(-1);
        // no meterse dentro del terreno
        HitResult hit = mc.level.clip(new ClipContext(from, from.add(back.scale(EXTRA + 1)),
                ClipContext.Block.VISUAL, ClipContext.Fluid.NONE, mc.player));
        double distance = hit.getType() == HitResult.Type.MISS ? EXTRA
                : Math.max(0, hit.getLocation().distanceTo(from) - 1);
        camera.move(-distance, 0, 0);
    }
}
