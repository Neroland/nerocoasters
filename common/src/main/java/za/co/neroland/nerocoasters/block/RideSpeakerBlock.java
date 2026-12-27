package za.co.neroland.nerocoasters.block;

import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.phys.BlockHitResult;

import za.co.neroland.nerocoasters.compat.MusicDisk;
import za.co.neroland.nerocoasters.music.Music;
import za.co.neroland.nerocoasters.music.SongReader;
import za.co.neroland.nerocoasters.music.SongReader.Said;

/** Plays its tune once at every signal. Using it picks the next tune; a Custom Disk of NeroNotes gives it a song. */
public class RideSpeakerBlock extends EffectBlock implements EntityBlock {

    /** What {@link #TUNE} says while it plays the song it was given. */
    public static final int SONG = Music.TUNES;
    public static final IntegerProperty TUNE = IntegerProperty.create("tune", 0, SONG);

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
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new RideSpeakerBlockEntity(pos, state);
    }

    @Override
    protected void begins(Level level, BlockPos pos, BlockState state) {
        if (state.getValue(TUNE) == SONG) {
            tell(level, pos);
        }
    }

    private static void tell(Level level, BlockPos pos) {
        if (level instanceof ServerLevel server && level.getBlockEntity(pos) instanceof RideSpeakerBlockEntity speaker) {
            speaker.tell(server);
        }
    }

    private static InteractionResult next(BlockState state, Level level, BlockPos pos) {
        if (!level.isClientSide()) {
            int next = state.getValue(TUNE) + 1;
            boolean song = level.getBlockEntity(pos) instanceof RideSpeakerBlockEntity speaker && speaker.song().size() > 0;
            next = next > (song ? SONG : SONG - 1) ? 0 : next;
            if (next == SONG) {
                tell(level, pos);
            }
            level.setBlock(pos, state.setValue(TUNE, next), Block.UPDATE_ALL);
        }
        return InteractionResult.SUCCESS;
    }

    /** Copies the song of the disk; the player keeps the disk. */
    private static void copy(BlockState state, Level level, BlockPos pos, Player player, ItemStack disk) {
        if (!(level.getBlockEntity(pos) instanceof RideSpeakerBlockEntity speaker)) {
            return;
        }
        SongReader.Result read = MusicDisk.read(disk);
        if (read.song().size() > 0) {
            speaker.setSong(read.song());
            tell(level, pos);
            level.setBlock(pos, state.setValue(TUNE, SONG), Block.UPDATE_ALL);
        }
        say(player, read.said());
    }

    private static void say(Player player, Said said) {
        if (player instanceof ServerPlayer listener) {
            listener.sendOverlayMessage(Component.translatable(said.key()));
        }
    }

    //? if >=1.20.5 {
    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player,
            BlockHitResult hit) {
        return next(state, level, pos);
    }
    //?}

    //? if >=1.21.2 {
    @Override
    protected InteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player,
            InteractionHand hand, BlockHitResult hit) {
        if (!MusicDisk.is(stack)) {
            return InteractionResult.TRY_WITH_EMPTY_HAND;
        }
        if (!level.isClientSide()) {
            copy(state, level, pos, player, stack);
        }
        return InteractionResult.SUCCESS;
    }
    //?} else if >=1.20.5 {
    /*// Before 1.21.2 a use with an item answers an ItemInteractionResult.
    @Override
    protected net.minecraft.world.ItemInteractionResult useItemOn(ItemStack stack, BlockState state, Level level,
            BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
        if (!MusicDisk.is(stack)) {
            return net.minecraft.world.ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
        }
        if (!level.isClientSide()) {
            copy(state, level, pos, player, stack);
        }
        return net.minecraft.world.ItemInteractionResult.sidedSuccess(level.isClientSide());
    }
    *///?} else {
    /*// Before 1.20.5 a block has one use method, with the item in the hand.
    @Override
    public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand,
            BlockHitResult hit) {
        ItemStack stack = player.getItemInHand(hand);
        if (!MusicDisk.is(stack)) {
            return next(state, level, pos);
        }
        if (!level.isClientSide()) {
            copy(state, level, pos, player, stack);
        }
        return InteractionResult.sidedSuccess(level.isClientSide());
    }
    *///?}
}
