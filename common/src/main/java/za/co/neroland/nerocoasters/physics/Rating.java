package za.co.neroland.nerocoasters.physics;

import za.co.neroland.nerocoasters.track.TrackPath;

/**
 * How a ride feels, each from 0 to 10.
 *
 * @param excitement what it is worth to a rider
 * @param intensity  how hard it presses and throws
 * @param nausea     how sick it makes
 */
public record Rating(double excitement, double intensity, double nausea) {

    public static final Rating NONE = new Rating(0, 0, 0);

    /** Rates {@code track} from the run of an empty train; {@code kinds} is how many different parts it has. */
    public static Rating of(TrackPath track, TestRun run, int kinds) {
        throw new UnsupportedOperationException();
    }
}
