package za.co.neroland.nerocoasters.client;

import org.jetbrains.annotations.Nullable;

import za.co.neroland.nerocoasters.network.RidePayloads.Run;
import za.co.neroland.nerocoasters.physics.RideForces;
import za.co.neroland.nerocoasters.physics.TrainMotion;
import za.co.neroland.nerocoasters.ride.CarPlaces;
import za.co.neroland.nerocoasters.ride.TrainState;
import za.co.neroland.nerocoasters.track.Section;
import za.co.neroland.nerocoasters.track.TrackPath;

/**
 * One train as this client knows it. Between two messages of the server it runs with the same sums as the server's; what
 * a message corrects is eased out.
 */
public final class ClientTrain {

    /** A correction smaller than this many blocks, and this many seconds of travel, is eased out. */
    private static final double SNAP = 4;
    private static final double SNAP_SECONDS = 0.5;
    private static final double EASE = 0.8;
    /** A clock that is off by no more ticks than this runs on, or its music would stumble. */
    private static final int CLOCK_SNAP = 5;

    private final int number;
    private Run last;
    private final TrainMotion motion = new TrainMotion(0, 0);
    /** Whole laps between the server's count and this one's, in blocks. */
    private double laps;
    /** How far the train is shown from where it should be. */
    private double ease;
    /** Ticks since it left a station, see {@link Run#out()}. */
    private int clock;
    private double before;
    private double now;
    private double barsBefore;
    private double bars;
    private boolean lifting;
    private boolean cabled;
    private boolean boosted;
    private boolean launching;
    private boolean braking;
    private boolean blocked;
    private RideForces forces;
    private @Nullable CarPlaces placesBefore;
    private @Nullable CarPlaces places;

    ClientTrain(Run run, RideForces forces) {
        this.number = run.number();
        this.last = run;
        this.forces = forces;
        this.clock = run.out();
        snap(run);
        bars = run.state().locked() ? 1 : 0;
        barsBefore = bars;
    }

    /** On another track, or in another place: from here on as the server says. */
    void snap(Run run) {
        laps = 0;
        ease = 0;
        motion.distance = run.distance();
        motion.speed = run.speed();
        motion.turns = run.turns();
        now = motion.distance;
        before = now;
    }

    /** The track it runs on is another one. */
    void moved(RideForces next) {
        forces = next;
        placesBefore = null;
        places = null;
        snap(last);
    }

    void take(Run next, @Nullable TrackPath path) {
        last = next;
        if (Math.abs(next.out() - clock) > CLOCK_SNAP) {
            clock = next.out();
        }
        // The server may count from another lap; the nearest one is meant.
        double lap = path != null && path.closed()
                ? Math.round((now - next.distance()) / path.length()) * path.length() : 0;
        double at = next.distance() + lap;
        double error = now - at;
        if ((next.turns() & 1) != (motion.turns & 1) || Math.abs(error) > SNAP + Math.abs(next.speed()) * SNAP_SECONDS) {
            snap(next);
            return;
        }
        laps = lap;
        motion.distance = at;
        motion.speed = next.speed();
        motion.turns = next.turns();
        ease = error;
    }

    /** One client tick. */
    void tick(TrackPath path, boolean powered, CarPlaces rest, double[] phases) {
        before = now;
        barsBefore = bars;
        boolean moving = switch (last.state()) {
            case RUNNING, NO_POWER, STALLED -> true;
            default -> false;
        };
        clock += under() ? 1 : 0;
        if (moving) {
            int turns = motion.turns;
            motion.tick(path, forces, powered, last.stopAt() + laps);
            if (motion.turns != turns) {
                // Every car stays where it is, but the track is counted the other way from here.
                before = motion.mirror - before;
                ease = -ease;
            }
        }
        ease = Math.abs(ease) < 0.002 ? 0 : ease * EASE;
        now = motion.distance + ease;
        double want = last.state().locked() ? 1 : 0;
        bars += Math.max(-0.08, Math.min(0.08, want - bars));
        boolean driven = moving && powered;
        cabled = driven && motion.touches(path, forces, Section.CABLE);
        lifting = cabled || driven && motion.touches(path, forces, Section.LIFT);
        boosted = driven && motion.touches(path, forces, Section.BOOSTER);
        launching = driven && motion.touches(path, forces, Section.LAUNCH);
        blocked = moving && motion.touches(path, forces, Section.BLOCK);
        braking = moving && motion.speed > forces.brakeSpeed() + 0.5
                && (blocked || motion.touches(path, forces, Section.BRAKE));
        CarPlaces next = rest.posed(phases, motion.turns);
        placesBefore = places == null || places.track() != path ? next : places;
        places = next;
    }

    public int number() {
        return number;
    }

    TrainState state() {
        return last.state();
    }

    /** Whether it is on its way, also where it waits. */
    boolean under() {
        return last.state() != TrainState.NONE && last.state() != TrainState.BOARDING && last.state() != TrainState.STOPPED
                && last.state() != TrainState.STORED;
    }

    int clock() {
        return clock;
    }

    int cars() {
        return forces.cars();
    }

    /** Where its cars are after this tick, with the moving track under them; null until it was on a track. */
    @Nullable CarPlaces places() {
        return places;
    }

    @Nullable CarPlaces places(float partial) {
        return places == null || placesBefore == null ? places : places.between(placesBefore, partial);
    }

    private double offset(int index) {
        return (motion.reversed() ? forces.cars() - 1 - index : index) * forces.spacing();
    }

    /** Where the middle of a car is along the track, after this tick. */
    double car(int index) {
        return now - offset(index);
    }

    /** The same a tick ago, counted as it is now. */
    double carBefore(int index) {
        return before - offset(index);
    }

    double car(int index, float partial) {
        return before + (now - before) * partial - offset(index);
    }

    /** 1 when the lap bars are down, 0 when they are up. */
    double bars(float partial) {
        return barsBefore + (bars - barsBefore) * partial;
    }

    /** Its speed as it is seen, in blocks a second. */
    double speed() {
        return Math.abs(now - before) * 20;
    }

    /** Whether a chain or a cable pulls it. */
    boolean lifting() {
        return lifting;
    }

    /** Whether it is a cable that pulls it. */
    boolean cabled() {
        return cabled;
    }

    /** Whether the wheels of a booster drive it. */
    boolean boosted() {
        return boosted;
    }

    boolean launching() {
        return launching;
    }

    boolean braking() {
        return braking;
    }

    /** Whether it rolls through a block brake. */
    boolean blocked() {
        return blocked;
    }
}
