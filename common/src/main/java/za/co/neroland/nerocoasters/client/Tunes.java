package za.co.neroland.nerocoasters.client;

import java.util.ArrayList;
import java.util.List;

/**
 * The eight short tunes of a Ride Speaker, all written for NeroCoasters. Each is played note by note on one of
 * vanilla's note block sounds, on whole ticks so that it keeps time. Plain Java.
 */
final class Tunes {

    static final int COUNT = 8;
    /** How long somebody who chooses a tune hears of it, in ticks. */
    static final int TASTE = 40;

    /** @param tick when it is played; @param key 0 to 24 as on a note block, two octaves from F sharp */
    record Note(int tick, int key) {

        /** How fast the sound is played for it. */
        float pitch() {
            return (float) Math.pow(2, (key - 12) / 12.0);
        }
    }

    // One letter is one step: a is key 0, y is key 24, a dot is a rest. The second line plays along.
    private static final List<Tune> ALL = List.of(
            // A waltz for the carousel mood.
            tune(4, "m.qt.qr.oq..o.rv.tq.om..", "a..h..f..a..f..h..h..a.."),
            // A fanfare: the gates are open.
            tune(3, "m.mmq.q.t...q.t.y...", "a.....e.....h...m..."),
            // Up the hill and down again.
            tune(2, "mqtqmqtqorvrorvrqtxtqtxtytqmjhca", "a.......f.......h.......m......."),
            // Three, two, one, go.
            tune(5, "m...m...m...y.vty...", "a...a...a...m...m..."),
            // A slow evening in the park.
            tune(3, "t..q..o.m...o..q..t.v...t.......", "a.....f.....h.....f.....a......."),
            // At a gallop through the canyon.
            tune(2, "h.hhm.hhh.hhq.hhh.hhm.oqrqomh...", "a...a...a...a...a...a...f...a..."),
            // Stars.
            tune(3, "yvtqomjhjmoqtvy.t.y.", "m.......h.....m...a."),
            // The last level.
            tune(2, "m.y.t.q.m.y.tqomhmqtyqtyvtqoy...", "a.a.a.a.f.f.f.f.h.h.h.h.a.a.a..."));

    private Tunes() {
    }

    /** @param period ticks until it starts again where it is played over and over */
    private record Tune(int period, List<Note> notes) {
    }

    private static Tune tune(int step, String... voices) {
        List<Note> out = new ArrayList<>();
        for (String voice : voices) {
            for (int i = 0; i < voice.length(); i++) {
                if (voice.charAt(i) != '.') {
                    out.add(new Note(i * step, voice.charAt(i) - 'a'));
                }
            }
        }
        return new Tune(voices[0].length() * step, List.copyOf(out));
    }

    static List<Note> of(int number) {
        return ALL.get(Math.floorMod(number, COUNT)).notes;
    }

    /** What is played at {@code tick} of a tune that starts again at its end. */
    static List<Note> at(int number, long tick) {
        Tune tune = ALL.get(Math.floorMod(number, COUNT));
        long now = tick % tune.period;
        return tune.notes.stream().filter(note -> note.tick() == now).toList();
    }

    /** Ticks from the first note to the last. */
    static int length(int number) {
        return of(number).stream().mapToInt(Note::tick).max().orElse(0);
    }
}
