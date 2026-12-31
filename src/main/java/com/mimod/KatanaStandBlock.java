package com.mimod;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.Containers;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.DirectionProperty;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

public class KatanaStandBlock extends BaseEntityBlock {
    public static final DirectionProperty FACING = BlockStateProperties.HORIZONTAL_FACING;
    private static final VoxelShape WIDE_X = box(-6, 0, 1, 22, 18, 14);
    private static final VoxelShape WIDE_Z = box(2, 0, -6, 15, 18, 22);

    public KatanaStandBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<net.minecraft.world.level.block.Block, BlockState> builder) {
        builder.add(FACING);
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        return defaultBlockState().setValue(FACING, context.getHorizontalDirection().getOpposite());
    }

    @Override
    public VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return state.getValue(FACING).getAxis() == Direction.Axis.Z ? WIDE_X : WIDE_Z;
    }

    @Override
    public RenderShape getRenderShape(BlockState state) {
        return RenderShape.MODEL;
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new KatanaStandBlockEntity(pos, state);
    }

    /** Clic derecho: poner la katana o retirarla. */
    @Override
    public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player,
                                 InteractionHand hand, BlockHitResult hit) {
        if (!(level.getBlockEntity(pos) instanceof KatanaStandBlockEntity stand)) return InteractionResult.PASS;
        ItemStack held = player.getItemInHand(hand);
        if (stand.getKatana().isEmpty()) {
            if (!(held.getItem() instanceof KatanaItem) || stand.justTaken()) return InteractionResult.PASS;
            if (!level.isClientSide) {
                stand.setKatana(held.copyWithCount(1));
                held.shrink(1);
                level.playSound(null, pos, SoundEvents.ARMOR_EQUIP_IRON, SoundSource.BLOCKS, 1.0F, 1.2F);
            }
            return InteractionResult.sidedSuccess(level.isClientSide);
        }
        if (hand != InteractionHand.MAIN_HAND) return InteractionResult.PASS;
        if (!level.isClientSide) takeKatana(level, pos, player, stand);
        return InteractionResult.sidedSuccess(level.isClientSide);
    }

    private static void takeKatana(Level level, BlockPos pos, Player player, KatanaStandBlockEntity stand) {
        ItemStack katana = stand.getKatana().copy();
        stand.setKatana(ItemStack.EMPTY);
        if (player.getMainHandItem().isEmpty()) {
            player.setItemInHand(InteractionHand.MAIN_HAND, katana);
        } else if (!player.getInventory().add(katana)) {
            player.drop(katana, false);
        }
        level.playSound(null, pos, SoundEvents.ARMOR_EQUIP_GENERIC, SoundSource.BLOCKS, 1.0F, 1.0F);
    }

    /**
     * Golpear una mesa con katana solo saca la katana; la mesa se queda.
     * Para romper la mesa hay que golpearla cuando ya esta vacia.
     */
    @Override
    public boolean onDestroyedByPlayer(BlockState state, Level level, BlockPos pos, Player player,
                                       boolean willHarvest, FluidState fluid) {
        if (level.getBlockEntity(pos) instanceof KatanaStandBlockEntity stand) {
            if (!stand.getKatana().isEmpty()) {
                if (!level.isClientSide) takeKatana(level, pos, player, stand);
                return false;
            }
            if (stand.justTaken()) return false;
        }
        return super.onDestroyedByPlayer(state, level, pos, player, willHarvest, fluid);
    }

    @Override
    public void onRemove(BlockState state, Level level, BlockPos pos, BlockState newState, boolean moving) {
        if (!state.is(newState.getBlock()) && level.getBlockEntity(pos) instanceof KatanaStandBlockEntity stand) {
            Containers.dropItemStack(level, pos.getX(), pos.getY() + 1, pos.getZ(), stand.getKatana());
        }
        super.onRemove(state, level, pos, newState, moving);
    }
}
