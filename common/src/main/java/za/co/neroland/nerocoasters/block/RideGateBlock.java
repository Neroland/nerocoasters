package za.co.neroland.nerocoasters.block;

import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;

/** A turnstile of the ride nearest to it: the entrance lets guests in one by one, the exit lets everybody out. */
public class RideGateBlock extends MachineBlock {

    public static final BooleanProperty OPEN = BlockStateProperties.OPEN;

    private final boolean entrance;

    public RideGateBlock(BlockBehaviour.Properties properties, boolean entrance) {
        super(properties, OPEN);
        this.entrance = entrance;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        super.createBlockStateDefinition(builder);
        builder.add(OPEN);
    }

    /** Whether guests go in here; else they only come out. */
    public boolean entrance() {
        return entrance;
    }
}
