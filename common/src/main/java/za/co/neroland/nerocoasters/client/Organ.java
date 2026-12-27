package za.co.neroland.nerocoasters.client;

import java.util.ArrayList;
import java.util.List;

/**
 * The tune of the Carousel, a waltz written for NeroCoasters: the melody over a bass note and two chords in every bar.
 * It is played on the clock of the ride, so it slows down with it. Plain Java.
 */
final class Organ {

    /** Steps in a second: half a beat each. */
    static final double PACE = 20 / 3.0;
    private static final int BAR = 6;
    // One letter is one step: a is key 0, y is key 24, a dot is a rest.
    private static final String[] MELODY = {
        "n.r.u.", "u.r.u.", "w.u.s.", "r...n.", "p.r.s.", "r.n.r.", "p.m.p.", "i.....",
        "n.r.u.", "u.wyu.", "w.s.w.", "u...r.", "s.p.m.", "n.r.n.", "p.mpm.", "n.....",
        "r.r.n.", "r.p.n.", "p.p.s.", "s.r.p.", "u.u.s.", "s.r.p.", "r.u.r.", "p...u.",
        "n.r.u.", "u.wyu.", "w.s.w.", "u...r.", "s.p.m.", "n.r.n.", "p.mpm.", "n....."};
    private static final String CHORDS = "GGCGDGDD" + "GGCGDGDG" + "EEAADDGD" + "GGCGDGDG";
    static final int STEPS = MELODY.length * BAR;

    /**
     * One pipe.
     *
     * @param key  0 to 24 as on a note block, two octaves from F sharp
     * @param bass whether a deep one plays it
     */
    record Pipe(int key, boolean bass, float volume) {

        float pitch() {
            return (float) Math.pow(2, (key - 12) / 12.0);
        }
    }

    private Organ() {
    }

    /** The step that is played {@code seconds} into the ride. */
    static int step(double seconds) {
        return (int) Math.floor(seconds * PACE);
    }

    /** What begins at {@code step}; the tune starts over again and again. */
    static List<Pipe> at(int step) {
        int now = Math.floorMod(step, STEPS);
        int bar = now / BAR;
        int beat = now % BAR;
        List<Pipe> out = new ArrayList<>();
        char note = MELODY[bar].charAt(beat);
        if (note != '.') {
            out.add(new Pipe(note - 'a', false, 1));
        }
        char chord = CHORDS.charAt(bar);
        if (beat == 0) {
            out.add(new Pipe(bass(chord), true, 0.9F));
        } else if (beat % 2 == 0) {
            for (int key : keys(chord)) {
                out.add(new Pipe(key, false, 0.4F));
            }
        }
        return out;
    }

    private static int bass(char chord) {
        return switch (chord) {
            case 'G' -> 13;
            case 'C' -> 18;
            case 'D' -> 8;
            case 'E' -> 10;
            default -> 15;
        };
    }

    private static int[] keys(char chord) {
        return switch (chord) {
            case 'G' -> new int[] {5, 8};
            case 'C' -> new int[] {6, 10};
            case 'D' -> new int[] {3, 12};
            case 'E' -> new int[] {5, 13};
            default -> new int[] {6, 10};
        };
    }
}
