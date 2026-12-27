package za.co.neroland.nerocoasters.music;

import java.util.Arrays;
import java.util.List;
import java.util.Locale;

import com.mojang.serialization.Dynamic;

/**
 * Reads the notes of a score in the form NeroNotes documents and saves on its disks: {@code v}, {@code tempo},
 * {@code tpb}, {@code loop_start}, {@code loop_end} and {@code layers}, each with a {@code voice} and its {@code notes}
 * as four numbers (tick, key, velocity, length). It reads nothing else and trusts nothing it reads. Plain Java.
 */
public final class SongReader {

    /** The newest form this can read. */
    private static final int VERSION = 1;
    private static final int LAYERS = 16;
    private static final int A_NOTE = 4;
    /** The most notes that are looked at. */
    private static final int LOOKED_AT = 20_000;
    private static final int TICKS_A_MINUTE = 1200;
    /** The rest before a song without a loop of its own starts again. */
    private static final int REST = 20;

    /** What came of reading. The order is sent to clients: only ever append. */
    public enum Said {
        COPIED,
        /** Copied, but not all of it. */
        CUT,
        NO_DISK,
        BLANK,
        TOO_NEW,
        UNREADABLE;

        private static final Said[] ALL = values();

        /** The language key of the sentence for it. */
        public String key() {
            return "nerocoasters.song." + name().toLowerCase(Locale.ROOT);
        }

        public static Said byNumber(int number) {
            return number >= 0 && number < ALL.length ? ALL[number] : UNREADABLE;
        }
    }

    /** @param song without notes when there is none */
    public record Result(Said said, Song song) {

        public static Result no(Said said) {
            return new Result(said, Song.NONE);
        }
    }

    private SongReader() {
    }

    public static Result read(Dynamic<?> score) {
        int version = score.get("v").asInt(0);
        if (version > VERSION) {
            return Result.no(Said.TOO_NEW);
        }
        int tempo = score.get("tempo").asInt(0);
        int parts = score.get("tpb").asInt(0);
        int loopTo = score.get("loop_end").asInt(0);
        if (version < 1 || tempo < 1 || tempo > 960 || parts < 1 || parts > 192 || loopTo < 0
                || score.get("layers").asStreamOpt().result().isEmpty()) {
            return Result.no(Said.UNREADABLE);
        }
        double tick = (double) TICKS_A_MINUTE / (tempo * parts);
        // As in NeroNotes: a loop ends before its last tick, and 0 means that there is none.
        int end = loopTo == 0 ? Song.LONGEST : ticks(loopTo, tick);
        int[] found = new int[LOOKED_AT];
        int count = 0;
        boolean cut = false;
        List<? extends Dynamic<?>> layers = score.get("layers").asStream().limit(LAYERS + 1L).toList();
        cut |= layers.size() > LAYERS;
        for (Dynamic<?> layer : layers.subList(0, Math.min(LAYERS, layers.size()))) {
            Voice voice = Voice.byId(layer.get("voice").asString(""));
            int[] numbers = layer.get("notes").asIntStream().limit((long) A_NOTE * LOOKED_AT).toArray();
            for (int i = 0; i + A_NOTE <= numbers.length; i += A_NOTE) {
                int key = numbers[i + 1];
                int velocity = numbers[i + 2];
                if (numbers[i] < 0 || key < 0 || key > 127 || velocity < 1 || velocity > 127
                        || loopTo > 0 && numbers[i] >= loopTo) {
                    continue;
                }
                int time = ticks(numbers[i], tick);
                if (count == LOOKED_AT || time > Song.LATEST) {
                    cut = true;
                    continue;
                }
                // The last notes of a loop may round up to its end.
                found[count++] = Song.note(Math.min(time, Math.max(0, end - 1)), key, velocity, voice);
            }
        }
        if (count == 0) {
            return Result.no(Said.BLANK);
        }
        int[] kept = thinned(Arrays.stream(found, 0, count).sorted().toArray());
        int[] notes = Arrays.copyOf(kept, Math.min(kept.length, Song.MOST));
        boolean tooLong = notes.length < kept.length;
        cut |= kept.length < count || tooLong;
        int last = Song.time(notes[notes.length - 1]);
        int to = loopTo == 0 || tooLong || end > Song.LONGEST ? last + REST : end;
        int from = loopTo == 0 ? 0 : ticks(Math.max(0, score.get("loop_start").asInt(0)), tick);
        return new Result(cut ? Said.CUT : Said.COPIED, Song.of(notes, from >= to ? 0 : from, to));
    }

    /** Game ticks to the tick {@code at} of a score, each from the start so that nothing adds up. */
    private static int ticks(int at, double tick) {
        return (int) Math.min(Integer.MAX_VALUE, Math.round(at * tick));
    }

    /** Without the notes that are too many at once. */
    private static int[] thinned(int[] notes) {
        int[] out = new int[notes.length];
        int size = 0;
        int together = 0;
        for (int note : notes) {
            boolean same = size > 0 && Song.time(out[size - 1]) == Song.time(note);
            together = same ? together + 1 : 1;
            if (together <= Song.AT_ONCE) {
                out[size++] = note;
            }
        }
        return Arrays.copyOf(out, size);
    }
}
