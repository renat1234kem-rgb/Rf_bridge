package com.example.rfbridge;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.DirectionProperty;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * Маленький кубик 8x8x9 пикселей, который крепится к грани, по которой кликнули
 * (как кнопка). Корпус охватывает центр блока, откуда Refurbished рисует провода.
 */
public class FeAdapterBlock extends BaseEntityBlock {
    public static final BooleanProperty POWERED = BlockStateProperties.POWERED;
    public static final DirectionProperty FACING = BlockStateProperties.FACING;

    /** Индекс: Direction.get3DDataValue() = в какую сторону смотрит «лицо» с гнездом. */
    private static final VoxelShape[] SHAPES = new VoxelShape[6];

    static {
        SHAPES[Direction.UP.get3DDataValue()] = Block.box(4, 0, 4, 12, 9, 12);
        SHAPES[Direction.DOWN.get3DDataValue()] = Block.box(4, 7, 4, 12, 16, 12);
        SHAPES[Direction.NORTH.get3DDataValue()] = Block.box(4, 4, 7, 12, 12, 16);
        SHAPES[Direction.SOUTH.get3DDataValue()] = Block.box(4, 4, 0, 12, 12, 9);
        SHAPES[Direction.EAST.get3DDataValue()] = Block.box(0, 4, 4, 9, 12, 12);
        SHAPES[Direction.WEST.get3DDataValue()] = Block.box(7, 4, 4, 16, 12, 12);
    }

    public FeAdapterBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any()
                .setValue(FACING, Direction.UP)
                .setValue(POWERED, false));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING, POWERED);
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        return defaultBlockState().setValue(FACING, context.getClickedFace());
    }

    @Override
    public VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return SHAPES[state.getValue(FACING).get3DDataValue()];
    }

    @Override
    public RenderShape getRenderShape(BlockState state) {
        return RenderShape.MODEL;
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new FeAdapterBlockEntity(pos, state);
    }

    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        if (level.isClientSide) {
            return null;
        }
        return createTickerHelper(type, ModRegistry.FE_ADAPTER_BE.get(), FeAdapterBlockEntity::serverTick);
    }
}
