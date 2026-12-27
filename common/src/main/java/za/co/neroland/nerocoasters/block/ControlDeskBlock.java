package za.co.neroland.nerocoasters.block;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.redstone.Orientation;
import net.minecraft.world.phys.BlockHitResult;

import za.co.neroland.nerocoasters.menu.DeskMenu;
import za.co.neroland.nerocoasters.ride.Ride;
import za.co.neroland.nerocoasters.server.RidePower;
import za.co.neroland.nerocoasters.server.RideRun;
import za.co.neroland.nerocoasters.server.RideServer;

/** The Control Desk: shows and runs the ride with the nearest station. A redstone signal sends the train. */
public class ControlDeskBlock extends MachineBlock {

    public static final BooleanProperty POWERED = BlockStateProperties.POWERED;

    public ControlDeskBlock(BlockBehaviour.Properties properties) {
        super(properties, POWERED);
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        super.createBlockStateDefinition(builder);
        builder.add(POWERED);
    }

    /** A desk set down beside a signal waits for the next one. */
    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        return super.getStateForPlacement(context)
                .setValue(POWERED, context.getLevel().hasNeighborSignal(context.getClickedPos()));
    }

    @Override
    protected void neighborChanged(BlockState state, Level level, BlockPos pos, Block neighbour, Orientation orientation,
            boolean movedByPiston) {
        boolean signal = level.hasNeighborSignal(pos);
        if (!(level instanceof ServerLevel server) || signal == state.getValue(POWERED)) {
            return;
        }
        level.setBlock(pos, state.setValue(POWERED, signal), Block.UPDATE_ALL);
        Ride ride = signal ? RidePower.rideNear(server, pos) : null;
        RideRun run = RideServer.run(server, ride);
        // A closed ride only goes for a test run from the desk itself.
        if (run != null && ride.open()) {
            run.send();
        }
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player,
            BlockHitResult hit) {
        if (level instanceof ServerLevel server && player instanceof ServerPlayer viewer) {
            DeskMenu.open(server, pos, viewer);
        }
        return InteractionResult.SUCCESS;
    }
}
