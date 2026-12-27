package za.co.neroland.nerocoasters.client;

import za.co.neroland.nerocoasters.physics.RideForces;
import za.co.neroland.nerocoasters.physics.TrainMotion;
import za.co.neroland.nerocoasters.track.Section;
import za.co.neroland.nerocoasters.track.TrackPath;

/** An empty train sent once round a plan, with the physics of a real one. */
final class GhostRun {

    private static final int LONGEST = 20 * 60 * 5;
    /** Ticks a train may stand before the run is over. */
    private static final int PATIENCE = 50;

    private final TrackPath path;
    private final RideForces forces;
    private final TrainMotion train;
    private final double start;
    private double before;
    private int ticks;
    private int stood;
    private boolean over;

    GhostRun(TrackPath path, float gravity, int cars) {
        this.path = path;
        this.forces = RideForces.steel(gravity, Math.max(1, cars));
        this.start = start(path, forces);
        this.train = new TrainMotion(start, 0);
        this.before = start;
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
        train.tick(path, forces, true, Double.NaN);
        stood = Math.abs(train.speed) < 0.3 ? stood + 1 : 0;
        boolean round = path.closed() && train.distance >= start + path.length();
        boolean off = !path.closed()
                && (train.distance >= path.length() - 0.1 || train.distance < forces.reach() - 0.1 && train.speed < 0);
        over = round || off || stood > PATIENCE || ticks > LONGEST;
    }

    boolean over() {
        return over;
    }

    int cars() {
        return forces.cars();
    }

    /** Where the middle of a car is along the track. */
    double car(int index, float partial) {
        return before + (train.distance - before) * partial - index * forces.spacing();
    }

    double distance() {
        return train.distance;
    }
}
