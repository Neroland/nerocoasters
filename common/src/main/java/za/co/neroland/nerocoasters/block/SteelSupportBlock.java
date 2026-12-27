package za.co.neroland.nerocoasters.block;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.ScheduledTickAccess;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.SimpleWaterloggedBlock;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

import org.jetbrains.annotations.Nullable;

import za.co.neroland.nerolandcore.repair.FieldRepairable;

import za.co.neroland.nerocoasters.registry.ModBlocks;
import za.co.neroland.nerocoasters.server.TrackWork;

/**
 * One block of a steel post. Under a ride it draws nothing itself, because the ride's posts are drawn with its track;
 * placed by hand it is a plain post.
 */
public class SteelSupportBlock extends Block implements SimpleWaterloggedBlock, FieldRepairable {

    public static final BooleanProperty WATERLOGGED = BlockStateProperties.WATERLOGGED;
    /** Whether it holds up a ride. */
    public static final BooleanProperty RIDE = BooleanProperty.create("ride");
    private static final VoxelShape SHAPE = Block.box(5, 0, 5, 11, 16, 11);

    public SteelSupportBlock(BlockBehaviour.Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(WATERLOGGED, false).setValue(RIDE, false));
    }

    /** A ride's support for {@code pos}, with the water that is there kept in it. */
    public static BlockState at(Level level, BlockPos pos) {
        return ModBlocks.STEEL_SUPPORT.get().defaultBlockState().setValue(RIDE, true)
                .setValue(WATERLOGGED, level.getFluidState(pos).isSourceOfType(Fluids.WATER));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(WATERLOGGED, RIDE);
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        //? if >=26.4 {
        FluidState fluid = context.getClickedFluidState();
        //?} else {
        /*FluidState fluid = context.getLevel().getFluidState(context.getClickedPos());
        *///?}
        return defaultBlockState().setValue(WATERLOGGED, fluid.isSourceOfType(Fluids.WATER));
    }

    /** Put where a ride misses a support, it mends the ride. */
    @Override
    public void setPlacedBy(Level level, BlockPos pos, BlockState state, @Nullable LivingEntity placer, ItemStack stack) {
        super.setPlacedBy(level, pos, state, placer, stack);
        if (level instanceof ServerLevel server) {
            TrackWork.placed(server, pos, placer instanceof ServerPlayer player ? player : null);
        }
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return SHAPE;
    }

    @Override
    protected VoxelShape getCollisionShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return state.getValue(RIDE) ? Shapes.empty() : SHAPE;
    }

    @Override
    protected RenderShape getRenderShape(BlockState state) {
        return state.getValue(RIDE) ? RenderShape.INVISIBLE : RenderShape.MODEL;
    }

    @Override
    protected FluidState getFluidState(BlockState state) {
        return state.getValue(WATERLOGGED) ? TrackPieceBlock.water() : super.getFluidState(state);
    }

    @Override
    protected BlockState updateShape(BlockState state, LevelReader level, ScheduledTickAccess ticks, BlockPos pos,
            Direction direction, BlockPos neighbourPos, BlockState neighbourState, RandomSource random) {
        if (state.getValue(WATERLOGGED)) {
            ticks.scheduleTick(pos, Fluids.WATER, Fluids.WATER.getTickDelay(level));
        }
        return super.updateShape(state, level, ticks, pos, direction, neighbourPos, neighbourState, random);
    }

    @Override
    public Result fieldRepair(ServerLevel level, BlockPos pos, BlockState state, ServerPlayer player) {
        return TrackWork.fieldRepair(level, pos, player);
    }

    //? if >=1.21.5 {
    @Override
    protected void affectNeighborsAfterRemoval(BlockState state, ServerLevel level, BlockPos pos, boolean movedByPiston) {
        TrackWork.pieceGone(level, pos);
    }
    //?} else {
    /*@Override
    protected void onRemove(BlockState state, Level level, BlockPos pos, BlockState newState, boolean movedByPiston) {
        super.onRemove(state, level, pos, newState, movedByPiston);
        if (!newState.is(this) && level instanceof ServerLevel server) {
            TrackWork.pieceGone(server, pos);
        }
    }
    *///?}
}
