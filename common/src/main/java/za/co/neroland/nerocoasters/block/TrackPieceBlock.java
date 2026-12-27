package za.co.neroland.nerocoasters.block;

import java.util.List;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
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
import net.minecraft.world.level.pathfinder.PathComputationType;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

import za.co.neroland.nerolandcore.repair.FieldRepairable;

import za.co.neroland.nerocoasters.item.RideTool;
import za.co.neroland.nerocoasters.registry.ModBlocks;
import za.co.neroland.nerocoasters.server.Boarding;
import za.co.neroland.nerocoasters.server.TrackWork;

/**
 * One block's worth of track between two nodes. It draws nothing itself, because the whole track is drawn as one smooth
 * piece; it is there to be hit, to stand in the way and to break. In a station a
 * click on it is a click on the train.
 */
public class TrackPieceBlock extends Block implements SimpleWaterloggedBlock, FieldRepairable {

    public static final BooleanProperty WATERLOGGED = BlockStateProperties.WATERLOGGED;
    private static final VoxelShape SHAPE = Block.box(3, 3, 3, 13, 13, 13);

    public TrackPieceBlock(BlockBehaviour.Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(WATERLOGGED, false));
    }

    /** The piece for {@code pos}, with the water that is there kept in it. */
    public static BlockState at(Level level, BlockPos pos) {
        return ModBlocks.TRACK_PIECE.get().defaultBlockState()
                .setValue(WATERLOGGED, level.getFluidState(pos).isSourceOfType(Fluids.WATER));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(WATERLOGGED);
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return SHAPE;
    }

    /** Mobs walk around a ride, not over its rails. */
    @Override
    protected boolean isPathfindable(BlockState state, PathComputationType type) {
        return false;
    }

    /** Whether {@code stack} has its own work to do here, so the click is not about getting on. */
    private static boolean works(ItemStack stack) {
        return RideTool.is(stack) || stack.getItem() instanceof BlockItem;
    }

    /** Somebody clicks the track: in a station they want to get on. The client cannot tell where a station is. */
    private static InteractionResult click(Level level, BlockPos pos, Player player) {
        return level instanceof ServerLevel server && player instanceof ServerPlayer guest
                && Boarding.click(server, pos, guest) ? InteractionResult.SUCCESS_SERVER : InteractionResult.PASS;
    }

    //? if >=1.21.2 {
    @Override
    protected InteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player,
            InteractionHand hand, BlockHitResult hit) {
        return works(stack) ? InteractionResult.PASS : InteractionResult.TRY_WITH_EMPTY_HAND;
    }
    //?} else if >=1.20.5 {
    /*@Override
    protected net.minecraft.world.ItemInteractionResult useItemOn(ItemStack stack, BlockState state, Level level,
            BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
        return works(stack) ? net.minecraft.world.ItemInteractionResult.SKIP_DEFAULT_BLOCK_INTERACTION
                : net.minecraft.world.ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
    }
    *///?} else {
    /*@Override
    public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand,
            BlockHitResult hit) {
        return hand != InteractionHand.MAIN_HAND || works(player.getItemInHand(hand)) ? InteractionResult.PASS
                : click(level, pos, player);
    }
    *///?}

    //? if >=1.20.5 {
    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player,
            BlockHitResult hit) {
        return click(level, pos, player);
    }
    //?}

    @Override
    protected RenderShape getRenderShape(BlockState state) {
        return RenderShape.INVISIBLE;
    }

    @Override
    protected FluidState getFluidState(BlockState state) {
        return state.getValue(WATERLOGGED) ? water() : super.getFluidState(state);
    }

    static FluidState water() {
        //? if >=26.4 {
        return Fluids.WATER.getSource();
        //?} else {
        /*return Fluids.WATER.getSource(false);
        *///?}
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

    /** The loot table says when it drops; which of the four kinds of track it is only its ride knows. */
    @Override
    public List<ItemStack> getDrops(BlockState state, LootParams.Builder params) {
        List<ItemStack> drops = super.getDrops(state, params);
        Vec3 origin = params.getOptionalParameter(LootContextParams.ORIGIN);
        if (drops.isEmpty() || origin == null) {
            return drops;
        }
        ItemStack track = TrackWork.trackAt(params.getLevel(), BlockPos.containing(origin));
        return track.isEmpty() ? List.of() : List.of(track);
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
