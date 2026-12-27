package za.co.neroland.nerocoasters.block;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;

import za.co.neroland.nerocoasters.menu.PhotoBoothMenu;

/** Where riders get the photos of their last rides. */
public class PhotoBoothBlock extends MachineBlock {

    public PhotoBoothBlock(BlockBehaviour.Properties properties) {
        super(properties);
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player,
            BlockHitResult hit) {
        if (level instanceof ServerLevel server && player instanceof ServerPlayer viewer) {
            PhotoBoothMenu.open(server, pos, viewer);
        }
        return InteractionResult.SUCCESS;
    }
}
