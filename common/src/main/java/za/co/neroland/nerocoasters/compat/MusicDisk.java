package za.co.neroland.nerocoasters.compat;

import com.mojang.serialization.Dynamic;

import org.jetbrains.annotations.Nullable;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.NbtOps;
import net.minecraft.nbt.Tag;
import net.minecraft.world.item.ItemStack;

import za.co.neroland.nerocoasters.music.SongReader;
import za.co.neroland.nerocoasters.music.SongReader.Said;

/**
 * Reads the song on a Custom Disk of NeroNotes. The disk is known by its ids only and its data is read as plain tags, so
 * nothing here needs NeroNotes. Of all that is on a disk only the score is looked at, never its title or composer.
 */
public final class MusicDisk {

    public static final String ITEM = "neronotes:custom_disk";
    public static final String CONTENTS = "neronotes:disk_contents";

    private MusicDisk() {
    }

    public static boolean is(ItemStack stack) {
        return !stack.isEmpty() && ITEM.equals(BuiltInRegistries.ITEM.getKey(stack.getItem()).toString());
    }

    public static SongReader.Result read(ItemStack stack) {
        if (!is(stack)) {
            return SongReader.Result.no(Said.NO_DISK);
        }
        try {
            Tag contents = contents(stack);
            return contents == null ? SongReader.Result.no(Said.BLANK)
                    : new Dynamic<>(NbtOps.INSTANCE, contents).get("score").result().map(SongReader::read)
                            .orElseGet(() -> SongReader.Result.no(Said.UNREADABLE));
        } catch (RuntimeException e) {
            // Another mod wrote it: whatever is wrong with it, the ride goes on.
            return SongReader.Result.no(Said.UNREADABLE);
        }
    }

    //? if >=1.20.5 {
    private static @Nullable Tag contents(ItemStack stack) {
        net.minecraft.core.component.DataComponentType<?> type = BuiltInRegistries.DATA_COMPONENT_TYPE
                .getOptional(net.minecraft.resources.Identifier.parse(CONTENTS)).orElse(null);
        return type == null ? null : encoded(type, stack);
    }

    private static <T> @Nullable Tag encoded(net.minecraft.core.component.DataComponentType<T> type, ItemStack stack) {
        T value = stack.get(type);
        return value == null || type.codec() == null ? null
                : type.codec().encodeStart(NbtOps.INSTANCE, value).result().orElse(null);
    }
    //?} else {
    /*private static @Nullable Tag contents(ItemStack stack) {
        return stack.getTag() == null ? null : stack.getTag().get(CONTENTS);
    }
    *///?}
}
