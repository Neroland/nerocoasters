package za.co.neroland.nerocoasters.client.mesh;

import java.util.ArrayList;
import java.util.List;

import za.co.neroland.nerocoasters.physics.RideForces;
import za.co.neroland.nerocoasters.ride.Hold;
import za.co.neroland.nerocoasters.track.Section;
import za.co.neroland.nerocoasters.track.Spur;
import za.co.neroland.nerocoasters.track.TrackPath;

/**
 * What a ride shows of where its trains are: which way its switches lie, whether its signals are green, and whether its
 * launches are lit. Only looks; the server decides everything. Plain Java.
 */
public final class RideSigns {

    /** How far a switch moves in a tick. */
    private static final double THROW = 1 / 12.0;

    /**
     * A train on the track, in blocks from the first node, whatever the lap.
     *
     * @param back     where its lower end is
     * @param front    where its higher end is
     * @param waiting  whether it stands still until its way is free
     * @param launched whether a launch throws it forward now
     */
    public record Span(double back, double front, boolean waiting, boolean launched) {
    }

    private final TrackPath path;
    /** From the end of each block brake to the end of the next place where a train can wait. */
    private final List<double[]> ahead = new ArrayList<>();
    private final List<double[]> blocks;
    private final List<double[]> launches;
    private final double[] lengths;
    private final boolean[] taken;
    private final boolean[] lit;
    private double[] before;
    private double[] thrown;

    public RideSigns(TrackPath path, RideForces forces) {
        this.path = path;
        this.blocks = TrackProps.pieces(path, Section.BLOCK);
        this.launches = TrackProps.pieces(path, Section.LAUNCH);
        this.taken = new boolean[blocks.size()];
        this.lit = new boolean[launches.size()];
        this.before = new double[path.spurs().size()];
        this.thrown = new double[before.length];
        this.lengths = new double[before.length];
        TrackParts.of(path).switches.forEach(one -> lengths[one.number()] = one.length());
        List<Hold> holds = Hold.of(path, forces);
        for (double[] block : blocks) {
            double best = path.length();
            for (Hold hold : holds) {
                double on = path.onTrack(hold.stop() - block[1]);
                // Its own stop is right before its end.
                if (on > 0.5 && on < path.length() - (block[1] - block[0]) - 0.5) {
                    best = Math.min(best, on + Math.max(0, hold.to() - hold.stop()));
                }
            }
            ahead.add(new double[] {block[1], block[1] + Math.min(best, path.length() - (block[1] - block[0]))});
        }
    }

    /** One tick later, with every train that is on the ride. */
    public void tick(List<Span> trains) {
        for (int i = 0; i < taken.length; i++) {
            double[] free = ahead.get(i);
            double[] block = blocks.get(i);
            taken[i] = trains.stream().anyMatch(train -> on(train, free[0], free[1])
                    || train.waiting && on(train, block[0], block[1]));
        }
        for (int i = 0; i < lit.length; i++) {
            double[] launch = launches.get(i);
            lit[i] = trains.stream().anyMatch(train -> train.launched && on(train, launch[0], launch[1]));
        }
        before = thrown;
        thrown = before.clone();
        for (int i = 0; i < thrown.length; i++) {
            Spur spur = path.spurs().get(i);
            double most = spur.leave() - spur.enter() + lengths[i];
            boolean on = trains.stream().anyMatch(train -> path.onTrack(train.back - spur.enter()) < most);
            thrown[i] = Math.max(0, Math.min(1, thrown[i] + (on ? THROW : -THROW)));
        }
    }

    /** Whether a train is anywhere between two distances. */
    private boolean on(Span train, double from, double to) {
        if (!path.closed()) {
            return train.front > from && train.back < to;
        }
        return path.onTrack(train.back - from) < to - from || path.onTrack(from - train.back) < train.front - train.back;
    }

    /** Which way the switch of a spur lies: 0 from the way in, 1 to the way on. */
    public double thrown(int spur, double partial) {
        double at = before[spur] + (thrown[spur] - before[spur]) * partial;
        return at * at * (3 - 2 * at);
    }

    /** Whether the track after a block brake is free, counted as its signal is. */
    public boolean free(int block) {
        return !taken[block];
    }

    /** Whether the launch that runs through this stretch throws a train now. */
    public boolean launching(TrackModel.Stretch stretch) {
        for (int i = 0; i < lit.length; i++) {
            if (lit[i] && stretch.meets(launches.get(i)[0], launches.get(i)[1])) {
                return true;
            }
        }
        return false;
    }
}
