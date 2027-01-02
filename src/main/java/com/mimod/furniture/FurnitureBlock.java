package com.mimod.furniture;

import com.mimod.KatanaMod;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Containers;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.DirectionProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/** Cofre, mesa de trabajo, horno o pesca colocados en el mundo. */
public class FurnitureBlock extends BaseEntityBlock {
    public static final DirectionProperty FACING = HorizontalDirectionalBlock.FACING;
    public final Furniture type;

    public FurnitureBlock(Furniture type, Properties properties) {
        super(properties);
        this.type = type;
        registerDefaultState(stateDefinition.any().setValue(FACING, Direction.SOUTH));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING);
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        Direction facing = context.getHorizontalDirection();
        // el frente mira al jugador; la cana, en cambio, apunta hacia donde miras
        return defaultBlockState().setValue(FACING, type == Furniture.FISHER ? facing : facing.getOpposite());
    }

    @Override
    public VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        boolean turned = state.getValue(FACING).getAxis() == Direction.Axis.X;
        return switch (type) {
            case CHEST -> turned ? Block.box(3, 0, -4, 13, 10, 20) : Block.box(-4, 0, 3, 20, 10, 13);
            case WORKBENCH -> turned ? Block.box(2, 0, -3, 14, 12, 19) : Block.box(-3, 0, 2, 19, 12, 14);
            case OVEN -> Block.box(-1, 0, -1, 17, 18, 17);
            case FISHER -> Block.box(3, 0, 3, 13, 13, 13);
            case FLAG_TABLE -> turned ? Block.box(-2, 0, -8, 18, 15, 24) : Block.box(-8, 0, -2, 24, 15, 18);
            default -> Block.box(2, 0, 2, 14, 16, 14);
        };
    }

    @Override
    public RenderShape getRenderShape(BlockState state) {
        return RenderShape.MODEL;
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new FurnitureBlockEntity(pos, state);
    }

    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> blockEntity) {
        if (level.isClientSide || type != Furniture.FISHER) return null;
        return createTickerHelper(blockEntity, KatanaMod.FURNITURE_ENTITY.get(), FurnitureBlockEntity::tick);
    }

    @Override
    public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player,
                                 InteractionHand hand, BlockHitResult hit) {
        if (level.isClientSide) return InteractionResult.SUCCESS;
        if (!(level.getBlockEntity(pos) instanceof FurnitureBlockEntity entity)
                || !(player instanceof ServerPlayer server)) return InteractionResult.CONSUME;
        switch (type) {
            case CHEST -> Menus.chest(server, entity.storage);
            case WORKBENCH -> {
                if (hit.getDirection() == Direction.UP || hit.getLocation().y - pos.getY() > 0.64) {
                    Menus.crafting(server, pos, who -> !entity.isRemoved() && who.distanceToSqr(pos.getCenter()) < 64);
                } else {
                    Menus.drawers(server, entity.storage);
                }
            }
            case OVEN -> Cooking.cook(server);
            case FISHER -> entity.cast(server);
            case FLAG_TABLE -> Menus.flags(server, who -> !entity.isRemoved() && who.distanceToSqr(pos.getCenter()) < 64);
        }
        return InteractionResult.CONSUME;
    }

    @Override
    public void onRemove(BlockState state, Level level, BlockPos pos, BlockState next, boolean moved) {
        if (!state.is(next.getBlock()) && level.getBlockEntity(pos) instanceof FurnitureBlockEntity entity) {
            Containers.dropContents(level, pos, entity.storage);
        }
        super.onRemove(state, level, pos, next, moved);
    }
}
