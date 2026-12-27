package za.co.neroland.nerocoasters.block;

import net.minecraft.core.BlockPos;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.phys.BlockHitResult;

import org.jetbrains.annotations.Nullable;

/** A spotlight that shines while it has a signal. A dye changes its colour. */
public class ShowLightBlock extends EffectBlock {

    public static final EnumProperty<DyeColor> COLOR = EnumProperty.create("color", DyeColor.class);

    public ShowLightBlock(BlockBehaviour.Properties properties) {
        super(properties, Kind.LIGHT);
        registerDefaultState(defaultBlockState().setValue(COLOR, DyeColor.LIME));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        super.createBlockStateDefinition(builder);
        builder.add(COLOR);
    }

    //? if >=1.21.2 {
    @Override
    protected InteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player,
            InteractionHand hand, BlockHitResult hit) {
        DyeColor colour = dye(stack);
        if (colour == null) {
            return InteractionResult.TRY_WITH_EMPTY_HAND;
        }
        if (!level.isClientSide()) {
            paint(state, level, pos, player, stack, colour);
        }
        return InteractionResult.SUCCESS;
    }
    //?} else if >=1.20.5 {
    /*// Before 1.21.2 a use with an item answers an ItemInteractionResult.
    @Override
    protected net.minecraft.world.ItemInteractionResult useItemOn(ItemStack stack, BlockState state, Level level,
            BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
        DyeColor colour = dye(stack);
        if (colour == null) {
            return net.minecraft.world.ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
        }
        if (!level.isClientSide()) {
            paint(state, level, pos, player, stack, colour);
        }
        return net.minecraft.world.ItemInteractionResult.sidedSuccess(level.isClientSide());
    }
    *///?} else {
    /*// Before 1.20.5 a block has one use method, with the item in the hand.
    @Override
    public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand,
            BlockHitResult hit) {
        ItemStack stack = player.getItemInHand(hand);
        DyeColor colour = dye(stack);
        if (colour == null) {
            return super.use(state, level, pos, player, hand, hit);
        }
        if (!level.isClientSide()) {
            paint(state, level, pos, player, stack, colour);
        }
        return InteractionResult.sidedSuccess(level.isClientSide());
    }
    *///?}

    private static @Nullable DyeColor dye(ItemStack stack) {
        //? if >=26.1 {
        return stack.get(net.minecraft.core.component.DataComponents.DYE);
        //?} else {
        /*// Before 26.1 the colour is the dye item's own.
        return stack.getItem() instanceof net.minecraft.world.item.DyeItem dye ? dye.getDyeColor() : null;
        *///?}
    }

    private static void paint(BlockState state, Level level, BlockPos pos, Player player, ItemStack stack,
            DyeColor colour) {
        if (state.getValue(COLOR) == colour) {
            return;
        }
        level.setBlock(pos, state.setValue(COLOR, colour), Block.UPDATE_ALL);
        level.playSound(null, pos, SoundEvents.DYE_USE, SoundSource.BLOCKS, 1, 1);
        if (!player.hasInfiniteMaterials()) {
            stack.shrink(1);
        }
    }
}
