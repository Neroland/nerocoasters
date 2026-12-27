package za.co.neroland.nerocoasters.gametest;

import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;

import za.co.neroland.nerocoasters.block.RideSpeakerBlock;
import za.co.neroland.nerocoasters.block.RideSpeakerBlockEntity;
import za.co.neroland.nerocoasters.block.TrackSensorBlock;
import za.co.neroland.nerocoasters.menu.DeskMenu;
import za.co.neroland.nerocoasters.music.Music;
import za.co.neroland.nerocoasters.registry.ModBlocks;

/** Songs from a disk, with a stand-in for NeroNotes' Custom Disk, and the strength of a Track Sensor. */
final class MusicTests {

    private static final int NOTES = 3;

    private MusicTests() {
    }

    /** A disk as NeroNotes presses one, with a title and a composer that must not be copied. */
    private static ItemStack disk(int version) {
        CompoundTag layer = new CompoundTag();
        layer.putString("voice", "neronotes:pulse_lead");
        layer.putIntArray("notes", new int[] {0, 72, 100, 1, 2, 76, 100, 1, 4, 79, 100, 1});
        ListTag layers = new ListTag();
        layers.add(layer);
        CompoundTag score = new CompoundTag();
        score.putInt("v", version);
        score.putInt("tempo", 150);
        score.putInt("tpb", 4);
        score.putInt("loop_start", 0);
        score.putInt("loop_end", 8);
        score.put("layers", layers);
        CompoundTag contents = new CompoundTag();
        contents.putString("title", "Secret Title");
        contents.putString("author_name", "Somebody");
        contents.put("score", score);
        ItemStack disk = new ItemStack(NeroCoastersGameTests.DISK.get());
        DataComponentType<CompoundTag> type = NeroCoastersGameTests.DISK_CONTENTS.get();
        disk.set(type, contents);
        return disk;
    }

    /** The owner copies a song at the desk and gets the disk back; a speaker takes one too. */
    static void songsComeFromADisk(GameTestHelper helper) {
        BuiltRide built = new BuiltRide(helper);
        BlockPos speaker = built.origin.offset(9, 1, 11);
        new Steps(helper, built::clear).now(built::layTrack).now(built::placeMachines).then(() -> built.run() != null).now(() -> {
            built.check(built.ride().music().equals(Music.NONE), "a new ride is silent");
            built.use(ItemStack.EMPTY, built.desk);
            built.check(built.player.containerMenu instanceof DeskMenu, "the desk did not open");
            DeskMenu menu = (DeskMenu) built.player.containerMenu;
            built.check(!menu.getSlot(0).mayPlace(new ItemStack(Items.DIRT)), "only a disk goes in");
            built.check(!menu.clickMenuButton(built.player, DeskMenu.BUTTON_COPY), "nothing to copy");
            built.check(menu.clickMenuButton(built.player, DeskMenu.BUTTON_MUSIC + Music.TUNE + 2)
                    && built.ride().music().choice() == Music.TUNE + 2, "a tune was chosen");
            built.player.getInventory().setItem(20, disk(1));
            menu.quickMoveStack(built.player, 12);
            built.check(!menu.getSlot(0).getItem().isEmpty(), "the disk went in");
            built.check(menu.clickMenuButton(built.player, DeskMenu.BUTTON_COPY), "the song was not copied");
            Music music = built.ride().music();
            built.check(music.choice() == Music.SONG && music.song().size() == NOTES, "a wrong song");
            built.player.closeContainer();
            built.check(built.held(NeroCoastersGameTests.DISK.get()) == 1, "the disk did not come back");
        }).now(() -> {
            BlockState state = ModBlocks.RIDE_SPEAKER.get().defaultBlockState();
            built.level.setBlockAndUpdate(speaker, state);
            built.use(disk(2), speaker);
            built.check(tune(built, speaker) == 0, "a disk from the future is refused");
            ItemStack disk = disk(1);
            built.use(disk, speaker);
            built.check(disk.getCount() == 1 && tune(built, speaker) == RideSpeakerBlock.SONG, "the speaker has no song");
            built.check(built.level.getBlockEntity(speaker) instanceof RideSpeakerBlockEntity block
                    && block.song().equals(built.ride().music().song()), "another song");
            built.level.setBlockAndUpdate(speaker.above(), Blocks.REDSTONE_BLOCK.defaultBlockState());
            built.check(built.level.getBlockState(speaker).getValue(BlockStateProperties.POWERED), "it does not play");
            built.level.setBlockAndUpdate(speaker.above(), Blocks.AIR.defaultBlockState());
            built.use(ItemStack.EMPTY, speaker);
            built.check(tune(built, speaker) == 0, "after the song comes the first tune");
        }).start();
    }

    private static int tune(BuiltRide built, BlockPos pos) {
        return built.level.getBlockState(pos).getValue(RideSpeakerBlock.TUNE);
    }

    /** A sensor gives the strength it was set to, beside it and through dust: each picks its own scene of a hub. */
    static void aSensorGivesItsStrength(GameTestHelper helper) {
        BuiltRide built = new BuiltRide(helper);
        BlockPos sensor = built.origin.offset(4, 1, 11);
        new Steps(helper, built::clear).now(() -> {
            built.level.setBlockAndUpdate(sensor, ModBlocks.TRACK_SENSOR.get().defaultBlockState());
            built.level.setBlockAndUpdate(sensor.east(), Blocks.REDSTONE_WIRE.defaultBlockState());
            built.level.setBlockAndUpdate(sensor.east(2), Blocks.REDSTONE_WIRE.defaultBlockState());
            built.check(strength(built, sensor) == 15, "full strength at first");
            for (int strength = 1; strength <= 15; strength++) {
                built.use(ItemStack.EMPTY, sensor);
                built.check(strength(built, sensor) == strength, "not set to " + strength);
                BlockState set = built.level.getBlockState(sensor);
                built.level.setBlock(sensor, set.setValue(TrackSensorBlock.POWERED, true), Block.UPDATE_ALL);
                built.check(built.level.getBestNeighborSignal(sensor.west()) == strength, "beside it not " + strength);
                built.check(dust(built, sensor.east()) == strength && dust(built, sensor.east(2)) == strength - 1,
                        "through dust not " + strength);
                built.level.setBlock(sensor, set, Block.UPDATE_ALL);
                built.check(dust(built, sensor.east()) == 0, "it goes off again");
            }
        }).start();
    }

    private static int strength(BuiltRide built, BlockPos pos) {
        return built.level.getBlockState(pos).getValue(TrackSensorBlock.STRENGTH);
    }

    private static int dust(BuiltRide built, BlockPos pos) {
        return built.level.getBlockState(pos).getValue(BlockStateProperties.POWER);
    }
}
