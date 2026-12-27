package za.co.neroland.nerocoasters.design;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.function.Predicate;

import za.co.neroland.nerocoasters.ride.Family;
import za.co.neroland.nerocoasters.track.Cell;
import za.co.neroland.nerocoasters.track.Mover;
import za.co.neroland.nerocoasters.track.Support;
import za.co.neroland.nerocoasters.track.TrackCells;
import za.co.neroland.nerocoasters.track.TrackPath;
import za.co.neroland.nerocoasters.track.Vec;

/**
 * Puts supports under a track where they are needed and nothing is in their way. Trains that hang get posts beside the
 * track instead, which reach over it. Plain Java.
 */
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

    /** The furthest a post beside the track reaches over to it, in blocks. */
    public static final double REACH = 4;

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
    /** This far under the track only its own train is near a post that holds it. */
    private static final double OWN = 3;
    /** How finely the room of a train is looked at. */
    private static final double FINE = 0.75;
    /** How far beside the track a post that reaches over may stand, nearest first. */
    private static final double[] BESIDE = {2.2, 2.8, 3.4, REACH};

    /** A block a train needs free, and how far along the track. */
    public record Spot(Cell cell, double at) {
    }

    private Supports() {
    }

    /** The supports for {@code path}; {@code taken} are blocks they must keep out of (track, nodes, other rides). */
    public static List<Support> under(TrackPath path, Family family, Predicate<Cell> taken, Ground ground) {
        Placer placer = new Placer(path, family, trains(path, family), taken, ground);
        placer.place(Integer.MAX_VALUE);
        return placer.supports();
    }

    /** Places the supports of one track a few at a time, because looking at the land takes the server thread. */
    public static final class Placer {

        private final TrackPath path;
        private final Family family;
        private final Set<Cell> trains;
        /** Where pieces of track that move take trains to. */
        private final Set<Cell> moved = new HashSet<>();
        private final Predicate<Cell> taken;
        private final Ground ground;
        private final List<Support> out = new ArrayList<>();
        private final Set<Cell> used = new HashSet<>();
        private final double end;
        private double s;

        /** {@code trains} is what {@link Supports#trains} found for {@code path}, on any thread. */
        public Placer(TrackPath path, Family family, Set<Cell> trains, Predicate<Cell> taken, Ground ground) {
            this.path = path;
            this.family = family;
            this.trains = trains;
            for (Mover mover : path.movers()) {
                carried(path, family, mover, moved);
            }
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
                if (stand(at + off)) {
                    stood = at + off;
                } else if (off > 0 && at - off > 0 && stand(at - off)) {
                    stood = at - off;
                }
            }
            double from = Double.isNaN(stood) ? s : Math.max(s - SHIFT / 2, stood);
            s = from + (path.bend(from).length() > BENT ? APART_IN_BENDS : APART);
        }

        /** Puts a support at {@code s} when one can stand there. */
        private boolean stand(double s) {
            if (path.up(s).y() < UPRIGHT) {
                return false;
            }
            Vec at = path.position(s);
            if (!family.hangs()) {
                return under(at);
            }
            Vec along = path.direction(s);
            double level = Math.hypot(along.x(), along.z());
            if (level < UPRIGHT) {
                return false;
            }
            Vec side = new Vec(-along.z() / level, 0, along.x() / level);
            for (double off : BESIDE) {
                if (beside(at, side.times(off)) || beside(at, side.times(-off))) {
                    return true;
                }
            }
            return false;
        }

        private boolean under(Vec at) {
            Cell track = Cell.of(at);
            int bottom = bottom(track.x(), track.z(), track.y() - 1, track.y(), track.y() - OWN);
            if (bottom == track.y()) {
                // The track lies on the ground: nothing to hold up, and a station needs nothing either.
                return true;
            }
            return bottom < track.y() && put(new Support(at.x(), at.z(), bottom, at.y()));
        }

        /** A post {@code off} away from the track that reaches over it. */
        private boolean beside(Vec at, Vec off) {
            Vec foot = at.plus(off);
            Cell track = Cell.of(at);
            Cell post = Cell.of(foot);
            int top = track.y() + Support.RISE;
            int bottom = bottom(post.x(), post.z(), top, track.y(), top + 1);
            if (bottom > top) {
                return false;
            }
            // The arm needs room too, but takes up no blocks.
            for (double t = 0; t < 1; t += 0.2) {
                Vec arm = at.plus(off.times(t));
                Cell cell = Cell.of(new Vec(arm.x(), top + 0.5, arm.z()));
                if (blocked(cell) || trains.contains(cell) || moved.contains(cell)) {
                    return false;
                }
            }
            return put(new Support(foot.x(), foot.z(), bottom, at.y(), at.x(), at.z()));
        }

        /**
         * The lowest block of a post that goes down from {@code top}, or more than {@code top} + 1 when none can stand
         * there. It keeps clear of trains below {@code own}.
         */
        private int bottom(int x, int z, int top, int track, double own) {
            int lowest = Math.max(ground.floor(), track - LONGEST);
            for (int y = top; y >= lowest; y--) {
                Cell cell = new Cell(x, y, z);
                if (ground.solid(cell)) {
                    return y + 1;
                }
                if (blocked(cell) || y < own && trains.contains(cell) || moved.contains(cell)) {
                    return Integer.MAX_VALUE;
                }
            }
            return Integer.MAX_VALUE;
        }

        private boolean blocked(Cell cell) {
            return !ground.open(cell) || taken.test(cell) || used.contains(cell);
        }

        private boolean put(Support support) {
            used.addAll(support.cells());
            out.add(support);
            return true;
        }
    }

    /**
     * Where the legs of riders pass who sit beside or under the track, which goes through no tunnel dug for other trains.
     * Empty for a family whose riders sit on top.
     */
    public static List<Spot> room(TrackPath path, Family family) {
        Family.Room room = family.room();
        List<Spot> out = new ArrayList<>();
        if (room.below() < 1) {
            return out;
        }
        Set<Cell> seen = new HashSet<>();
        for (int i = 0; i < path.size(); i += 2) {
            legs(family, path.localOf(i).plus(path.origin()), path.directionOf(i), path.upOf(i), i * path.step(), seen, out);
        }
        for (Mover mover : path.movers()) {
            for (double phase : mover.sweep(FINE)) {
                for (int i = TrackPath.after(mover.from(), path.step()); i < path.size() && i * path.step() < mover.to(); i += 2) {
                    legs(family, path.origin().plus(mover.place(path.localOf(i), phase)),
                            mover.turn(path.directionOf(i), phase), mover.turn(path.upOf(i), phase), mover.from(), seen, out);
                }
            }
        }
        return out;
    }

    private static void legs(Family family, Vec at, Vec along, Vec up, double s, Set<Cell> seen, List<Spot> out) {
        Vec right = along.cross(up);
        double wide = family.room().beside() * 0.7;
        for (double h = family.room().below(); h > 0.8; h--) {
            for (int w = -1; w <= 1; w++) {
                Cell cell = Cell.of(at.minus(up.times(h)).plus(right.times(w * wide)));
                // A wing's track itself may rest on the ground.
                if ((w != 0 || family.hangs()) && seen.add(cell)) {
                    out.add(new Spot(cell, s));
                }
            }
        }
    }

    /** The blocks that have to stay free for each piece of track that moves, with the place where that piece starts. */
    public static List<Spot> swept(TrackPath path) {
        List<Spot> out = new ArrayList<>();
        for (Mover mover : path.movers()) {
            TrackCells.swept(path, mover).forEach(cell -> out.add(new Spot(cell, mover.from())));
        }
        return out;
    }

    /** Where the track is in the way of one of its own pieces that move. */
    public static List<Spot> crossed(TrackPath path) {
        List<Spot> out = new ArrayList<>();
        for (Mover mover : path.movers()) {
            TrackCells.crossed(path, mover).forEach(cell -> out.add(new Spot(cell, mover.from())));
        }
        return out;
    }

    /** The blocks trains of {@code family} sweep through, on pieces of track that move too. */
    public static Set<Cell> trains(TrackPath path, Family family) {
        Set<Cell> out = new HashSet<>();
        for (int i = 0; i < path.size(); i += 2) {
            around(family, path.localOf(i).plus(path.origin()), path.directionOf(i), path.upOf(i), out);
        }
        for (Mover mover : path.movers()) {
            carried(path, family, mover, out);
        }
        return out;
    }

    /** The blocks trains on {@code mover} take up once it moves. */
    private static void carried(TrackPath path, Family family, Mover mover, Set<Cell> out) {
        for (double phase : mover.sweep(FINE)) {
            for (int i = TrackPath.after(mover.from(), path.step()); i < path.size() && i * path.step() < mover.to(); i += 2) {
                around(family, path.origin().plus(mover.place(path.localOf(i), phase)),
                        mover.turn(path.directionOf(i), phase), mover.turn(path.upOf(i), phase), out);
            }
        }
    }

    private static void around(Family family, Vec at, Vec along, Vec up, Set<Cell> out) {
        Family.Room room = family.room();
        Vec right = along.cross(up);
        for (double h = room.below() < 1 ? 0 : -room.below(); h <= room.above(); h += FINE) {
            for (double w = -room.beside(); w <= room.beside() + 1.0E-6; w += room.beside() / 2) {
                out.add(Cell.of(at.plus(up.times(h)).plus(right.times(w))));
            }
        }
    }
}
