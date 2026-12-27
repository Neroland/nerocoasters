package za.co.neroland.nerocoasters.client.mesh;

import java.util.ArrayList;
import java.util.List;

import za.co.neroland.nerocoasters.track.Mover;
import za.co.neroland.nerocoasters.track.Section;
import za.co.neroland.nerocoasters.track.Spur;
import za.co.neroland.nerocoasters.track.TrackPath;

/**
 * Which track always lies where it is, and which is drawn apart from it: the pieces that move with a train, both ways
 * through a switch, and the way out of a spur, which runs over the rails of the way in. Plain Java.
 */
final class TrackParts {

    /** Two tracks this far apart no longer run into each other. */
    private static final double APART = 1.3;
    /** The longest and the shortest a switch gets. */
    private static final double LONGEST = 14;
    private static final double SHORTEST = 2;
    private static final double SMALL = 1.0E-6;

    /**
     * The switch before a spur: the last {@code length} blocks of the way in and the first of the way on.
     *
     * @param number the number of the spur
     */
    record Switch(Spur spur, int number, double length) {
    }

    private final List<double[]> away = new ArrayList<>();
    final List<Switch> switches = new ArrayList<>();

    private TrackParts() {
    }

    static TrackParts of(TrackPath path) {
        TrackParts parts = new TrackParts();
        for (Mover mover : path.movers()) {
            parts.away.add(new double[] {mover.from(), mover.to()});
        }
        for (Spur spur : path.spurs()) {
            parts.away.add(new double[] {spur.end(), spur.leave()});
        }
        for (int i = 0; i < path.spurs().size(); i++) {
            Spur spur = path.spurs().get(i);
            double length = length(path, spur);
            if (length >= SHORTEST) {
                parts.switches.add(new Switch(spur, i, length));
            }
        }
        for (Switch one : parts.switches) {
            parts.leave(path, one.spur.enter() - one.length, one.spur.enter());
            parts.leave(path, one.spur.leave(), one.spur.leave() + one.length);
        }
        parts.away.sort((a, b) -> Double.compare(a[0], b[0]));
        return parts;
    }

    /** How far from the switch the two ways have parted, or 0 when something else is in between. */
    private static double length(TrackPath path, Spur spur) {
        double at = 0;
        while (at < LONGEST) {
            double next = at + path.step();
            double in = spur.enter() - next;
            double out = spur.leave() + next;
            if (!path.closed() && (in < 0 || out > path.length()) || busy(path, in) || busy(path, out)) {
                return at;
            }
            at = next;
            if (path.local(in).minus(path.local(out)).length() > APART) {
                return at;
            }
        }
        return at;
    }

    private static boolean busy(TrackPath path, double s) {
        double at = path.onTrack(s);
        return path.sectionAt(at).moves() || path.sectionAt(at) == Section.STATION
                || path.spurs().stream().anyMatch(spur -> spur.holds(at));
    }

    private void leave(TrackPath path, double from, double to) {
        double l = path.length();
        if (from < 0) {
            away.add(new double[] {from + l, l});
            away.add(new double[] {0, to});
        } else if (to > l) {
            away.add(new double[] {from, l});
            away.add(new double[] {0, to - l});
        } else {
            away.add(new double[] {from, to});
        }
    }

    /** Whether the track at {@code s}, on the track, always lies where it is. */
    boolean stays(double s) {
        return away.stream().noneMatch(piece -> s > piece[0] && s < piece[1]);
    }

    /** Whether something is drawn apart right before {@code s}, or right after it. */
    boolean cut(double s, boolean before) {
        return away.stream().anyMatch(piece -> Math.abs(piece[before ? 1 : 0] - s) < SMALL);
    }

    /** What always lies there between two distances, in order. */
    List<double[]> staying(double from, double to) {
        List<double[]> out = new ArrayList<>();
        double at = from;
        for (double[] piece : away) {
            if (piece[1] <= at || piece[0] >= to) {
                continue;
            }
            if (piece[0] > at + 0.01) {
                out.add(new double[] {at, piece[0]});
            }
            at = piece[1];
        }
        if (to > at + 0.01) {
            out.add(new double[] {at, to});
        }
        return out;
    }
}
