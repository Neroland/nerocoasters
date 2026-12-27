package za.co.neroland.nerocoasters.block;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Containers;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;

import org.jetbrains.annotations.Nullable;

import za.co.neroland.nerocoasters.item.RideTool;
import za.co.neroland.nerocoasters.menu.MenuOpener;
import za.co.neroland.nerocoasters.server.BuildRun;
import za.co.neroland.nerocoasters.server.PlanWork;

/** The Ride Designer: the table a ride is planned on. It holds what the Builder Cart builds with. */
public class RideDesignerBlock extends MachineBlock implements EntityBlock {

    public RideDesignerBlock(BlockBehaviour.Properties properties) {
        super(properties);
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new RideDesignerBlockEntity(pos, state);
    }

    @Override
    public <T extends BlockEntity> @Nullable BlockEntityTicker<T> getTicker(Level level, BlockState state,
            BlockEntityType<T> type) {
        return level.isClientSide() ? null : (l, pos, s, entity) -> {
            if (l instanceof ServerLevel server && entity instanceof RideDesignerBlockEntity designer) {
                designer.tick(server);
            }
        };
    }

    private static void open(Level level, BlockPos pos, Player player) {
        if (level instanceof ServerLevel server && player instanceof ServerPlayer viewer
                && level.getBlockEntity(pos) instanceof RideDesignerBlockEntity designer) {
            PlanWork.bind(server, pos, viewer);
            MenuOpener.open(viewer, designer);
        }
    }

    // The Builder Cart docks on the designer; anything else opens it.
    //? if >=1.21.2 {
    @Override
    protected InteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player,
            InteractionHand hand, BlockHitResult hit) {
        return RideTool.docks(stack) ? InteractionResult.PASS : InteractionResult.TRY_WITH_EMPTY_HAND;
    }
    //?} else if >=1.20.5 {
    /*@Override
    protected net.minecraft.world.ItemInteractionResult useItemOn(ItemStack stack, BlockState state, Level level,
            BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
        return RideTool.docks(stack) ? net.minecraft.world.ItemInteractionResult.SKIP_DEFAULT_BLOCK_INTERACTION
                : net.minecraft.world.ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
    }
    *///?} else {
    /*@Override
    public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand,
            BlockHitResult hit) {
        if (hand != InteractionHand.MAIN_HAND || RideTool.docks(player.getItemInHand(hand))) {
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

    // From 1.21.5 the block entity drops what is in it by itself.
    //? if >=1.21.5 {
    @Override
    protected void affectNeighborsAfterRemoval(BlockState state, ServerLevel level, BlockPos pos, boolean movedByPiston) {
        Containers.updateNeighboursAfterDestroy(state, level, pos);
        BuildRun.designerGone(level, pos);
    }
    //?} else {
    /*@Override
    protected void onRemove(BlockState state, Level level, BlockPos pos, BlockState newState, boolean movedByPiston) {
        Containers.dropContentsOnDestroy(state, newState, level, pos);
        super.onRemove(state, level, pos, newState, movedByPiston);
        if (!newState.is(this) && level instanceof ServerLevel server) {
            BuildRun.designerGone(server, pos);
        }
    }
    *///?}

    @Override
    protected boolean hasAnalogOutputSignal(BlockState state) {
        return true;
    }

    @Override
    protected int getAnalogOutputSignal(BlockState state, Level level, BlockPos pos, Direction direction) {
        return AbstractContainerMenu.getRedstoneSignalFromBlockEntity(level.getBlockEntity(pos));
    }
}
