package com.mimod.water;

import com.mimod.KatanaMod;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.vehicle.Boat;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/** Las olas empujan lo que flota. */
@Mod.EventBusSubscriber(modid = KatanaMod.MODID)
public final class WaterForces {
    private WaterForces() {}

    /** Mueve una entidad que esta en la superficie: sube, baja y es arrastrada por la pendiente. */
    public static void push(Entity entity, double strength) {
        Level level = entity.level();
        BlockPos pos = BlockPos.containing(entity.getX(), entity.getY() + 0.1, entity.getZ());
        boolean atSurface = level.getFluidState(pos).is(FluidTags.WATER)
                && level.getFluidState(pos.above()).isEmpty();
        boolean boat = entity instanceof Boat;
        if (boat && !atSurface) {
            pos = pos.below();
            atSurface = level.getFluidState(pos).is(FluidTags.WATER)
                    && level.getFluidState(pos.above()).isEmpty();
        }
        if (!atSurface) return;

        double t = level.getGameTime() / 20.0;
        double x = entity.getX(), z = entity.getZ();
        double now = Waves.height(x, z, t);
        double rise = Waves.height(x, z, t + 0.05) - now;
        double slopeX = Waves.height(x + 0.5, z, t) - Waves.height(x - 0.5, z, t);
        double slopeZ = Waves.height(x, z + 0.5, t) - Waves.height(x, z - 0.5, t);

        Vec3 motion = entity.getDeltaMovement();
        entity.setDeltaMovement(
                motion.x - slopeX * 0.05 * strength,
                motion.y + rise * 0.6 * strength,
                motion.z - slopeZ * 0.05 * strength);
    }

    /** Objetos y animales: los mueve el servidor. Jugadores y botes: el cliente. */
    @SubscribeEvent
    public static void onLevelTick(TickEvent.LevelTickEvent event) {
        if (event.phase != TickEvent.Phase.END || !(event.level instanceof ServerLevel level)) return;
        for (Entity entity : level.getAllEntities()) {
            if (entity == null || !entity.isInWater() && !(entity instanceof ItemEntity)) continue;
            if (entity instanceof Player || entity instanceof Boat) continue;
            push(entity, entity instanceof ItemEntity ? 1.0 : 0.5);
        }
    }
}
