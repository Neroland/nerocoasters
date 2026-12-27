package za.co.neroland.nerocoasters.physics;

import za.co.neroland.nerocoasters.track.Section;
import za.co.neroland.nerocoasters.track.TrackPath;

/**
 * One train as two numbers: how far along the track the middle of its first car is, and how fast it goes. The server
 * and every client step it with the same sums, so a train never stutters between two updates.
 */
public final class TrainMotion {

    /** Seconds in one step; two make a game tick. */
    public static final double STEP = 1.0 / 40;
    private static final double GENTLE_STOP = 1.6;

    /** Blocks from the first node, counting on over every lap. */
    public double distance;
    /** Blocks a second; below 0 the train rolls back. */
    public double speed;

    public TrainMotion(double distance, double speed) {
        this.distance = distance;
        this.speed = speed;
    }

    public TrainMotion copy() {
        return new TrainMotion(distance, speed);
    }

    /** One game tick. See {@link #step}. */
    public void tick(TrackPath track, RideForces ride, boolean powered, double stopAt) {
        step(track, ride, powered, stopAt);
        step(track, ride, powered, stopAt);
    }

    /**
     * One step of {@link #STEP} seconds.
     *
     * @param powered whether the ride has power; without it every lift, brake and station holds the train
     * @param stopAt  where a train in the station comes to rest, as a {@link #distance}; NaN to drive on through
     */
    public void step(TrackPath track, RideForces ride, boolean powered, double stopAt) {
        double slope = 0;
        int lift = 0;
        int brake = 0;
        int station = 0;
        for (int c = 0; c < ride.cars(); c++) {
            double at = distance - c * ride.spacing();
            slope += track.climb(at);
            switch (track.sectionAt(at)) {
                case LIFT -> lift++;
                case BRAKE -> brake++;
                case STATION -> station++;
                default -> { }
            }
        }
        double g = ride.gravity();
        double share = 1.0 / ride.cars();
        if (!powered && lift + brake + station > 0) {
            // Every drive and brake fails safe: the train slows, stops and is held.
            speed -= Math.signum(speed) * Math.min(Math.abs(speed), Math.max(Math.abs(speed) * 2.5, 2) * STEP);
            distance += speed * STEP;
            return;
        }
        double a = -g * slope * share - Math.signum(speed) * (RideForces.ROLLING * g + RideForces.DRAG * speed * speed);
        if (lift > 0 && speed < ride.liftSpeed()) {
            a = Math.max(a, (ride.liftSpeed() - speed) * 3);
        }
        if (brake > 0) {
            double over = speed - ride.brakeSpeed();
            a = over > 0 ? a - Math.min(9, over * 3) * brake * share : -over * 2;
        }
        if (station > 0 && lift == 0) {
            double want = ride.crawl();
            if (!Double.isNaN(stopAt)) {
                double left = stopAt - distance;
                if (left <= 0.01) {
                    if (left > -0.5) {
                        distance = stopAt;
                    }
                    speed = 0;
                    return;
                }
                want = Math.min(want, Math.max(0.15, Math.sqrt(2 * GENTLE_STOP * left)));
            }
            a = Math.max(-Math.max(6, speed * 1.5), Math.min(3, (want - speed) * 6));
        }
        speed += a * STEP;
        distance += speed * STEP;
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
