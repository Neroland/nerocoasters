package za.co.neroland.nerocoasters.item;

import java.util.function.Consumer;

import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.TooltipDisplay;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.block.state.BlockState;

import za.co.neroland.nerocoasters.registry.ModBlocks;
import za.co.neroland.nerocoasters.server.TrackWork;

/** An item that works on a ride's track: the Track Wrench, Steel Track and the Steel Car. */
public class RideTool extends Item {

    /** What each of them does to a block. */
    public enum Job {
        /** Picks up a node, then lays track from it to the next. */
        JOIN,
        /** Mends the nearest break. */
        MEND,
        /** Adds a car to the train of the station it is used on. */
        ADD_CAR
    }

    private final Job job;

    public RideTool(Job job, Properties properties) {
        super(properties);
        this.job = job;
    }

    /** Whether {@code stack} works on track, so a node leaves the click to it. */
    public static boolean is(ItemStack stack) {
        return stack.getItem() instanceof RideTool || stack.getItem() instanceof RideBlockItem item
                && item.getBlock() == ModBlocks.TRACK_NODE.get();
    }

    @Override
    public InteractionResult useOn(UseOnContext context) {
        BlockPos pos = context.getClickedPos();
        BlockState state = context.getLevel().getBlockState(pos);
        boolean node = state.is(ModBlocks.TRACK_NODE.get());
        boolean track = node || state.is(ModBlocks.TRACK_PIECE.get());
        if (job == Job.JOIN ? !node : job == Job.ADD_CAR && !track) {
            return InteractionResult.PASS;
        }
        if (!(context.getLevel() instanceof ServerLevel level) || !(context.getPlayer() instanceof ServerPlayer player)) {
            // Only the server knows whether anything near is broken.
            return job == Job.MEND ? InteractionResult.PASS : InteractionResult.SUCCESS;
        }
        ItemStack stack = context.getItemInHand();
        switch (job) {
            case JOIN -> TrackWork.wrench(level, pos, player);
            case MEND -> {
                return TrackWork.repair(level, pos, player, stack) ? InteractionResult.SUCCESS_SERVER
                        : InteractionResult.PASS;
            }
            case ADD_CAR -> {
                if (TrackWork.addCar(level, pos, player) && !player.hasInfiniteMaterials()) {
                    stack.shrink(1);
                }
            }
        }
        return InteractionResult.SUCCESS;
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, TooltipDisplay display,
            Consumer<Component> lines, TooltipFlag flag) {
        Tooltips.add(getDescriptionId(), lines);
    }
}
