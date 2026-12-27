package za.co.neroland.nerocoasters.client;

import za.co.neroland.nerocoasters.physics.RideForces;
import za.co.neroland.nerocoasters.physics.TestRun;
import za.co.neroland.nerocoasters.physics.TrainMotion;
import za.co.neroland.nerocoasters.track.Mover;
import za.co.neroland.nerocoasters.track.Section;
import za.co.neroland.nerocoasters.track.TrackPath;
import za.co.neroland.nerocoasters.track.Vec;

/**
 * An empty train sent once round a plan, with the physics of a real one. It waits at holding brakes, rides the pieces of
 * track that move and turns back in spurs.
 */
final class GhostRun {

    private static final int LONGEST = 20 * 60 * 5;
    /** Ticks a train may stand before the run is over. */
    private static final int PATIENCE = 50;
    /** Ticks a train still stands on a piece of track once that has moved. */
    private static final int SETTLE = 8;

    private final TrackPath path;
    private final RideForces forces;
    private final TrainMotion train;
    private final double start;
    /** Where it always stops on the way, see {@link TestRun#stops}. */
    private final double[] stops;
    private double stopAt;
    /** Ticks it still waits where it stands. */
    private int waits;
    /** The piece of track that moves with it, or -1, and how many ticks each has moved for. */
    private int riding = -1;
    private final int[] moved;
    private final int[] movedBefore;
    private double before;
    private int ticks;
    private int stood;
    private boolean over;

    GhostRun(TrackPath path, RideForces forces) {
        this.path = path;
        this.forces = forces;
        this.start = start(path, forces);
        this.train = new TrainMotion(start, 0);
        this.before = start;
        this.stops = TestRun.stops(path, forces);
        this.stopAt = TestRun.after(stops, path.length(), start);
        this.moved = new int[path.movers().size()];
        this.movedBefore = new int[moved.length];
    }

    /** With the train in the middle of the first station; without one its last car stands on the first node. */
    static double start(TrackPath path, RideForces forces) {
        int from = 0;
        while (from < path.size() && path.sectionOf(from) != Section.STATION) {
            from++;
        }
        if (from == path.size()) {
            return forces.reach();
        }
        int to = from;
        while (to < path.size() && path.sectionOf(to) == Section.STATION) {
            to++;
        }
        double middle = (from + to) / 2.0 * path.step() + forces.reach() / 2;
        return path.closed() ? middle : Math.max(middle, forces.reach());
    }

    void tick() {
        if (over) {
            return;
        }
        ticks++;
        before = train.distance;
        move();
        if (waits > 0) {
            waits--;
            return;
        }
        int turns = train.turns;
        train.tick(path, forces, true, stopAt);
        if (train.turns != turns) {
            before = train.mirror - before;
        }
        if (train.speed == 0 && Math.abs(train.distance - stopAt) < 0.05) {
            halt();
            return;
        }
        stood = Math.abs(train.speed) < 0.3 ? stood + 1 : 0;
        boolean round = path.closed() && train.distance >= start + path.length();
        boolean off = !path.closed()
                && (train.distance >= path.length() - 0.1 || train.distance < forces.reach() - 0.1 && train.speed < 0);
        over = round || off || stood > PATIENCE || ticks > LONGEST;
    }

    /** It came to rest where every train does: wait there, or ride the piece of track it stands on. */
    private void halt() {
        double at = path.onTrack(train.distance);
        double middle = path.onTrack(train.distance - forces.reach() / 2);
        riding = -1;
        for (int i = 0; i < moved.length; i++) {
            Mover mover = path.movers().get(i);
            if (mover.kind().cuts() && mover.holds(middle)) {
                riding = i;
            }
        }
        waits = riding < 0 ? 20 * path.settingAt(at) : path.movers().get(riding).ticks() + SETTLE;
        stood = 0;
        stopAt = TestRun.after(stops, path.length(), train.distance);
    }

    /** Moves the piece under the train on, and every other one back. */
    private void move() {
        if (riding >= 0 && waits == 0) {
            Mover mover = path.movers().get(riding);
            double tail = path.onTrack(train.distance - forces.reach());
            if (!mover.holds(path.onTrack(train.distance)) && !mover.holds(tail)) {
                riding = -1;
            }
        }
        for (int i = 0; i < moved.length; i++) {
            movedBefore[i] = moved[i];
            moved[i] = i == riding ? Math.min(path.movers().get(i).ticks(), moved[i] + 1) : Math.max(0, moved[i] - 1);
        }
    }

    boolean over() {
        return over;
    }

    int cars() {
        return forces.cars();
    }

    /** Where the middle of a car is along the track. */
    double car(int index, float partial) {
        return before + (train.distance - before) * partial
                - (train.reversed() ? forces.cars() - 1 - index : index) * forces.spacing();
    }

    /** How far one of {@link TrackPath#movers()} has moved, from 0 to 1. */
    double phase(int mover, float partial) {
        double time = movedBefore[mover] + (moved[mover] - movedBefore[mover]) * partial;
        Mover piece = path.movers().get(mover);
        return piece.phase(time / piece.ticks());
    }

    /** Where a place on the track is now, from the path's origin: a piece that moves takes it along. */
    Vec position(double s, float partial) {
        int mover = under(s);
        return mover < 0 ? path.position(s) : path.movers().get(mover).place(path.position(s), phase(mover, partial));
    }

    /** The way the track runs there now. */
    Vec direction(double s, float partial) {
        int mover = under(s);
        return mover < 0 ? path.direction(s) : path.movers().get(mover).turn(path.direction(s), phase(mover, partial));
    }

    private int under(double s) {
        return riding >= 0 && path.movers().get(riding).holds(path.onTrack(s)) ? riding : -1;
    }

    double distance() {
        return train.distance;
    }
}
