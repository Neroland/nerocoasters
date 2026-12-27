package za.co.neroland.nerocoasters.item;

import java.util.function.Consumer;

import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.TooltipDisplay;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;

import za.co.neroland.nerocoasters.registry.ModBlocks;
import za.co.neroland.nerocoasters.server.TrackWork;

/** A NeroCoasters block's item, with its tooltip. Used on a ride that misses such a block, it mends the ride. */
public class RideBlockItem extends BlockItem {

    public RideBlockItem(Block block, Properties properties) {
        super(block, properties);
    }

    @Override
    public InteractionResult useOn(UseOnContext context) {
        BlockState state = context.getLevel().getBlockState(context.getClickedPos());
        if ((state.is(ModBlocks.TRACK_NODE.get()) || state.is(ModBlocks.TRACK_PIECE.get())
                || state.is(ModBlocks.STEEL_SUPPORT.get()))
                && context.getLevel() instanceof ServerLevel level && context.getPlayer() instanceof ServerPlayer player
                && TrackWork.repair(level, context.getClickedPos(), player, context.getItemInHand())) {
            return InteractionResult.SUCCESS_SERVER;
        }
        return super.useOn(context);
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, TooltipDisplay display,
            Consumer<Component> lines, TooltipFlag flag) {
        Tooltips.add(getDescriptionId(), lines);
    }
}
