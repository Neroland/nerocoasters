package za.co.neroland.nerocoasters.design;

import za.co.neroland.nerocoasters.track.Section;
import za.co.neroland.nerocoasters.track.Vec;

/** Draws every part of a ride in a size. All of them start and end level; those that can go either way go right. */
final class Shapes {

    /** How much higher the rider's heart is than the track. */
    private static final double HEART = 1.1;
    /** The steepest slope of a chain lift, in degrees. */
    private static final double LIFT_SLOPE = 35;
    /** What a chain lift starts and ends with: a train still rolls over the rest of the crest by itself. */
    private static final double LIFT_EDGE = 10;
    /** How far a helix goes down in one turn. */
    static final double HELIX_DROP = 5.5;

    private Shapes() {
    }

    static Curve of(Part part, double size) {
        return switch (part) {
            case STATION -> level(size, Section.STATION);
            case BRAKES -> level(size, Section.BRAKE);
            case LIFT_HILL -> lift(size);
            case DROP -> drop(size);
            case TURN -> turn(size);
            case OVERBANK -> overbank(size);
            case HILL -> hill(size);
            case LOOP -> loop(size);
            case CORKSCREW -> corkscrew(size);
            case ZERO_G_ROLL -> zeroG(size);
            case HEARTLINE_ROLL -> heartline(size);
            case IMMELMANN -> immelmann(size);
            case DIVE_LOOP -> immelmann(size).backwards();
            case COBRA_ROLL -> cobra(size);
            case HELIX -> helix(size);
            case TOP_HAT -> topHat(size);
            case STRAIGHT, FINISH -> level(size, Section.TRACK);
            case CABLE_LIFT, LAUNCH, BOOSTER, BLOCK_BRAKE, HOLDING_BRAKE, DROP_TRACK, TURNTABLE, TRANSFER, SPUR ->
                    Devices.of(part, size);
        };
    }

    private static Curve level(double length, Section section) {
        Curve c = new Curve();
        c.straight(length);
        c.mark(false, section);
        return c;
    }

    /** Lifts run straight from node to node, so its bends are short straight pieces, each a little steeper. */
    private static Curve lift(double height) {
        Curve c = new Curve();
        double[] slopes = {LIFT_EDGE, 22.5, LIFT_SLOPE, 22.5, LIFT_EDGE};
        double piece = 3.6;
        double edges = 0;
        for (double slope : slopes) {
            edges += slope == LIFT_SLOPE ? 0 : piece * Math.sin(Math.toRadians(slope));
        }
        double edge = Curve.rise(LIFT_EDGE);
        double radius = 14;
        edges += 2 * edge * radius;
        c.bend(LIFT_EDGE, radius, 1);
        for (double slope : slopes) {
            double angle = Math.toRadians(slope);
            Vec along = new Vec(0, Math.sin(angle), Math.cos(angle));
            double length = slope == LIFT_SLOPE ? (height - edges) / Math.sin(angle) : piece;
            c.point(c.place().plus(along.times(length)), along, Vec.UP.without(along).unit());
            c.mark(false, Section.LIFT);
        }
        c.bend(-LIFT_EDGE, radius, 1);
        return c;
    }

    private static Curve drop(double height) {
        double slope = 45 + 25 * Curve.smooth((height - 6) / 30);
        double crest = 0.4;
        double valley = 0.66;
        double rest = 1 - (crest + valley) * Curve.rise(slope);
        Curve c = new Curve();
        c.bend(-slope, crest * height, 2);
        c.straight(rest * height / Math.sin(Math.toRadians(slope)));
        c.mark(false);
        c.bend(slope, valley * height, 2);
        return c;
    }

    private static Curve turn(double radius) {
        Curve c = new Curve();
        c.turn(90, radius, t -> 0, 3);
        return c;
    }

    /** Climbs to its middle, where it leans past upright into the turn. */
    private static Curve overbank(double radius) {
        double hump = 0.5 * radius;
        Curve c = new Curve();
        c.turn(180, radius, t -> hump * Curve.smoother(Math.min(t, 1 - t) * 2), 6);
        return leaned(c, 1, 5, new double[] {68, 108, 68});
    }

    /** Fixes the lean of the marks in the middle of {@code c}, and leans the track between them to match. */
    private static Curve leaned(Curve c, int from, int to, double[] degrees) {
        Curve out = new Curve();
        for (int i = 1; i <= c.last(); i++) {
            out.point(c.at.get(i), c.dir.get(i), c.up.get(i));
        }
        for (int i = 0; i < c.marks.size(); i++) {
            Curve.Mark m = c.marks.get(i);
            boolean fixed = i >= from && i < from + degrees.length && i < to;
            if (fixed) {
                out.up.set(m.index(), c.up.get(m.index()).turned(c.dir.get(m.index()), Math.toRadians(degrees[i - from])));
            }
            out.marks.add(new Curve.Mark(m.index(), fixed, m.section()));
        }
        return out;
    }

    private static Curve hill(double height) {
        double slope = 40;
        Curve c = new Curve();
        double scale = height / (3.1 * Curve.rise(slope));
        c.bend(slope, 1.55 * scale, 2);
        c.bend(-2 * slope, 1.55 * scale, 2);
        c.bend(slope, 1.55 * scale, 2);
        return c;
    }

    private static Curve topHat(double height) {
        double slope = 78;
        double valley = 0.8;
        double crest = 0.22;
        double rest = 1 - (valley + crest) * Curve.rise(slope);
        double straight = Math.max(0.06, rest) * height / Math.sin(Math.toRadians(slope));
        Curve c = new Curve();
        c.bend(slope, valley * height, 2);
        c.straight(straight);
        c.mark(false);
        c.bend(-2 * slope, crest * height, 4);
        c.straight(straight);
        c.mark(false);
        c.bend(slope, valley * height, 2);
        return c;
    }

    /**
     * Half a loop one block high: wide where the train is fast and tight where it is slow, so riders are pressed about
     * as hard all the way.
     */
    private static Curve halfLoop() {
        Curve c = new Curve();
        double turned = 0;
        double run = 0;
        double ds = 0.004;
        int next = 1;
        while (turned < Math.PI - 1.0E-9) {
            double pull = ds * (0.95 + 2.1 * c.place().y()) * Curve.smooth(0.15 + run / 0.35);
            double by = Math.min(pull, Math.PI - turned);
            c.step(ds * by / pull, by, 0);
            turned += by;
            run += ds;
            if (next < 3 && turned >= next * Math.PI / 3) {
                c.mark(true);
                next++;
            }
        }
        c.mark(true);
        return c.scaled(1 / c.place().y());
    }

    private static Curve loop(double height) {
        Curve c = halfLoop().scaled(height);
        c.mirrored(false);
        c.drift(3.2 + 0.05 * height);
        return c;
    }

    private static Curve cobra(double height) {
        Curve c = halfLoop().scaled(height);
        // Half a screw at 45 degrees turns the train from upside down to upright and to the side.
        int from = c.last();
        double pull = 1.0 / (0.42 * height);
        screw(c, 180, 45, pull, 3, false);
        c.leanInto(from, t -> 2.4);
        c.mirrored(true);
        return c;
    }

    private static Curve corkscrew(double height) {
        double steep = 32;
        Curve c = new Curve();
        double s = Math.sin(Math.toRadians(steep));
        screw(c, 360, steep, 2 * s * s / height, 8, true);
        Curve out = c.scaled(height / highest(c));
        out.leanInto(0, t -> 2.2 * Curve.strength(t));
        return out;
    }

    /**
     * Pulls up and rolls to the right at once, which bends the track round a screw's thread; {@code steep} is the angle
     * between the thread and the screw's axis.
     */
    private static void screw(Curve c, double degrees, double steep, double pull, int stretches, boolean eased) {
        double a = Math.toRadians(steep);
        double roll = pull / Math.tan(a);
        double angle = Math.toRadians(degrees);
        double length = angle * Math.sin(a) / pull / (eased ? 1 - Curve.RAMP : 1);
        int n = stretches * 60;
        for (int i = 1; i <= n; i++) {
            double f = length / n * (eased ? Curve.strength((i - 0.5) / n) : 1);
            // The two turns are one turn about the screw's axis.
            Vec right = c.direction().cross(c.upwards());
            Vec axis = c.direction().times(Math.cos(a)).plus(right.times(Math.sin(a)));
            double by = f * Math.hypot(pull, roll);
            Vec next = c.direction().turned(axis, by).unit();
            c.point(c.place().plus(c.direction().plus(next).unit().times(length / n)), next,
                    c.upwards().turned(axis, by).without(next).unit());
            if (i % 60 == 0) {
                c.mark(i < n || !eased);
            }
        }
    }

    private static double highest(Curve c) {
        double top = 0;
        for (Vec at : c.at) {
            top = Math.max(top, at.y());
        }
        return top;
    }

    private static Curve zeroG(double height) {
        double slope = 38;
        double crest = 1.75;
        double valley = 1.45;
        double scale = height / ((crest + valley) * Curve.rise(slope));
        Curve c = new Curve();
        c.bend(slope, valley * scale, 2);
        int from = c.last();
        c.bend(-2 * slope, crest * scale, 8);
        int to = c.last();
        c.bend(slope, valley * scale, 2);
        // Riders float over the crest, so it can turn them right round there.
        Curve out = new Curve();
        for (int i = 1; i <= c.last(); i++) {
            double t = (double) (i - from) / (to - from);
            Vec along = c.dir.get(i);
            out.point(c.at.get(i), along, c.up.get(i).turned(along, 2 * Math.PI * Curve.smooth(t)));
        }
        for (Curve.Mark m : c.marks) {
            out.marks.add(new Curve.Mark(m.index(), m.index() >= from && m.index() <= to, m.section()));
        }
        return out;
    }

    private static Curve heartline(double length) {
        Curve c = new Curve();
        int stretches = 8;
        int n = stretches * 24;
        for (int i = 1; i <= n; i++) {
            double t = (double) i / n;
            // Evenly, but for a gentle start and end.
            double turned = rolled(t);
            double rate = (rolled(t + 1.0E-4) - rolled(t - 1.0E-4)) / 2.0E-4 * 2 * Math.PI / length;
            double w = 2 * Math.PI * turned;
            Vec up = new Vec(-Math.sin(w), Math.cos(w), 0);
            Vec aside = new Vec(-Math.cos(w), -Math.sin(w), 0);
            Vec along = new Vec(0, 0, 1).minus(aside.times(HEART * rate)).unit();
            c.point(new Vec(0, HEART, length * t).minus(up.times(HEART)), along, up.without(along).unit());
            if (i % 24 == 0) {
                c.mark(i < n);
            }
        }
        return c;
    }

    private static double rolled(double t) {
        double x = Math.max(0, Math.min(1, t));
        double r = 0.3;
        double y = Math.min(x, 1 - x);
        double part = y < r ? y * y / (2 * r) : y - r / 2;
        return (x < 0.5 ? part : 1 - r - part) / (1 - r);
    }

    private static Curve immelmann(double height) {
        double over = Math.toRadians(112);
        Curve c = new Curve();
        double turned = 0;
        double run = 0;
        double ds = 0.004;
        double[] at = {60, 115, 138, 158};
        int next = 0;
        double[] rolls = new double[1];
        while (turned < Math.PI - 1.0E-9) {
            double wide = Curve.smooth((turned - over + 0.25) / 0.5);
            double pull = ds * ((1.05 + 0.3 * c.place().y()) * (1 - wide) + 1.7 * wide) * Curve.smooth(0.15 + run / 0.35);
            double by = Math.min(pull, Math.PI - turned);
            turned += by;
            run += ds;
            double to = Math.PI * Curve.smooth((turned - over) / (Math.PI - over));
            // The pull stays in the plane of the loop whatever the roll.
            Vec inwards = c.upwards().turned(c.direction(), -rolls[0]);
            Vec along = c.direction().times(Math.cos(by)).plus(inwards.times(Math.sin(by))).unit();
            c.point(c.place().plus(c.direction().plus(along).unit().times(ds * by / pull)), along,
                    inwards.without(along).unit().turned(along, to));
            rolls[0] = to;
            if (next < at.length && turned >= Math.toRadians(at[next])) {
                c.mark(true);
                next++;
            }
        }
        c.mark(false);
        return c.scaled(height / c.place().y());
    }

    private static Curve helix(double radius) {
        double down = 1.5 * HELIX_DROP;
        Curve c = new Curve();
        c.turn(540, radius, t -> -down * rolled(t), 12);
        return c;
    }
}
