package za.co.neroland.nerocoasters.design;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.function.Predicate;

import za.co.neroland.nerocoasters.track.Cell;
import za.co.neroland.nerocoasters.track.Support;
import za.co.neroland.nerocoasters.track.TrackPath;
import za.co.neroland.nerocoasters.track.Vec;

/** Puts supports under a track where they are needed and nothing is in their way. Plain Java. */
public final class Supports {

    /** The land under a ride. Called from the server thread only. */
    public interface Ground {

        /** Whether a support can stand on the block at {@code cell}. */
        boolean solid(Cell cell);

        /** Whether a support can go through {@code cell}: air, water, plants. */
        boolean open(Cell cell);

        /** The lowest block of the world. */
        int floor();
    }

    /** The track between two supports, in blocks: on the straight and in a bend. */
    private static final double APART = 9;
    private static final double APART_IN_BENDS = 6;
    private static final double BENT = 0.03;
    /** How far a support moves along the track to find a clear spot. */
    private static final double SHIFT = 4;
    /** The longest support, in blocks. */
    private static final int LONGEST = 128;
    /** Track leaning or climbing further than this cannot rest on a post. */
    private static final double UPRIGHT = 0.35;
    /** How far a train reaches to the side and above the track, which posts keep clear of. */
    private static final double BESIDE = 1.6;
    private static final double ABOVE = 3;

    private Supports() {
    }

    /** The supports for {@code path}; {@code taken} are blocks they must keep out of (track, nodes, other rides). */
    public static List<Support> under(TrackPath path, Predicate<Cell> taken, Ground ground) {
        Placer placer = new Placer(path, trains(path), taken, ground);
        placer.place(Integer.MAX_VALUE);
        return placer.supports();
    }

    /** Places the supports of one track a few at a time, because looking at the land takes the server thread. */
    public static final class Placer {

        private final TrackPath path;
        private final Set<Cell> trains;
        private final Predicate<Cell> taken;
        private final Ground ground;
        private final List<Support> out = new ArrayList<>();
        private final Set<Cell> used = new HashSet<>();
        private final double end;
        private double s;

        /** {@code trains} is what {@link Supports#trains} found for {@code path}, on any thread. */
        public Placer(TrackPath path, Set<Cell> trains, Predicate<Cell> taken, Ground ground) {
            this.path = path;
            this.trains = trains;
            this.taken = taken;
            this.ground = ground;
            this.s = path.closed() ? 0 : 1;
            this.end = path.length() - (path.closed() ? APART / 2 : 0);
        }

        /** Looks for the next {@code count} places. Whether that was all of the track. */
        public boolean place(int count) {
            for (int i = 0; i < count && s <= end; i++) {
                next();
            }
            return s > end;
        }

        public List<Support> supports() {
            return List.copyOf(out);
        }

        private void next() {
            double at = s;
            double stood = Double.NaN;
            for (double off = 0; off <= SHIFT && Double.isNaN(stood); off++) {
                if (stand(path, at + off, taken, trains, used, ground, out)) {
                    stood = at + off;
                } else if (off > 0 && at - off > 0 && stand(path, at - off, taken, trains, used, ground, out)) {
                    stood = at - off;
                }
            }
            double from = Double.isNaN(stood) ? s : Math.max(s - SHIFT / 2, stood);
            s = from + (path.bend(from).length() > BENT ? APART_IN_BENDS : APART);
        }
    }

    /** Puts a support under {@code s} when one can stand there. */
    private static boolean stand(TrackPath path, double s, Predicate<Cell> taken, Set<Cell> trains, Set<Cell> used,
            Ground ground, List<Support> out) {
        if (path.up(s).y() < UPRIGHT) {
            return false;
        }
        Vec at = path.position(s);
        Cell track = Cell.of(at);
        int lowest = Math.max(ground.floor(), track.y() - LONGEST);
        int y = track.y() - 1;
        while (y >= lowest && !ground.solid(new Cell(track.x(), y, track.z()))) {
            Cell cell = new Cell(track.x(), y, track.z());
            // Close under the track only its own train is near.
            if (!ground.open(cell) || taken.test(cell) || used.contains(cell) || y < track.y() - ABOVE && trains.contains(cell)) {
                return false;
            }
            y--;
        }
        if (y < lowest) {
            return false;
        }
        if (y == track.y() - 1) {
            // The track lies on the ground: nothing to hold up, and a station needs nothing either.
            return true;
        }
        Support support = new Support(at.x(), at.z(), y + 1, at.y());
        used.addAll(support.cells());
        out.add(support);
        return true;
    }

    /** The blocks trains sweep through. */
    public static Set<Cell> trains(TrackPath path) {
        Set<Cell> out = new HashSet<>();
        for (int i = 0; i < path.size(); i += 2) {
            Vec at = path.origin().plus(path.localOf(i));
            Vec up = path.upOf(i);
            Vec right = path.directionOf(i).cross(up);
            for (double h = 0; h <= ABOVE; h += 0.75) {
                for (double w = -BESIDE; w <= BESIDE; w += BESIDE / 2) {
                    out.add(Cell.of(at.plus(up.times(h)).plus(right.times(w))));
                }
            }
        }
        return out;
    }
}
