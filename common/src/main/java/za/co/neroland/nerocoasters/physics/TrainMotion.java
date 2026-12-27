package za.co.neroland.nerocoasters.physics;

import za.co.neroland.nerocoasters.track.Section;
import za.co.neroland.nerocoasters.track.Spur;
import za.co.neroland.nerocoasters.track.TrackPath;

/**
 * One train as a few numbers: how far along the track the middle of the car in front is, and how fast it goes. The server
 * and every client step it with the same sums, so a train never stutters between two updates.
 */
public final class TrainMotion {

    /** Seconds in one step; two make a game tick. */
    public static final double STEP = 1.0 / 40;
    private static final double GENTLE_STOP = 1.6;
    /** How hard a block brake, a lift and every brake in need slow a train, in blocks a second per second. */
    private static final double BLOCK_STOP = 7;
    private static final double LIFT_STOP = 3;
    private static final double HARD = 16;
    /** What a lift, a launch and drive wheels push with when the whole train is on them. */
    private static final double LIFTING = 12;
    private static final double LAUNCHING = 14;
    private static final double BOOSTING = 8;
    /** The buffer at the end of a spur stops the first car this far before it. */
    public static final double BUFFER = 1;

    /** Blocks from the first node, counting on over every lap. */
    public double distance;
    /** Blocks a second; below 0 the train rolls back. */
    public double speed;
    /** How often it turned back at the end of a spur. A rider's heading is the track's plus half a turn for each. */
    public int turns;
    /** Where it turned back last: {@link #distance} before and after that add up to this. */
    public double mirror;

    public TrainMotion(double distance, double speed) {
        this(distance, speed, 0);
    }

    public TrainMotion(double distance, double speed, int turns) {
        this.distance = distance;
        this.speed = speed;
        this.turns = turns;
    }

    public TrainMotion copy() {
        TrainMotion copy = new TrainMotion(distance, speed, turns);
        copy.mirror = mirror;
        return copy;
    }

    /** Whether its last car is in front. */
    public boolean reversed() {
        return (turns & 1) != 0;
    }

    /** Where the middle of a car is along the track; car 0 is the first one of a train that was not turned round. */
    public double car(int index, RideForces ride) {
        return distance - (reversed() ? ride.cars() - 1 - index : index) * ride.spacing();
    }

    /** One game tick. See {@link #step}. */
    public void tick(TrackPath track, RideForces ride, boolean powered, double stopAt) {
        step(track, ride, powered, stopAt);
        step(track, ride, powered, stopAt);
    }

    /**
     * One step of {@link #STEP} seconds.
     *
     * @param powered whether the ride has power; without it everything that drives or brakes a train holds it
     * @param stopAt  where the train comes to rest next, as a {@link #distance}; NaN to drive on through
     */
    public void step(TrackPath track, RideForces ride, boolean powered, double stopAt) {
        double slope = 0;
        int driven = 0;
        int brake = 0;
        int block = 0;
        int launch = 0;
        int booster = 0;
        boolean slow = false;
        boolean lift = false;
        double brakeTo = ride.brakeSpeed();
        double launchTo = 0;
        double boostTo = 0;
        double liftTo = 0;
        for (int c = 0; c < ride.cars(); c++) {
            double at = distance - c * ride.spacing();
            slope += track.climb(at);
            Section kind = track.sectionAt(at);
            if (!kind.powered()) {
                continue;
            }
            driven++;
            int set = kind.adjustable() ? track.settingAt(at) : 0;
            switch (kind) {
                case LIFT -> {
                    lift = true;
                    liftTo = Math.max(liftTo, ride.liftSpeed());
                }
                case CABLE -> {
                    lift = true;
                    liftTo = Math.max(liftTo, set);
                }
                case BRAKE -> {
                    brake++;
                    brakeTo = set == 0 ? ride.brakeSpeed() : set;
                }
                case LAUNCH -> {
                    launch++;
                    launchTo = Math.max(launchTo, set);
                }
                case BOOSTER -> {
                    booster++;
                    boostTo = Math.max(boostTo, set);
                }
                case BLOCK, PAUSE -> block++;
                default -> slow = true;
            }
        }
        if (!powered && driven > 0) {
            // Every drive and brake fails safe: the train slows, stops and is held.
            speed -= Math.signum(speed) * Math.min(Math.abs(speed), Math.max(Math.abs(speed) * 2.5, 2) * STEP);
            move(track, ride);
            return;
        }
        double g = ride.gravity();
        double share = 1.0 / ride.cars();
        double a = -g * slope * share - Math.signum(speed) * (ride.rolling() * g + ride.drag() * speed * speed);
        if (lift && speed < liftTo) {
            a = Math.max(a, Math.min(LIFTING, (liftTo - speed) * 3));
        }
        if (launch > 0 && speed < launchTo) {
            a = Math.max(a, Math.min(a + LAUNCHING * launch * share, (launchTo - speed) * 6));
        }
        if (booster > 0 && speed < boostTo) {
            a = Math.max(a, Math.min(a + BOOSTING * booster * share, (boostTo - speed) * 3));
        }
        if (brake > 0) {
            double over = speed - brakeTo;
            a = over > 0 ? a - Math.min(9, over * 3) * brake * share : -over * 2;
        }
        double left = Double.isNaN(stopAt) ? Double.MAX_VALUE : stopAt - distance;
        if (left <= 0.01 && (lift || block > 0 || slow)) {
            if (Math.abs(speed) <= 1.5) {
                if (left > -0.5) {
                    distance = stopAt;
                }
                speed = 0;
            } else {
                // Too fast to stop in time: brake as hard as it goes.
                speed -= Math.signum(speed) * HARD * STEP;
                move(track, ride);
            }
            return;
        }
        if (slow && !lift) {
            double want = Math.min(ride.crawl(), coming(GENTLE_STOP, left));
            a = Math.max(-Math.max(6, speed * 1.5), Math.min(3, (want - speed) * 6));
        } else if (block > 0) {
            double want = coming(BLOCK_STOP, left);
            if (speed > want) {
                a = Math.min(a, Math.max(-HARD, (want - speed) * 12 - BLOCK_STOP));
            } else if (speed < Math.min(ride.crawl(), want)) {
                // Drive wheels in the brake move a train on that stands or creeps.
                a = Math.max(a, Math.min(4, (Math.min(ride.crawl(), want) - speed) * 6));
            }
        } else if (lift) {
            double want = coming(LIFT_STOP, left);
            if (speed > want) {
                a = Math.max(-HARD, (want - speed) * 12);
            }
        }
        speed += a * STEP;
        move(track, ride);
    }

    /** The speed from which a train can still stop in {@code left} blocks. */
    private static double coming(double braking, double left) {
        return Math.max(0.15, Math.sqrt(2 * braking * left));
    }

    /** Moves on, and turns back at the end of a spur or where the train comes to rest on one. */
    private void move(TrackPath track, RideForces ride) {
        distance += speed * STEP;
        if (track.spurs().isEmpty()) {
            return;
        }
        double at = track.onTrack(distance);
        double tail = at - ride.reach();
        for (Spur spur : track.spurs()) {
            boolean in = tail > spur.enter() && at < spur.end();
            boolean out = tail > spur.end() && at < spur.leave();
            boolean bump = at >= spur.end() - BUFFER && at < spur.end();
            if (bump && speed > 0) {
                speed = 0;
            }
            if (in && (speed < 0 || bump) || out && speed < 0) {
                double before = distance;
                distance += spur.mirrored(tail) - at;
                mirror = before + distance;
                speed = -speed;
                turns += out ? -1 : 1;
                return;
            }
        }
    }

    /** Whether any car stands on a part of the track that catches a train when the power fails. */
    public boolean caught(TrackPath track, RideForces ride) {
        for (int c = 0; c < ride.cars(); c++) {
            if (track.sectionAt(distance - c * ride.spacing()).powered()) {
                return true;
            }
        }
        return false;
    }

    /** Whether any car is in a section of this kind. */
    public boolean touches(TrackPath track, RideForces ride, Section kind) {
        for (int c = 0; c < ride.cars(); c++) {
            if (track.sectionAt(distance - c * ride.spacing()) == kind) {
                return true;
            }
        }
        return false;
    }
}
