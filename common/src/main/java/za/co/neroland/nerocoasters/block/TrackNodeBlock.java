package za.co.neroland.nerocoasters.block;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.ScheduledTickAccess;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SimpleWaterloggedBlock;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.level.pathfinder.PathComputationType;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

import org.jetbrains.annotations.Nullable;

import za.co.neroland.nerolandcore.repair.FieldRepairable;

import za.co.neroland.nerocoasters.item.RideTool;
import za.co.neroland.nerocoasters.menu.NodeMenu;
import za.co.neroland.nerocoasters.server.Boarding;
import za.co.neroland.nerocoasters.server.TrackWork;

/**
 * A point the track runs through. Where it is and how it steers is kept in the ride store, not here. Once it is joined
 * to another node it shrinks to a joint, and the smooth track is drawn over it.
 */
public class TrackNodeBlock extends Block implements SimpleWaterloggedBlock, FieldRepairable {

    public static final BooleanProperty WATERLOGGED = BlockStateProperties.WATERLOGGED;
    /** Whether track leaves or arrives here. */
    public static final BooleanProperty LINKED = BooleanProperty.create("linked");
    private static final VoxelShape LOOSE = Block.box(3, 3, 3, 13, 13, 13);
    private static final VoxelShape JOINT = Block.box(4, 4, 4, 12, 12, 12);

    public TrackNodeBlock(BlockBehaviour.Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(WATERLOGGED, false).setValue(LINKED, false));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(WATERLOGGED, LINKED);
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

    @Override
    public void setPlacedBy(Level level, BlockPos pos, BlockState state, @Nullable LivingEntity placer, ItemStack stack) {
        super.setPlacedBy(level, pos, state, placer, stack);
        if (level instanceof ServerLevel server) {
            TrackWork.placed(server, pos, placer instanceof ServerPlayer player ? player : null);
        }
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return state.getValue(LINKED) ? JOINT : LOOSE;
    }

    /** Mobs walk around a ride, not over its rails. */
    @Override
    protected boolean isPathfindable(BlockState state, PathComputationType type) {
        return false;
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

    /** For a guest a node in a station is a place to get on; for whoever builds the ride it is a node. */
    private static void open(Level level, BlockPos pos, Player player) {
        if (level instanceof ServerLevel server && player instanceof ServerPlayer serverPlayer
                && !Boarding.guestClick(server, pos, serverPlayer)) {
            NodeMenu.open(server, pos, serverPlayer);
        }
    }

    // A tool for the track does its own work on a node; anything else opens the node's settings.
    //? if >=1.21.2 {
    @Override
    protected InteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player,
            InteractionHand hand, BlockHitResult hit) {
        return RideTool.is(stack) ? InteractionResult.PASS : InteractionResult.TRY_WITH_EMPTY_HAND;
    }
    //?} else if >=1.20.5 {
    /*@Override
    protected net.minecraft.world.ItemInteractionResult useItemOn(ItemStack stack, BlockState state, Level level,
            BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
        return RideTool.is(stack) ? net.minecraft.world.ItemInteractionResult.SKIP_DEFAULT_BLOCK_INTERACTION
                : net.minecraft.world.ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
    }
    *///?} else {
    /*@Override
    public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand,
            BlockHitResult hit) {
        if (hand != InteractionHand.MAIN_HAND || RideTool.is(player.getItemInHand(hand))) {
            return InteractionResult.PASS;
        }
        open(level, pos, player);
        return InteractionResult.sidedSuccess(level.isClientSide());
    }
    *///?}

    //? if >=1.20.5 {
    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player,
            BlockHitResult hit) {
        open(level, pos, player);
        return InteractionResult.SUCCESS;
    }
    //?}

    @Override
    public Result fieldRepair(ServerLevel level, BlockPos pos, BlockState state, ServerPlayer player) {
        return TrackWork.fieldRepair(level, pos, player);
    }

    //? if >=1.21.5 {
    @Override
    protected void affectNeighborsAfterRemoval(BlockState state, ServerLevel level, BlockPos pos, boolean movedByPiston) {
        TrackWork.nodeGone(level, pos);
    }
    //?} else {
    /*@Override
    protected void onRemove(BlockState state, Level level, BlockPos pos, BlockState newState, boolean movedByPiston) {
        super.onRemove(state, level, pos, newState, movedByPiston);
        if (!newState.is(this) && level instanceof ServerLevel server) {
            TrackWork.nodeGone(server, pos);
        }
    }
    *///?}
}
