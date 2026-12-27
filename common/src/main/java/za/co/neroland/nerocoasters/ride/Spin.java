package za.co.neroland.nerocoasters.ride;

import za.co.neroland.nerocoasters.track.Section;
import za.co.neroland.nerocoasters.track.TrackPath;

/**
 * How a spinning car has turned at each place of the track. It depends on the track alone, so both sides work out the
 * same turn and nothing is sent. A tub wants to keep looking where it looked while the track turns away under it, and
 * is slowly brought back; in a station, on moving track and at the end of a spur it stands straight. Plain Java.
 */
public final class Spin {

    /** Of a ride whose cars do not turn. */
    public static final Spin NONE = new Spin(null, new float[0]);
    /** The most degrees a car is ever turned. */
    public static final double MOST = 360;
    /** How strongly a turn of the track is felt. */
    private static final double SWING = 1.5;
    /** Blocks over which a tub starts to turn, and over which it is brought back. */
    private static final double EASE = 4;
    private static final double BACK = 14;
    /** Blocks before a station over which a tub is put straight. */
    private static final double STRAIGHTEN = 24;

    private final TrackPath track;
    /** Degrees at every sample of the track. */
    private final float[] degrees;

    private Spin(TrackPath track, float[] degrees) {
        this.track = track;
        this.degrees = degrees;
    }

    public static Spin of(TrackPath track, Family family) {
        return family.spins() ? new Spin(track, turns(track)) : NONE;
    }

    /** Where a tub stands straight: riders get in there, or the track or the train turns round. */
    private static boolean held(Section section) {
        return section == Section.STATION || section == Section.SPUR || section.moves();
    }

    private static float[] turns(TrackPath track) {
        int size = track.size();
        double step = track.step();
        double[] turn = new double[size];
        double rate = 0;
        double now = 0;
        // On a circuit the first rounds only find out how a car comes over the seam.
        int rounds = track.closed() ? 1 + (int) Math.ceil(12 * BACK / track.length()) : 1;
        for (int k = 0; k < rounds * size; k++) {
            int i = k % size;
            if (held(track.sectionOf(i))) {
                rate = 0;
                now = 0;
            }
            turn[i] = now;
            double heading = track.heading((i + 1) * step) - track.heading(i * step);
            rate += (heading - rate) * step / EASE;
            now += SWING * rate - now * step / BACK;
        }
        float[] out = new float[size];
        double left = Double.MAX_VALUE;
        for (int k = (track.closed() ? 2 : 1) * size - 1; k >= 0; k--) {
            int i = k % size;
            left = held(track.sectionOf(i)) ? 0 : left + step;
            double part = Math.min(1, left / STRAIGHTEN);
            out[i] = (float) (MOST * Math.tanh(turn[i] / MOST) * part * part * (3 - 2 * part));
        }
        return out;
    }

    /** Degrees a car has turned to its left at {@code s}, relative to the track. */
    public double at(double s) {
        if (degrees.length == 0) {
            return 0;
        }
        double f = track.onTrack(s) / track.step();
        int i = Math.min(degrees.length - 1, (int) f);
        int j = i + 1 < degrees.length ? i + 1 : track.closed() ? 0 : i;
        double t = f - i;
        return degrees[i] * (1 - t) + degrees[j] * t;
    }
}
