package za.co.neroland.nerocoasters.music;

import java.util.Arrays;
import java.util.stream.IntStream;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

/**
 * The notes of a song and nothing else about it: no title, no composer. Each note is one number, so that a ride can be
 * saved and sent with them. Times are game ticks. Plain Java.
 */
public final class Song {

    /** The most notes that are kept, and the most that start in the same tick. */
    public static final int MOST = 2000;
    static final int AT_ONCE = 12;
    /** The last tick a note can start at. */
    static final int LATEST = (1 << 15) - 1;
    /** The longest song, in ticks. */
    static final int LONGEST = LATEST + 1200;
    /** The shortest one, and the shortest part that is played again and again. */
    private static final int SHORTEST = 10;
    public static final Song NONE = new Song(new int[0], 0, SHORTEST);

    private static final Codec<int[]> NOTES = Codec.INT_STREAM.xmap(IntStream::toArray, Arrays::stream);
    public static final Codec<Song> CODEC = RecordCodecBuilder.create(i -> i.group(
            NOTES.optionalFieldOf("notes", new int[0]).forGetter(Song::notes),
            Codec.INT.optionalFieldOf("from", 0).forGetter(Song::from),
            Codec.INT.optionalFieldOf("to", SHORTEST).forGetter(Song::to))
            .apply(i, Song::of));

    private final int[] notes;
    private final int from;
    private final int to;

    private Song(int[] notes, int from, int to) {
        this.notes = notes;
        this.from = from;
        this.to = to;
    }

    /**
     * A song from numbers that may come from anywhere.
     *
     * @param notes as {@link #note} makes them; the first {@link #MOST} count
     * @param from  the tick it starts again at, once it was played up to {@code to}
     */
    public static Song of(int[] notes, int from, int to) {
        int end = Math.max(SHORTEST, Math.min(LONGEST, to));
        int[] kept = Arrays.stream(notes).limit(MOST).filter(note -> note >= 0 && time(note) < end).sorted().toArray();
        return kept.length == 0 ? NONE : new Song(kept, Math.max(0, Math.min(end - SHORTEST, from)), end);
    }

    /** One note as a number; in order of time they are in order. */
    static int note(int time, int key, int velocity, Voice voice) {
        return time << 15 | key << 8 | velocity >> 2 << 3 | voice.ordinal();
    }

    /** The tick a note starts at. */
    public static int time(int note) {
        return note >> 15;
    }

    /** The key of a note, 0 to 127 with 60 as the middle C. */
    public static int key(int note) {
        return note >> 8 & 127;
    }

    /** How hard a note is played, from 0 to 1. */
    public static float loud(int note) {
        return (note >> 3 & 31) / 31F;
    }

    public static Voice voice(int note) {
        return Voice.byNumber(note);
    }

    /** All of its notes, in order; a copy. */
    public int[] notes() {
        return notes.clone();
    }

    public int size() {
        return notes.length;
    }

    public int from() {
        return from;
    }

    /** The tick after its last. */
    public int to() {
        return to;
    }

    /** Seconds until it starts again. */
    public int seconds() {
        return size() == 0 ? 0 : (to + 19) / 20;
    }

    /**
     * The notes that start {@code tick} ticks after the song began.
     *
     * @param again whether it starts again at its end
     */
    public int[] at(long tick, boolean again) {
        if (tick < 0 || notes.length == 0 || !again && tick >= to) {
            return new int[0];
        }
        int time = (int) (tick < to ? tick : from + (tick - from) % (to - from));
        int first = Arrays.binarySearch(notes, time << 15);
        first = first < 0 ? -1 - first : first;
        int last = first;
        while (last < notes.length && time(notes[last]) == time) {
            last++;
        }
        return Arrays.copyOfRange(notes, first, last);
    }

    /** The same for the same notes, on the server and on every client. */
    public int print() {
        return 31 * (31 * Arrays.hashCode(notes) + from) + to;
    }

    @Override
    public boolean equals(Object other) {
        return other == this || other instanceof Song song && from == song.from && to == song.to && Arrays.equals(notes, song.notes);
    }

    @Override
    public int hashCode() {
        return print();
    }
}
