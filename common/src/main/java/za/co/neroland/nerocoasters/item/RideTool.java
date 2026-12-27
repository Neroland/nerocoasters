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

import za.co.neroland.nerolandcore.repair.FieldRepairKitItem;

import za.co.neroland.nerocoasters.block.FlatBaseBlock;
import za.co.neroland.nerocoasters.registry.ModBlocks;
import za.co.neroland.nerocoasters.server.BuildRun;
import za.co.neroland.nerocoasters.server.TrackWork;

/** An item that works on a ride's track: the Track Wrench, track, cars and the Builder Cart. */
public class RideTool extends Item {

    /** What each of them does to a block. */
    public enum Job {
        /** Picks up a node, then lays track from it to the next. */
        JOIN,
        /** Mends the nearest break. */
        MEND,
        /** Adds a car to the train of the station it is used on. */
        ADD_CAR,
        /** Docks at the station it is used on, at a Ride Designer, or at the base of a flat ride. */
        DOCK
    }

    private final Job job;

    public RideTool(Job job, Properties properties) {
        super(properties);
        this.job = job;
    }

    /** Whether {@code stack} works on track, so a node leaves the click to it. */
    public static boolean is(ItemStack stack) {
        return stack.getItem() instanceof RideTool || stack.getItem() instanceof RideBlockItem item
                && item.getBlock() == ModBlocks.TRACK_NODE.get() || FieldRepairKitItem.isKit(stack);
    }

    /** Whether {@code stack} is a Builder Cart, so a Ride Designer or a flat ride's base leaves the click to it. */
    public static boolean docks(ItemStack stack) {
        return stack.getItem() instanceof RideTool tool && tool.job == Job.DOCK;
    }

    @Override
    public InteractionResult useOn(UseOnContext context) {
        BlockPos pos = context.getClickedPos();
        BlockState state = context.getLevel().getBlockState(pos);
        boolean node = state.is(ModBlocks.TRACK_NODE.get());
        boolean track = node || state.is(ModBlocks.TRACK_PIECE.get());
        boolean fits = switch (job) {
            case JOIN -> node;
            case ADD_CAR -> track;
            case DOCK -> track || state.is(ModBlocks.RIDE_DESIGNER.get()) || state.getBlock() instanceof FlatBaseBlock;
            case MEND -> true;
        };
        if (!fits) {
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
                if (this instanceof CarItem car) {
                    TrackWork.addCar(level, pos, car.family(), player);
                }
            }
            case DOCK -> {
                if (BuildRun.dock(level, pos, player) && !player.hasInfiniteMaterials()) {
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
