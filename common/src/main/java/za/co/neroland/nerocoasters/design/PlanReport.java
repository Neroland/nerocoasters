package za.co.neroland.nerocoasters.design;

import java.util.List;
import java.util.Set;

import org.jspecify.annotations.Nullable;

import za.co.neroland.nerocoasters.physics.Rating;
import za.co.neroland.nerocoasters.physics.TestRun;
import za.co.neroland.nerocoasters.track.Cell;
import za.co.neroland.nerocoasters.track.TrackPath;

/**
 * Everything the Ride Designer tells about a plan, worked out from the plan alone. Plain Java, so it runs in the
 * background; what the world is in the way of is found separately.
 *
 * @param path       the leaned track; null with fewer than two nodes
 * @param lean       as {@code RideTrack.lean()}
 * @param track      the blocks of track, without the nodes' own
 * @param run        an empty train's trip: all the way round, or on an open plan from the station as far as it goes;
 *                   null without a station
 * @param rating     of a ride that can be ridden, else {@link Rating#NONE}
 * @param seat       how hard riders are pressed into the seat, one value a block, in tenths of their weight; blocks the
 *                   train did not reach have {@link #UNREACHED}; empty without a run
 * @param endSpeed   the speed the train reaches the end of an open plan with, in blocks a second
 * @param height     from the lowest to the highest point of the track, in blocks
 * @param problems   heaviest first
 */
public record PlanReport(@Nullable TrackPath path, short[] lean, Set<Cell> track, @Nullable TestRun run, Rating rating,
        short[] seat, double endSpeed, double height, List<Found> problems) {

    public static final short UNREACHED = Short.MIN_VALUE;

    /**
     * A problem and where it is.
     *
     * @param at    in blocks from the first node
     * @param value how bad it is, where that is a number
     */
    public record Found(Problem problem, double at, double value) {
    }

    /** @param gravity the share of Earth's gravity */
    public static PlanReport of(RidePlan plan, double gravity) {
        throw new UnsupportedOperationException();
    }

    /** Whether a train comes round and riders may be let on. */
    public boolean rideable() {
        return run != null && run.finished() && path != null && path.closed();
    }

    @Override
    public boolean equals(Object o) {
        return this == o;
    }

    @Override
    public int hashCode() {
        return System.identityHashCode(this);
    }

    @Override
    public String toString() {
        return "PlanReport[" + problems.size() + " problems]";
    }
}
