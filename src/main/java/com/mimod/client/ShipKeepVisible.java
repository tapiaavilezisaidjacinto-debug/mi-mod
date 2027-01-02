package com.mimod.client;

import com.mimod.ship.SamuraiShip;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RenderLevelStageEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.HashSet;
import java.util.Set;

/**
 * Minecraft no dibuja una entidad si no ha preparado el trozo de mundo donde esta su centro,
 * y un barco tan grande puede verse aunque ese trozo no. Aqui se dibujan los que se salto.
 */
@Mod.EventBusSubscriber(modid = "mi_mod", value = Dist.CLIENT)
public final class ShipKeepVisible {
    private ShipKeepVisible() {}

    private static final Set<Integer> DRAWN = new HashSet<>();

    static void drawn(SamuraiShip ship) {
        DRAWN.add(ship.getId());
    }

    @SubscribeEvent
    public static void onRender(RenderLevelStageEvent event) {
        if (event.getStage() != RenderLevelStageEvent.Stage.AFTER_ENTITIES) return;
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null) return;
        Vec3 camera = event.getCamera().getPosition();
        float partial = event.getPartialTick();
        MultiBufferSource.BufferSource buffers = null;
        var dispatcher = mc.getEntityRenderDispatcher();
        for (Entity entity : mc.level.entitiesForRendering()) {
            if (!(entity instanceof SamuraiShip ship) || DRAWN.contains(ship.getId())) continue;
            if (!ship.shouldRenderAtSqrDistance(ship.distanceToSqr(camera))
                    || !event.getFrustum().isVisible(ship.getBoundingBoxForCulling())) continue;
            if (buffers == null) buffers = mc.renderBuffers().bufferSource();
            dispatcher.render(ship,
                    Mth.lerp(partial, ship.xOld, ship.getX()) - camera.x,
                    Mth.lerp(partial, ship.yOld, ship.getY()) - camera.y,
                    Mth.lerp(partial, ship.zOld, ship.getZ()) - camera.z,
                    Mth.lerp(partial, ship.yRotO, ship.getYRot()), partial,
                    event.getPoseStack(), buffers, dispatcher.getPackedLightCoords(ship, partial));
        }
        if (buffers != null) buffers.endBatch();
        DRAWN.clear();
    }
}
