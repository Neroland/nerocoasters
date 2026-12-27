package za.co.neroland.nerocoasters.block;

import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.phys.BlockHitResult;

import org.jetbrains.annotations.Nullable;

import za.co.neroland.nerocoasters.server.RidePower;

/** The Power Inlet: takes energy in for the ride with the nearest station. Lit while it holds any. */
public class PowerInletBlock extends MachineBlock implements EntityBlock {

    public static final BooleanProperty LIT = BlockStateProperties.LIT;

    public PowerInletBlock(BlockBehaviour.Properties properties) {
        super(properties, LIT);
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        super.createBlockStateDefinition(builder);
        builder.add(LIT);
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new PowerInletBlockEntity(pos, state);
    }

    @Override
    public <T extends BlockEntity> @Nullable BlockEntityTicker<T> getTicker(Level level, BlockState state,
            BlockEntityType<T> type) {
        return level.isClientSide() ? null : (l, pos, s, entity) -> {
            if (entity instanceof PowerInletBlockEntity inlet) {
                inlet.lamp();
            }
        };
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player,
            BlockHitResult hit) {
        if (level instanceof ServerLevel server && player instanceof ServerPlayer viewer
                && level.getBlockEntity(pos) instanceof PowerInletBlockEntity inlet) {
            boolean feeds = RidePower.rideNear(server, pos) != null;
            viewer.sendOverlayMessage(Component.translatable(
                    feeds ? "nerocoasters.inlet.feeds" : "nerocoasters.inlet.alone",
                    inlet.stored(), PowerInletBlockEntity.CAPACITY, RidePower.REACH));
        }
        return InteractionResult.SUCCESS;
    }
}
