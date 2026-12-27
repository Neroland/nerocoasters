package za.co.neroland.nerocoasters.physics;

import za.co.neroland.nerocoasters.ride.RideTrack;
import za.co.neroland.nerocoasters.track.Section;
import za.co.neroland.nerocoasters.track.Spur;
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

    /** Rates {@code track} at home, see below. */
    public static Rating of(TrackPath track, TestRun run, int kinds) {
        return of(track, run, kinds, 1);
    }

    /**
     * Rates {@code track} from the run of an empty train; {@code kinds} is how many different parts it has and
     * {@code gravity} the share of Earth's. A ride whose train does not come back has no rating.
     */
    public static Rating of(TrackPath track, TestRun run, int kinds, double gravity) {
        float[] speeds = run.speeds();
        if (!run.finished() || speeds.length != track.size()) {
            return NONE;
        }
        double sickness = 0;
        int inversions = 0;
        boolean upright = true;
        double top = -Double.MAX_VALUE;
        double drop = 0;
        for (int i = 0; i < speeds.length; i++) {
            double speed = Math.max(0.5, speeds[i]);
            Force force = Force.at(track, i * track.step(), speed, gravity * RideForces.EARTH);
            sickness += (Math.abs(force.side()) * 0.5 + Math.max(0, Math.abs(force.seat() - 1) - 1) * 0.25)
                    * track.step() / speed;
            double up = track.upOf(i).y();
            if (upright && up < -0.4) {
                inversions++;
                upright = false;
            } else if (up > 0.2) {
                upright = true;
            }
            double y = track.localOf(i).y();
            top = Math.max(top, y);
            drop = Math.max(drop, top - y);
        }
        double backwards = backwards(track);
        int launches = RideTrack.pieces(track, Section.LAUNCH).size();
        long drops = track.movers().stream().filter(m -> m.kind() == Section.DROP).count();
        double intensity = launches * 0.25 + drops * 0.3 + run.topSpeed() / 8.2 + Math.max(0, run.mostSeat() - 1) * 0.75
                + Math.max(0, -run.leastSeat()) * 0.9 + inversions * 0.28 + run.mostSide() * 0.45;
        double over = Math.max(0, run.mostSeat() - 5.5) * 1.4 + Math.max(0, run.mostSide() - 1.8) * 1.8
                + Math.max(0, -run.leastSeat() - 2) * 1.5;
        double nausea = Math.min(10, sickness * 0.16 + inversions * 0.38 + Math.min(1, backwards / 250) + over);
        double excitement = 1 + run.topSpeed() / 11 + Math.min(2.2, run.airtime() * 0.28)
                + Math.min(1.8, inversions * 0.4) + kinds * 0.16 + Math.min(1, track.length() / 900) + drop / 40 - over
                + Math.min(1, launches * 0.4) + Math.min(1, drops * 0.6) + (backwards > 0 ? 0.4 : 0) + Math.min(0.6, backwards / 400)
                - Math.max(0, nausea - 6) * 0.6;
        return new Rating(Math.max(0, Math.min(10, excitement)), Math.min(10, intensity), nausea);
    }

    /** How many blocks of the ride a train goes backwards, from the first spur to the next. */
    private static double backwards(TrackPath track) {
        double blocks = 0;
        double since = 0;
        boolean back = false;
        for (Spur spur : track.spurs()) {
            blocks += back ? spur.end() - since : 0;
            since = spur.end();
            back = !back;
        }
        return blocks + (back ? track.length() - since : 0);
    }
}
