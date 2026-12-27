package za.co.neroland.nerocoasters.ride;

import za.co.neroland.nerocoasters.track.TrackPath;
import za.co.neroland.nerocoasters.track.Vec;

/** Where things on a car are, on both sides: two rows of two seats, turned with the track. Plain Java. */
public final class CarPlaces {

    public static final int SEATS = 4;
    /** A sitting player's hips above the track's centre line. */
    public static final double HIP = 0.62;
    /** A player's hips above the point Minecraft calls their position, while they ride. */
    public static final double HIP_ABOVE_FEET = 0.6;
    private static final double ASIDE = 0.42;
    private static final double[] ALONG = {0.45, -0.75};

    private CarPlaces() {
    }

    /** How far in front of a car's middle the hips of a row are; row 0 is the front one. */
    public static double along(int row) {
        return ALONG[row];
    }

    /** The hips of whoever sits in {@code seat} (0 and 1 in front) of a car at {@code s}. */
    public static Vec hip(TrackPath track, double s, int seat) {
        Vec along = track.direction(s);
        Vec up = track.up(s);
        // Up cross along points to a rider's left.
        Vec left = up.cross(along);
        int row = Math.min(1, Math.max(0, seat / 2));
        return track.position(s).plus(up.times(HIP)).plus(along.times(ALONG[row]))
                .plus(left.times(seat % 2 == 0 ? ASIDE : -ASIDE));
    }
}
