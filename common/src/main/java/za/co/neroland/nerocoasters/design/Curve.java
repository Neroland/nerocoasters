package za.co.neroland.nerocoasters.design;

import java.util.ArrayList;
import java.util.List;
import java.util.function.DoubleUnaryOperator;

import za.co.neroland.nerocoasters.track.Section;
import za.co.neroland.nerocoasters.track.TrackChain;
import za.co.neroland.nerocoasters.track.TrackNode;
import za.co.neroland.nerocoasters.track.Vec;

/**
 * One part as it is drawn: closely spaced points with the direction and the up direction of the track, and the spots
 * that become nodes. It starts at zero, level, and runs towards +z (yaw 0), so a rider's right is -x.
 */
final class Curve {

    /** The share of a bend, at either end, over which it builds up. */
    static final double RAMP = 0.25;
    private static final int STEPS = 160;

    /** A node to be, and the kind of the stretch that ends at it. */
    record Mark(int index, boolean fixed, Section section) {
    }

    final List<Vec> at = new ArrayList<>();
    final List<Vec> dir = new ArrayList<>();
    final List<Vec> up = new ArrayList<>();
    final List<Mark> marks = new ArrayList<>();
    private Vec p = Vec.ZERO;
    private Vec d = new Vec(0, 0, 1);
    private Vec u = Vec.UP;

    Curve() {
        point(p, d, u);
    }

    /** Goes on from this point. */
    void point(Vec place, Vec direction, Vec upwards) {
        p = place;
        d = direction;
        u = upwards;
        at.add(p);
        dir.add(d);
        up.add(u);
    }

    int last() {
        return at.size() - 1;
    }

    Vec place() {
        return p;
    }

    Vec direction() {
        return d;
    }

    Vec upwards() {
        return u;
    }

    /** Makes the last point a node; {@code fixed} keeps the lean the track has there. */
    void mark(boolean fixed, Section section) {
        marks.add(new Mark(last(), fixed, section));
    }

    void mark(boolean fixed) {
        mark(fixed, Section.TRACK);
    }

    /** One small step: turned upwards by {@code pull} and rolled to the right by {@code roll}, both in radians. */
    void step(double length, double pull, double roll) {
        Vec right = d.cross(u);
        double c = Math.cos(pull);
        double s = Math.sin(pull);
        Vec nd = d.times(c).plus(u.times(s)).unit();
        Vec nu = u.times(c).minus(d.times(s));
        nu = nu.times(Math.cos(roll)).plus(right.times(Math.sin(roll))).without(nd).unit();
        point(p.plus(d.plus(nd).unit().times(length)), nd, nu);
    }

    void straight(double length) {
        int n = Math.max(2, (int) Math.ceil(length));
        for (int i = 0; i < n; i++) {
            step(length / n, 0, 0);
        }
    }

    /** 0 to 1 and back to 0 over 0 to 1, 1 in between: how strong a bend is along its length. */
    static double strength(double t) {
        return strength(t, RAMP);
    }

    static double strength(double t, double ramp) {
        return smooth(Math.min(t, 1 - t) / ramp);
    }

    /** From 0 to 1, level at both ends. */
    static double smooth(double t) {
        double x = Math.max(0, Math.min(1, t));
        return x * x * (3 - 2 * x);
    }

    /** As {@link #smooth}, and starting and ending without a jerk. */
    static double smoother(double t) {
        double x = Math.max(0, Math.min(1, t));
        return x * x * x * (x * (6 * x - 15) + 10);
    }

    /** Bends upwards (or downwards) by {@code degrees}, nowhere tighter than {@code radius}, in {@code stretches}. */
    void bend(double degrees, double radius, int stretches) {
        double angle = Math.toRadians(degrees);
        double length = Math.abs(angle) * radius / (1 - RAMP);
        for (int i = 0; i < stretches * (STEPS / stretches); i++) {
            int n = stretches * (STEPS / stretches);
            step(length / n, angle / (1 - RAMP) / n * strength((i + 0.5) / n), 0);
            if ((i + 1) % (n / stretches) == 0) {
                mark(false);
            }
        }
    }

    /** How much higher a {@link #bend} from level by {@code degrees} ends, for every block of its radius. */
    static double rise(double degrees) {
        Curve c = new Curve();
        c.bend(degrees, 1, 1);
        return c.p.y();
    }

    /**
     * A curve to the right by {@code degrees}, nowhere tighter than {@code radius}; {@code height} is how high it is
     * along the way, from 0 to 1.
     */
    void turn(double degrees, double radius, DoubleUnaryOperator height, int stretches) {
        double angle = Math.toRadians(degrees);
        // The first and the last 22 degrees or so of a long turn, and a quarter of a short one.
        double ramp = Math.min(RAMP, Math.toRadians(45) / Math.abs(angle));
        double length = Math.abs(angle) * radius / (1 - ramp);
        int n = stretches * Math.max(20, STEPS / stretches);
        double heading = Math.atan2(-d.x(), d.z());
        double x = p.x();
        double z = p.z();
        double y = p.y() - height.applyAsDouble(0);
        for (int i = 1; i <= n; i++) {
            double t = (double) i / n;
            double by = angle / (1 - ramp) / n * strength((i - 0.5) / n, ramp);
            x -= Math.sin(heading + by / 2) * length / n;
            z += Math.cos(heading + by / 2) * length / n;
            heading += by;
            double slope = (height.applyAsDouble(Math.min(1, t + 1.0E-3)) - height.applyAsDouble(Math.max(0, t - 1.0E-3)))
                    / (Math.min(1, t + 1.0E-3) - Math.max(0, t - 1.0E-3)) / length;
            Vec along = new Vec(-Math.sin(heading), slope, Math.cos(heading)).unit();
            point(new Vec(x, y + height.applyAsDouble(t), z), along, Vec.UP.without(along).unit());
            if (i % (n / stretches) == 0) {
                mark(false);
            }
        }
    }

    /** Everything from point {@code from} on, {@code scale} times as big, about that point. */
    Curve scaled(double scale) {
        Curve out = new Curve();
        for (int i = 1; i < at.size(); i++) {
            out.point(at.get(i).times(scale), dir.get(i), up.get(i));
        }
        out.marks.addAll(marks);
        return out;
    }

    /** This curve and then its mirror image run backwards, so it ends as it began. {@code sideways}: see below. */
    void mirrored(boolean sideways) {
        // Mirrored lengthways it comes out ahead, as a loop does; mirrored sideways it comes back, as a cobra roll does.
        int n = last();
        Vec turn = p;
        List<Mark> before = new ArrayList<>(marks);
        for (int i = n - 1; i >= 0; i--) {
            Vec a = at.get(i);
            Vec v = dir.get(i);
            Vec w = up.get(i);
            if (sideways) {
                point(new Vec(2 * turn.x() - a.x(), a.y(), a.z()), new Vec(v.x(), -v.y(), -v.z()),
                        new Vec(-w.x(), w.y(), w.z()));
            } else {
                point(new Vec(a.x(), a.y(), 2 * turn.z() - a.z()), new Vec(-v.x(), -v.y(), v.z()),
                        new Vec(w.x(), w.y(), -w.z()));
            }
        }
        for (int k = before.size() - 1; k >= 0; k--) {
            Mark m = before.get(k);
            if (m.index() < n) {
                marks.add(new Mark(2 * n - m.index(), m.fixed(), m.section()));
            }
        }
        marks.add(new Mark(2 * n, false, Section.TRACK));
    }

    /** This curve run from its end to its start, turned so that it starts at zero towards +z again. */
    Curve backwards() {
        int n = last();
        Curve out = new Curve();
        Vec start = at.get(n);
        // It ends towards -z, so run backwards it already starts towards +z.
        for (int i = n - 1; i >= 0; i--) {
            out.point(at.get(i).minus(start), dir.get(i).times(-1), up.get(i));
        }
        for (int k = marks.size() - 1; k >= 0; k--) {
            Mark m = marks.get(k);
            if (m.index() < n) {
                out.marks.add(new Mark(n - m.index(), m.fixed(), m.section()));
            }
        }
        out.mark(false);
        return out;
    }

    /** Slides the track smoothly to the right by {@code blocks} over its whole length. */
    void drift(double blocks) {
        int n = last();
        double[] run = new double[n + 1];
        for (int i = 1; i <= n; i++) {
            run[i] = run[i - 1] + at.get(i).minus(at.get(i - 1)).length();
        }
        for (int i = 0; i <= n; i++) {
            double t = run[i] / run[n];
            double slope = blocks * 30 * t * t * (1 - t) * (1 - t) / run[n];
            Vec along = dir.get(i).plus(new Vec(-slope, 0, 0)).unit();
            at.set(i, at.get(i).plus(new Vec(-blocks * smoother(t), 0, 0)));
            dir.set(i, along);
            up.set(i, up.get(i).without(along).unit());
        }
        p = at.get(n);
    }

    /** Leans every point from {@code from} on into a bend felt {@code force} times as hard as weight. */
    void leanInto(int from, DoubleUnaryOperator force) {
        for (int i = from; i <= last(); i++) {
            Vec felt = up.get(i).times(force.applyAsDouble((double) (i - from) / (last() - from))).plus(Vec.UP);
            up.set(i, felt.without(dir.get(i)).unit());
        }
        u = up.get(last());
    }

    /** The node at point {@code index}, with the curve laid at {@code origin} towards {@code yaw}; mirrored when left. */
    TrackNode node(int index, boolean fixed, Section section, Vec origin, float yaw, boolean left) {
        return node(origin.plus(turned(at.get(index), yaw, left)), turned(dir.get(index), yaw, left),
                turned(up.get(index), yaw, left), fixed, yaw, section);
    }

    private static Vec turned(Vec v, float yaw, boolean left) {
        double x = left ? -v.x() : v.x();
        double a = Math.toRadians(yaw);
        double s = Math.sin(a);
        double c = Math.cos(a);
        return new Vec(x * c - v.z() * s, v.y(), x * s + v.z() * c);
    }

    /** A steered node that holds this direction, and this up direction when {@code fixed}. */
    static TrackNode node(Vec place, Vec along, Vec upwards, boolean fixed, float yaw, Section section) {
        double level = Math.hypot(along.x(), along.z());
        double heading = level < 1.0E-4 ? yaw : Math.toDegrees(Math.atan2(-along.x(), along.z()));
        double climb = Math.toDegrees(Math.atan2(along.y(), level));
        // The same direction can be told the right way up or past upright: take what leaves the least lean.
        TrackNode upright = told(place, heading, climb, upwards, section);
        TrackNode over = told(place, heading + 180, 180 - climb, upwards, section);
        TrackNode best = Math.abs(over.lean()) < Math.abs(upright.lean()) ? over : upright;
        return fixed ? best : best.withLean(false, 0);
    }

    private static TrackNode told(Vec place, double yaw, double pitch, Vec upwards, Section section) {
        TrackNode node = TrackNode.steered(place, tidy(yaw), tidy(pitch), section);
        Vec along = node.direction();
        return node.withLean(true, tidy(Math.toDegrees(Vec.angle(node.up(), upwards.without(along).unit(), along))));
    }

    /** From -180 to 180, and a whole number when it all but is one. */
    static float tidy(double degrees) {
        double whole = Math.rint(degrees);
        return TrackChain.wrap((float) (Math.abs(degrees - whole) < 0.02 ? whole : degrees)) + 0F;
    }
}
