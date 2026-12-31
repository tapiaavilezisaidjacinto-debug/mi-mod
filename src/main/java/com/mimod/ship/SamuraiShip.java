package com.mimod.ship;

import com.mimod.KatanaMod;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.vehicle.Boat;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * Barco mercante japones. Flota y se maneja como un bote (W A S D);
 * lleva 4 jugadores. Agachado + clic derecho recoge o despliega las velas.
 */
public class SamuraiShip extends Boat {
    private static final EntityDataAccessor<Boolean> SAILS =
            SynchedEntityData.defineId(SamuraiShip.class, EntityDataSerializers.BOOLEAN);

    // costado, altura de la cubierta, hacia proa
    private static final double[][] SEATS = {
            {0.55, 1.88, -2.9}, {-0.8, 1.5, -0.1}, {0.8, 1.5, 0.3}, {0.0, 1.5, 2.0}};

    private boolean forward;

    public SamuraiShip(EntityType<? extends Boat> type, Level level) {
        super(type, level);
    }

    @Override
    protected void defineSynchedData() {
        super.defineSynchedData();
        entityData.define(SAILS, true);
    }

    public boolean sailsOpen() {
        return entityData.get(SAILS);
    }

    @Override
    public InteractionResult interact(Player player, InteractionHand hand) {
        if (player.isSecondaryUseActive()) {
            if (!level().isClientSide) {
                entityData.set(SAILS, !sailsOpen());
                playSound(SoundEvents.ARMOR_EQUIP_LEATHER, 1.5F, 0.7F);
                player.displayClientMessage(Component.translatable(
                        sailsOpen() ? "entity.mi_mod.samurai_ship.open" : "entity.mi_mod.samurai_ship.closed"), true);
            }
            return InteractionResult.sidedSuccess(level().isClientSide);
        }
        return super.interact(player, hand);
    }

    @Override
    public void setInput(boolean left, boolean right, boolean up, boolean down) {
        super.setInput(left, right, up, down);
        this.forward = up;
    }

    @Override
    public void tick() {
        super.tick();
        if (isControlledByLocalInstance() && getControllingPassenger() != null) {
            // un barco grande gira mas despacio que un bote
            float turn = getYRot() - yRotO;
            setYRot(yRotO + turn * 0.6F);
            // las velas desplegadas dan mas velocidad
            if (forward && sailsOpen() && isInWater()) {
                Vec3 ahead = Vec3.directionFromRotation(0, getYRot());
                setDeltaMovement(getDeltaMovement().add(ahead.x * 0.015, 0, ahead.z * 0.015));
            }
        }
    }

    @Override
    protected boolean canAddPassenger(Entity entity) {
        return entity instanceof Player && getPassengers().size() < SEATS.length;
    }

    @Override
    protected void positionRider(Entity passenger, Entity.MoveFunction move) {
        if (!hasPassenger(passenger)) return;
        double[] seat = SEATS[Math.max(0, getPassengers().indexOf(passenger)) % SEATS.length];
        Vec3 offset = new Vec3(seat[0], 0, seat[2]).yRot((float) -Math.toRadians(getYRot()));
        move.accept(passenger, getX() + offset.x, getY() + seat[1] - 0.6, getZ() + offset.z);
        float turn = getYRot() - yRotO;
        passenger.setYRot(passenger.getYRot() + turn);
        passenger.setYHeadRot(passenger.getYHeadRot() + turn);
    }

    @Override
    public Item getDropItem() {
        return KatanaMod.SHIP_ITEM.get();
    }

    /** El dibujo es mucho mas grande que la caja de colision. */
    @Override
    public AABB getBoundingBoxForCulling() {
        return getBoundingBox().inflate(7.0, 10.0, 7.0);
    }

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putBoolean("sails", sailsOpen());
    }

    @Override
    protected void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        if (tag.contains("sails")) entityData.set(SAILS, tag.getBoolean("sails"));
    }
}
