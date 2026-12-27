package za.co.neroland.nerocoasters.block;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.redstone.Orientation;

/**
 * A show effect that goes off while it has a redstone signal. Its state says so to every client, which draws it; it
 * never hurts anybody and never changes the world. It points any of six ways, away from the block it was placed on.
 */
public class EffectBlock extends Block {

    /** What it does. */
    public enum Kind {
        FOG, FLAME, CONFETTI, LIGHT, SPEAKER
    }

    public static final BooleanProperty POWERED = BlockStateProperties.POWERED;

    private final Kind kind;

    public EffectBlock(BlockBehaviour.Properties properties, Kind kind) {
        super(properties);
        this.kind = kind;
        registerDefaultState(defaultBlockState().setValue(BlockStateProperties.FACING,
                Direction.UP).setValue(POWERED, false));
    }

    public Kind kind() {
        return kind;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(BlockStateProperties.FACING, POWERED);
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        return defaultBlockState().setValue(BlockStateProperties.FACING, context.getClickedFace())
                .setValue(POWERED, context.getLevel().hasNeighborSignal(context.getClickedPos()));
    }

    @Override
    protected void neighborChanged(BlockState state, Level level, BlockPos pos, Block neighbour, Orientation orientation,
            boolean movedByPiston) {
        boolean signal = level.hasNeighborSignal(pos);
        if (!level.isClientSide() && signal != state.getValue(POWERED)) {
            if (signal) {
                begins(level, pos, state);
            }
            level.setBlock(pos, state.setValue(POWERED, signal), Block.UPDATE_CLIENTS);
        }
    }

    /** On the server, just before a signal sets it off. */
    protected void begins(Level level, BlockPos pos, BlockState state) {
    }
}
