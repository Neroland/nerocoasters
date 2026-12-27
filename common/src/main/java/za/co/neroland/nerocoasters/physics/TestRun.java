package za.co.neroland.nerocoasters.physics;

import java.util.Arrays;

import za.co.neroland.nerocoasters.track.Section;
import za.co.neroland.nerocoasters.track.TrackPath;
import za.co.neroland.nerocoasters.track.Vec;

/**
 * An empty train sent once around the track, from the station back to it, or to the end of an open track.
 *
 * @param finished  whether the train came back
 * @param stalledAt where it stopped or rolled back, in blocks from the first node; NaN when it finished
 * @param seconds   how long the run took
 * @param topSpeed  blocks a second
 * @param mostSeat  the hardest press into the seat
 * @param leastSeat the strongest lift out of the seat
 * @param mostSide  the hardest push to a side
 * @param airtime   seconds of near weightlessness
 * @param speeds    the speed the train's middle passed every sample of the track at; empty when it did not finish
 */
public record TestRun(boolean finished, double stalledAt, double seconds, double topSpeed, double mostSeat,
        double leastSeat, double mostSide, double airtime, float[] speeds) {

    /** Below this share of weight a rider floats. */
    private static final double FLOATING = 0.15;
    private static final int LONGEST = 40 * 900;
    private static final int STUCK = 160;

    /** Sends a train from {@code start} once around a closed track, or to the end of an open one. */
    public static TestRun of(TrackPath track, RideForces ride, double start) {
        return go(track, ride, start, new float[track.size()]);
    }

    /**
     * The speed the middle of a train from {@code start} passes every sample of the track at, also when it does not
     * come all the way; 0 where it never was.
     */
    public static float[] reached(TrackPath track, RideForces ride, double start) {
        float[] speeds = new float[track.size()];
        go(track, ride, start, speeds);
        return speeds;
    }

    private static TestRun go(TrackPath track, RideForces ride, double start, float[] speeds) {
        TrainMotion train = new TrainMotion(start, 0);
        double middle = ride.reach() / 2;
        double end = track.closed() ? start + track.length() : track.length() + middle;
        int size = track.size();
        int last = track.index(start - middle);
        float before = 0.1F;
        double top = 0;
        double most = -99;
        double least = 99;
        double side = 0;
        double air = 0;
        int slow = 0;
        for (int k = 1; k <= LONGEST; k++) {
            train.step(track, ride, true, Double.NaN);
            Force force = Force.at(track, train.distance - middle, train.speed, ride.gravity());
            top = Math.max(top, train.speed);
            most = Math.max(most, force.seat());
            least = Math.min(least, force.seat());
            side = Math.max(side, Math.abs(force.side()));
            if (force.seat() < FLOATING && train.speed > 4) {
                air += TrainMotion.STEP;
            }
            int now = track.index(train.distance - middle);
            if (train.speed > 0) {
                // Samples the train jumped over take the speed of the one before.
                for (int i = last; i != now && Math.floorMod(now - i, size) < size / 2; i = (i + 1) % size) {
                    speeds[i] = Math.max(speeds[i], before);
                }
                before = (float) Math.max(0.1, train.speed);
                speeds[now] = before;
                last = now;
            }
            slow = train.speed < 0.4 ? slow + 1 : 0;
            if (train.speed < -2 || slow > STUCK) {
                return new TestRun(false, track.onTrack(train.distance), k * TrainMotion.STEP, top, most, least, side, air,
                        new float[0]);
            }
            if (train.distance >= end) {
                return new TestRun(true, Double.NaN, k * TrainMotion.STEP, top, most, least, side, air, speeds);
            }
        }
        return new TestRun(false, track.onTrack(train.distance), LONGEST * TrainMotion.STEP, top, most, least, side, air,
                new float[0]);
    }

    /**
     * The lean, in degrees, one value per block, that turns each curve into the force this run felt, so riders are
     * pressed into the seat and not to the side. Stations and lifts stay level, and so does the track where
     * {@code fixed} says so. Empty when a train does not come back.
     */
    public static float[] lean(TrackPath flat, RideForces ride, double start, boolean[] fixed) {
        TestRun run = of(flat, ride, start);
        return run.finished() ? lean(flat, ride, run.speeds(), fixed) : new float[0];
    }

    /** As above, for a train that passes every sample at these speeds; level where it never comes. */
    public static float[] lean(TrackPath flat, RideForces ride, float[] speeds, boolean[] fixed) {
        int size = flat.size();
        int values = (int) Math.ceil(flat.length());
        float[] lean = new float[values];
        double[] turn = new double[size];
        for (int i = 0; i < size; i++) {
            Section kind = flat.sectionOf(i);
            if (kind == Section.STATION || kind == Section.LIFT || fixed != null && fixed[i] || speeds[i] <= 0) {
                continue;
            }
            double s = i * flat.step();
            Vec dir = flat.direction(s);
            Vec up = flat.up(s);
            Vec push = Force.push(flat, s, speeds[i], ride.gravity()).without(dir);
            // A rider pressed out of the seat is not turned round into it: that would flip the track over every hill.
            double seat = Math.max(push.dot(up), 0.35 * RideForces.EARTH);
            double side = push.dot(dir.cross(up));
            turn[i] = Math.toDegrees(Math.atan2(side, seat));
        }
        int reach = (int) Math.round(1.6 / flat.step());
        for (int k = 0; k < 3; k++) {
            turn = smooth(turn, reach, flat.closed());
        }
        for (int i = 0; i < values; i++) {
            lean[i] = (float) turn[Math.min(size - 1, (int) Math.round(i / flat.step()))];
        }
        return lean;
    }

    private static double[] smooth(double[] in, int reach, boolean closed) {
        int n = in.length;
        double[] out = new double[n];
        double sum = 0;
        for (int k = -reach; k <= reach; k++) {
            sum += in[near(k, n, closed)];
        }
        for (int i = 0; i < n; i++) {
            out[i] = sum / (2 * reach + 1);
            sum += in[near(i + reach + 1, n, closed)] - in[near(i - reach, n, closed)];
        }
        return out;
    }

    private static int near(int i, int size, boolean closed) {
        return closed ? Math.floorMod(i, size) : Math.max(0, Math.min(size - 1, i));
    }

    @Override
    public boolean equals(Object o) {
        return o instanceof TestRun r && r.finished == finished && r.seconds == seconds && Arrays.equals(r.speeds, speeds);
    }

    @Override
    public int hashCode() {
        return Double.hashCode(seconds) * 31 + Arrays.hashCode(speeds);
    }

    @Override
    public String toString() {
        return "TestRun[finished=" + finished + ", seconds=" + seconds + ", topSpeed=" + topSpeed + "]";
    }
}
