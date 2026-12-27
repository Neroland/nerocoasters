package za.co.neroland.nerocoasters.music;

import java.util.Locale;

/**
 * The voices of a song, called and tuned as NeroNotes does. The order is saved: at most eight fit, so {@link #OTHER} stays
 * the last one and stands for every voice that is not known here. Plain Java.
 */
public enum Voice {

    VOID_BASS(24, 48, 0),
    GRAV_PAD(36, 72, 4),
    REACTOR_DRONE(24, 60, 0),
    PULSE_LEAD(60, 96, 7),
    CRYSTAL_PLUCK(66, 102, 6),
    PLASMA_KICK(24, 60, 0),
    NEBULA_TEXTURE(48, 90, 4),
    OTHER(0, 127, 7);

    private static final String NAMESPACE = "neronotes:";
    private static final Voice[] ALL = values();
    /** The key a note block sounds at its own pitch, F sharp. */
    private static final int F_SHARP = 66;

    private final int low;
    private final int high;
    private final int stand;

    /**
     * @param low   the lowest key it plays, as in NeroNotes; @param high the highest
     * @param stand the number of the tune whose sound stands in for it without NeroNotes
     */
    Voice(int low, int high, int stand) {
        this.low = low;
        this.high = high;
        this.stand = stand;
    }

    static Voice byNumber(int number) {
        return ALL[number & 7];
    }

    /** The voice with an id such as {@code neronotes:void_bass}. */
    static Voice byId(String id) {
        for (Voice voice : ALL) {
            if (voice != OTHER && id.equals(NAMESPACE + voice.path())) {
                return voice;
            }
        }
        return OTHER;
    }

    private String path() {
        return name().toLowerCase(Locale.ROOT);
    }

    /** The id of its sound in NeroNotes; an unknown voice borrows the lead's. */
    public String sound() {
        return NAMESPACE + "voice." + (this == OTHER ? PULSE_LEAD : this).path();
    }

    /** How fast NeroNotes' sound is played for {@code key}. */
    public float pitch(int key) {
        return speed(Math.max(low, Math.min(high, key)) - (low + high) / 2.0);
    }

    /** The number of the tune whose sound stands in for it. */
    public int stand() {
        return stand;
    }

    /** How fast the sound that stands in is played for {@code key}, moved by octaves until it can be played. */
    public float standPitch(int key) {
        int off = key - F_SHARP;
        while (off > 12) {
            off -= 12;
        }
        while (off < -12) {
            off += 12;
        }
        return speed(off);
    }

    private static float speed(double semitones) {
        return (float) Math.max(0.5, Math.min(2, Math.pow(2, semitones / 12)));
    }
}
