package za.co.neroland.nerocoasters.music;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Arrays;

import com.mojang.serialization.Dynamic;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.NbtOps;

import org.junit.jupiter.api.Test;

import za.co.neroland.nerocoasters.music.SongReader.Result;
import za.co.neroland.nerocoasters.music.SongReader.Said;

/** Scores saved the way NeroNotes saves them are read, and whatever else comes along does no harm. */
class SongReaderTest {

    /** A score as NeroNotes' ScoreCodec writes it. */
    private static CompoundTag score(int tempo, int parts, int loopFrom, int loopTo, CompoundTag... layers) {
        CompoundTag tag = new CompoundTag();
        tag.putInt("v", 1);
        tag.putInt("tempo", tempo);
        tag.putInt("tpb", parts);
        tag.putInt("loop_start", loopFrom);
        tag.putInt("loop_end", loopTo);
        ListTag list = new ListTag();
        list.addAll(Arrays.asList(layers));
        tag.put("layers", list);
        return tag;
    }

    /** @param notes tick, key, velocity and length of each */
    private static CompoundTag layer(String voice, int... notes) {
        CompoundTag tag = new CompoundTag();
        tag.putString("voice", voice);
        tag.putIntArray("notes", notes);
        return tag;
    }

    private static Result read(CompoundTag score) {
        return SongReader.read(new Dynamic<>(NbtOps.INSTANCE, score));
    }

    @Test
    void aScoreBecomesNotesOnGameTicks() {
        // 150 beats a minute in 4 parts: two game ticks for each tick of the score.
        Result read = read(score(150, 4, 4, 16, layer("neronotes:void_bass", 0, 36, 127, 2, 4, 40, 64, 2),
                layer("neronotes:crystal_pluck", 4, 72, 100, 1)));
        assertEquals(Said.COPIED, read.said());
        Song song = read.song();
        assertEquals(3, song.size());
        assertEquals(8, song.from());
        assertEquals(32, song.to());
        int first = song.at(0, true)[0];
        assertEquals(Voice.VOID_BASS, Song.voice(first));
        assertEquals(36, Song.key(first));
        assertEquals(1F, Song.loud(first));
        assertEquals(2, song.at(8, true).length);
        assertEquals(0, song.at(9, true).length);
    }

    @Test
    void aLoopStartsAgainAtItsOwnPlace() {
        Song song = read(score(150, 4, 4, 16, layer("neronotes:pulse_lead", 0, 60, 90, 1, 4, 64, 90, 1))).song();
        assertArrayEquals(song.at(8, true), song.at(32, true));
        assertArrayEquals(song.at(8, true), song.at(32 + 24 * 1000L, true));
        assertEquals(0, song.at(32, false).length);
        assertEquals(1, song.at(8, false).length);
    }

    @Test
    void partsOfATickDoNotAddUp() {
        // 125 beats in 4 parts are 2.4 ticks each: the hundredth is at 240.
        Song song = read(score(125, 4, 0, 0, layer("neronotes:plasma_kick", 100, 36, 100, 1))).song();
        assertEquals(240, Song.time(song.notes()[0]));
        assertTrue(song.to() > 240, "a song without a loop ends after its last note");
    }

    @Test
    void anUnknownVoiceIsPlayedByAnother() {
        Result read = read(score(120, 4, 0, 0, layer("somemod:harp", 0, 60, 100, 1)));
        assertEquals(Said.COPIED, read.said());
        assertEquals(Voice.OTHER, Song.voice(read.song().notes()[0]));
    }

    @Test
    void whatCannotBeReadIsSaidSo() {
        CompoundTag newer = score(120, 4, 0, 0, layer("neronotes:void_bass", 0, 36, 100, 1));
        newer.putInt("v", 2);
        assertEquals(Said.TOO_NEW, read(newer).said());
        assertEquals(Said.UNREADABLE, read(new CompoundTag()).said());
        assertEquals(Said.UNREADABLE, read(score(0, 4, 0, 0)).said());
        assertEquals(Said.UNREADABLE, read(score(120, 100_000, 0, 0)).said());
        assertEquals(Said.UNREADABLE, read(score(120, 4, 0, -5)).said());
        assertEquals(Said.BLANK, read(score(120, 4, 0, 0)).said());
        CompoundTag odd = score(120, 4, 0, 0);
        odd.putString("layers", "none");
        assertEquals(Said.UNREADABLE, read(odd).said());
    }

    @Test
    void brokenNotesAreLeftOut() {
        Result read = read(score(150, 4, 0, 8, layer("neronotes:void_bass", -1, 36, 100, 1, 0, 200, 100, 1, 0, 36, 0, 1,
                9, 36, 100, 1, 2, 36, 100, 1, 3, 36)));
        assertEquals(1, read.song().size());
        assertEquals(4, Song.time(read.song().notes()[0]));
    }

    @Test
    void aSongNeverGetsTooBig() {
        int[] many = new int[4 * 30_000];
        for (int i = 0; i < many.length / 4; i++) {
            many[4 * i] = i;
            many[4 * i + 1] = 60;
            many[4 * i + 2] = 100;
        }
        Result read = read(score(150, 4, 0, 30_000, layer("neronotes:grav_pad", many)));
        assertEquals(Said.CUT, read.said());
        assertEquals(Song.MOST, read.song().size());
        int[] chord = new int[4 * 100];
        for (int i = 0; i < 100; i++) {
            chord[4 * i + 1] = i;
            chord[4 * i + 2] = 100;
        }
        assertEquals(Song.AT_ONCE, read(score(150, 4, 0, 0, layer("neronotes:grav_pad", chord))).song().size());
        Result late = read(score(1, 1, 0, 0, layer("neronotes:grav_pad", 0, 60, 100, 1, Integer.MAX_VALUE, 60, 100, 1)));
        assertEquals(Said.CUT, late.said());
        assertEquals(1, late.song().size());
    }
}
