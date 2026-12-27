package za.co.neroland.nerocoasters.music;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.mojang.serialization.JsonOps;

import org.junit.jupiter.api.Test;

/** Songs, the choice of music and the clock it is played by. */
class MusicTest {

    private static final Song SONG = Song.of(new int[] {Song.note(0, 60, 100, Voice.VOID_BASS),
            Song.note(20, 127, 127, Voice.OTHER)}, 0, 40);

    @Test
    void aNoteKeepsWhatItIs() {
        int note = Song.note(Song.LATEST, 127, 127, Voice.OTHER);
        assertTrue(note > 0);
        assertEquals(Song.LATEST, Song.time(note));
        assertEquals(127, Song.key(note));
        assertEquals(Voice.OTHER, Song.voice(note));
        assertEquals(1F, Song.loud(note));
    }

    @Test
    void whatIsSavedIsReadAgain() {
        Music music = Music.NONE.with(SONG).with(Music.TUNE + 3);
        Music again = Music.CODEC.parse(JsonOps.INSTANCE,
                Music.CODEC.encodeStart(JsonOps.INSTANCE, music).result().orElseThrow()).result().orElseThrow();
        assertEquals(music, again);
        assertArrayEquals(SONG.notes(), again.song().notes());
        // Nothing is shared between two that were read without notes.
        for (int i = 0; i < 2; i++) {
            assertEquals(Music.NONE, Music.CODEC.parse(JsonOps.INSTANCE, new com.google.gson.JsonObject()).result().orElseThrow());
        }
    }

    @Test
    void aSongOfNonsenseIsTamed() {
        Song song = Song.of(new int[] {-5, Song.note(500, 60, 100, Voice.OTHER), Song.note(3, 60, 100, Voice.OTHER)},
                900, 100);
        assertEquals(1, song.size());
        assertTrue(song.from() < song.to());
        assertSame(Song.NONE, Song.of(new int[0], 5, -1));
        assertEquals(Song.MOST, Song.of(new int[5000], 0, 40).size());
    }

    @Test
    void onlyASongThatIsThereCanBeChosen() {
        assertEquals(Music.OWN, Music.NONE.with(Music.SONG).choice());
        assertEquals(Music.OWN, new Music(99, SONG).choice());
        Music music = Music.NONE.with(SONG);
        assertEquals(Music.SONG, music.choice());
        assertEquals(Music.SONG, music.with(Music.OFF).with(Music.SONG).choice());
        assertSame(music, music.with(-1));
        assertEquals(0, music.with(Music.TUNE).heard().song().size());
        assertSame(music, music.heard());
    }

    @Test
    void everyTickIsPlayedOnce() {
        Beat beat = new Beat();
        long played = 0;
        // A clock that starts late, stands, goes back a little and skips.
        for (long now : new long[] {2, 3, 4, 4, 3, 5, 8, 9}) {
            for (long tick = beat.first(now); tick <= now; tick++) {
                assertEquals(played++, tick);
            }
        }
        assertEquals(10, played);
        assertEquals(500, beat.first(500), "from here when it is far off");
        beat.rest();
        assertEquals(300, beat.first(300), "and for who comes by later");
        beat.rest();
        assertEquals(0, beat.first(1));
    }

    @Test
    void everyKeyOfEveryVoiceCanBePlayed() {
        for (Voice voice : Voice.values()) {
            for (int key = 0; key < 128; key++) {
                assertTrue(voice.pitch(key) >= 0.5F && voice.pitch(key) <= 2F);
                assertTrue(voice.standPitch(key) >= 0.5F && voice.standPitch(key) <= 2F);
            }
            assertEquals(voice, Voice.byNumber(voice.ordinal()));
        }
        assertEquals(1F, Voice.VOID_BASS.pitch(36));
        assertEquals("neronotes:voice.void_bass", Voice.VOID_BASS.sound());
        assertEquals(Voice.OTHER, Voice.byId("neronotes:other"));
    }
}
