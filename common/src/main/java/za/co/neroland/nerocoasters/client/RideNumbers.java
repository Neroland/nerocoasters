package za.co.neroland.nerocoasters.client;

import java.util.Locale;

import org.jetbrains.annotations.Nullable;

import za.co.neroland.nerocoasters.flat.FlatPlaces;
import za.co.neroland.nerocoasters.physics.Force;
import za.co.neroland.nerocoasters.physics.RideForces;
import za.co.neroland.nerocoasters.track.TrackPath;

/** What the panel of a rider shows: worked out once a tick from the track and the speed. Plain Java. */
public final class RideNumbers {

    /** Below this many G a rider floats in their seat; a test run counts the same. */
    static final double FLOATS = 0.15;
    /** Slower than this nobody floats, in blocks a second. */
    private static final double SLOW = 4;
    /** How much of a new reading goes into the one that is shown, so that the digits can be read. */
    private static final double EASE = 0.3;

    private @Nullable TrackPath track;
    private double lowest;
    private boolean begun;
    private double speed;
    private double force = 1;
    private double height;
    private int floated;

    /** One tick at {@code s} of the track. */
    void tick(TrackPath path, double s, double blocksASecond, double gravity) {
        if (path != track) {
            track = path;
            lowest = Double.MAX_VALUE;
            for (int i = 0; i < path.size(); i++) {
                lowest = Math.min(lowest, path.localOf(i).y());
            }
        }
        read(Force.at(path, s, blocksASecond, gravity).seat(), blocksASecond, path.local(s).y() - lowest);
    }

    /**
     * One tick of a ride without a track.
     *
     * @param s    seconds into its program
     * @param rate how much of its own speed it moves with, from 0 to 1
     */
    void tick(FlatPlaces places, double s, int seat, double rate, double gravity) {
        double still = gravity / RideForces.EARTH * places.up(s).y();
        // Half as fast is a quarter of the push.
        read(still + (places.press(s, seat, gravity) - still) * rate * rate, places.speed(s, seat) * rate,
                places.hip(s, seat).y() - places.program().flat().base().y());
    }

    private void read(double now, double blocksASecond, double up) {
        if (now < FLOATS && blocksASecond > SLOW) {
            floated++;
        }
        double share = begun ? EASE : 1;
        begun = true;
        speed += (blocksASecond - speed) * share;
        force += (now - force) * share;
        height = up;
    }

    double speed() {
        return speed;
    }

    double force() {
        return force;
    }

    /** Blocks above the lowest track of the ride, or above the ground of one without a track. */
    double height() {
        return height;
    }

    /** Seconds of floating since the rider sat down. */
    double airtime() {
        return floated / 20.0;
    }

    /** One digit after the point, and never a nought with a minus. */
    public static String digits(double value) {
        String text = String.format(Locale.ROOT, "%.1f", value);
        return text.equals("-0.0") ? "0.0" : text;
    }

    /** How much wider the view is at a speed: nothing up to a gentle ride, most at a fast one. */
    static float wider(double blocksASecond) {
        double share = Math.max(0, Math.min(1, (blocksASecond - 8) / 24));
        return (float) (1 + 0.12 * share);
    }
}
