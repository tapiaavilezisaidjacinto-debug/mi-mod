package com.mimod.furniture;

import com.mimod.KatanaMod;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

public class FurnitureBlockEntity extends BlockEntity {
    /** Punta de la cana respecto al centro de la base del bloque, mirando al sur. */
    public static final Vec3 ROD_TIP = new Vec3(0, 1.38, 1.44);

    public final Storage storage;
    private final Fishing fishing = new Fishing();
    private int shownState, shownProgress;

    public FurnitureBlockEntity(BlockPos pos, BlockState state) {
        super(KatanaMod.FURNITURE_ENTITY.get(), pos, state);
        Furniture type = ((FurnitureBlock) state.getBlock()).type;
        storage = new Storage(Math.max(1, type.slots));
        storage.addListener(c -> setChanged());
        storage.validWhen(player -> !isRemoved() && player.distanceToSqr(pos.getCenter()) < 64);
    }

    public int fishingState() {
        return shownState;
    }

    public int fishingProgress() {
        return shownProgress;
    }

    public Vec3 rodTip() {
        float angle = -getBlockState().getValue(FurnitureBlock.FACING).toYRot() * (float) (Math.PI / 180);
        return ROD_TIP.yRot(angle).add(worldPosition.getX() + 0.5, worldPosition.getY(), worldPosition.getZ() + 0.5);
    }

    private boolean water() {
        return Fishing.waterUnder(level, rodTip()) != null;
    }

    public void cast(ServerPlayer player) {
        if (fishing.click(player, water())) sync();
    }

    public static void tick(Level level, BlockPos pos, BlockState state, FurnitureBlockEntity entity) {
        if (level instanceof ServerLevel server && entity.fishing.state() != Fishing.IDLE
                && entity.fishing.tick(server, pos.getCenter(), entity.water())) {
            entity.sync();
        }
    }

    private void sync() {
        level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), 2);
    }

    @Override
    public CompoundTag getUpdateTag() {
        CompoundTag tag = new CompoundTag();
        tag.putInt("fs", fishing.state());
        tag.putInt("fp", fishing.progress());
        return tag;
    }

    @Override
    public ClientboundBlockEntityDataPacket getUpdatePacket() {
        return ClientboundBlockEntityDataPacket.create(this);
    }

    @Override
    protected void saveAdditional(CompoundTag tag) {
        super.saveAdditional(tag);
        tag.put("items", storage.save());
    }

    @Override
    public void load(CompoundTag tag) {
        super.load(tag);
        if (tag.contains("fs")) {           // datos para dibujar (cliente)
            shownState = tag.getInt("fs");
            shownProgress = tag.getInt("fp");
        } else {
            storage.load(tag.getList("items", 10));
        }
    }

    @Override
    public AABB getRenderBoundingBox() {
        return new AABB(worldPosition).inflate(3, 10, 3);
    }
}
