package com.mimod;

import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;

public class KatanaStandBlockEntity extends BlockEntity {
    private ItemStack katana = ItemStack.EMPTY;
    private long takenAt = Long.MIN_VALUE / 2;

    /** Recien retirada: evita que el mismo golpe (o el siguiente) rompa la mesa. */
    public boolean justTaken() {
        return level != null && level.getGameTime() - takenAt < 20;
    }

    private void remember(ItemStack next) {
        if (level != null && !katana.isEmpty() && next.isEmpty()) takenAt = level.getGameTime();
    }

    public KatanaStandBlockEntity(BlockPos pos, BlockState state) {
        super(KatanaMod.STAND_ENTITY.get(), pos, state);
    }

    public ItemStack getKatana() {
        return katana;
    }

    public void setKatana(ItemStack stack) {
        remember(stack);
        katana = stack;
        setChanged();
        if (level != null) level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), 3);
    }

    @Override
    protected void saveAdditional(CompoundTag tag) {
        super.saveAdditional(tag);
        tag.put("katana", katana.save(new CompoundTag()));
    }

    @Override
    public void load(CompoundTag tag) {
        super.load(tag);
        ItemStack next = ItemStack.of(tag.getCompound("katana"));
        remember(next);
        katana = next;
    }

    @Override
    public CompoundTag getUpdateTag() {
        return saveWithoutMetadata();
    }

    @Override
    public Packet<ClientGamePacketListener> getUpdatePacket() {
        return ClientboundBlockEntityDataPacket.create(this);
    }

    @Override
    public AABB getRenderBoundingBox() {
        return new AABB(worldPosition).inflate(1.0);
    }
}
