package za.co.neroland.nerocoasters.physics;

import java.util.Arrays;

import za.co.neroland.nerocoasters.track.Section;
import za.co.neroland.nerocoasters.track.TrackPath;
import za.co.neroland.nerocoasters.track.Vec;

/**
 * An empty train sent once around the track, from the station back to it.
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

    /** Sends a train from {@code start} once around a closed track. */
    public static TestRun of(TrackPath track, RideForces ride, double start) {
        TrainMotion train = new TrainMotion(start, 0);
        float[] speeds = new float[track.size()];
        double middle = ride.reach() / 2;
        double end = start + track.length();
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
            speeds[track.index(train.distance - middle)] = (float) train.speed;
            slow = train.speed < 0.4 ? slow + 1 : 0;
            if (train.speed < -2 || slow > STUCK) {
                return new TestRun(false, track.onTrack(train.distance), k * TrainMotion.STEP, top, most, least, side, air,
                        new float[0]);
            }
            if (train.distance >= end) {
                fill(speeds);
                return new TestRun(true, Double.NaN, k * TrainMotion.STEP, top, most, least, side, air, speeds);
            }
        }
        return new TestRun(false, track.onTrack(train.distance), LONGEST * TrainMotion.STEP, top, most, least, side, air,
                new float[0]);
    }

    /** Samples the train jumped over take the speed of the one before. */
    private static void fill(float[] speeds) {
        float last = 3;
        for (int i = 0; i < 2 * speeds.length; i++) {
            int k = i % speeds.length;
            if (speeds[k] > 0) {
                last = speeds[k];
            } else {
                speeds[k] = last;
            }
        }
    }

    /**
     * The lean, in degrees, one value per block, that turns each curve into the force this run felt, so riders are
     * pressed into the seat and not to the side. Stations and lifts stay level, and so does the track where
     * {@code fixed} says so.
     */
    public static float[] lean(TrackPath flat, RideForces ride, double start, boolean[] fixed) {
        int size = flat.size();
        int values = (int) Math.ceil(flat.length());
        float[] lean = new float[values];
        TestRun run = of(flat, ride, start);
        if (!run.finished()) {
            return new float[0];
        }
        double[] turn = new double[size];
        for (int i = 0; i < size; i++) {
            Section kind = flat.sectionOf(i);
            if (kind == Section.STATION || kind == Section.LIFT || fixed != null && fixed[i]) {
                continue;
            }
            double s = i * flat.step();
            Vec dir = flat.direction(s);
            Vec up = flat.up(s);
            Vec push = Force.push(flat, s, run.speeds()[i], ride.gravity()).without(dir);
            // A rider pressed out of the seat is not turned round into it: that would flip the track over every hill.
            double seat = Math.max(push.dot(up), 0.35 * RideForces.EARTH);
            double side = push.dot(dir.cross(up));
            turn[i] = Math.toDegrees(Math.atan2(side, seat));
        }
        int reach = (int) Math.round(1.6 / flat.step());
        for (int k = 0; k < 3; k++) {
            turn = smooth(turn, reach);
        }
        for (int i = 0; i < values; i++) {
            lean[i] = (float) turn[Math.min(size - 1, (int) Math.round(i / flat.step()))];
        }
        return lean;
    }

    private static double[] smooth(double[] in, int reach) {
        int n = in.length;
        double[] out = new double[n];
        double sum = 0;
        for (int k = -reach; k <= reach; k++) {
            sum += in[Math.floorMod(k, n)];
        }
        for (int i = 0; i < n; i++) {
            out[i] = sum / (2 * reach + 1);
            sum += in[Math.floorMod(i + reach + 1, n)] - in[Math.floorMod(i - reach, n)];
        }
        return out;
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
