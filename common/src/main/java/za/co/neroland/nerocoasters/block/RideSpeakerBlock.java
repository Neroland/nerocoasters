package za.co.neroland.nerocoasters.block;

import net.minecraft.core.BlockPos;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.phys.BlockHitResult;

/** Plays its tune once at every signal. Using it picks the next tune. */
public class RideSpeakerBlock extends EffectBlock {

    public static final IntegerProperty TUNE = IntegerProperty.create("tune", 0, 7);

    public RideSpeakerBlock(BlockBehaviour.Properties properties) {
        super(properties, Kind.SPEAKER);
        registerDefaultState(defaultBlockState().setValue(TUNE, 0));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        super.createBlockStateDefinition(builder);
        builder.add(TUNE);
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player,
            BlockHitResult hit) {
        if (!level.isClientSide()) {
            level.setBlock(pos, state.cycle(TUNE), Block.UPDATE_ALL);
        }
        return InteractionResult.SUCCESS;
    }
}
