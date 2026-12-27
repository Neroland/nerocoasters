package za.co.neroland.nerocoasters.track;

import java.util.List;

/**
 * Turns nodes into a {@link TrackPath}: a smooth curve through every node, resampled at even spacing and then rounded a
 * little more, so forces build up and never jump. A change to one node only moves the two stretches on either side.
 */
public final class TrackShape {

    /** The distance between samples, in blocks (a finished track is within a few percent of it). */
    public static final double SPACING = 0.25;
    /** The distance between two values of a lean profile, in blocks. */
    public static final int LEAN_SPACING = 1;
    /** Half the width of one rounding pass, in blocks. */
    private static final double ROUNDING = 1.2;
    private static final int ROUNDING_PASSES = 3;
    /** The bend is measured over this many samples to either side. */
    private static final int BEND_REACH = 5;
    /** Points a stretch is first drawn with, per block between its nodes. */
    private static final int FINE = 8;

    private TrackShape() {
    }

    /**
     * The track through {@code nodes}, or null with fewer than two of them. {@code closed} joins the last node to the
     * first, which takes at least three.
     */
    public static TrackPath of(List<TrackNode> nodes, boolean closed) {
        int count = nodes.size();
        if (count < 2 || closed && count < 3) {
            return null;
        }
        Vec origin = nodes.get(0).pos();
        Vec[] at = new Vec[count];
        for (int i = 0; i < count; i++) {
            at[i] = nodes.get(i).pos().minus(origin);
        }
        Vec[] dirs = directions(nodes, at, closed);
        Vec[] ups = ups(nodes, dirs);
        int stretches = closed ? count : count - 1;

        // 1. Draw every stretch finely.
        int total = 0;
        int[] fine = new int[stretches];
        for (int i = 0; i < stretches; i++) {
            fine[i] = Math.max(4, (int) Math.ceil(at[(i + 1) % count].minus(at[i]).length() * FINE));
            total += fine[i];
        }
        Vec[] p = new Vec[total + 1];
        Vec[] u = new Vec[total + 1];
        byte[] kinds = new byte[total + 1];
        int[] first = new int[count];
        int n = 0;
        for (int i = 0; i < stretches; i++) {
            int j = (i + 1) % count;
            first[i] = n;
            stretch(at[i], dirs[i], ups[i], at[j], dirs[j], ups[j], fine[i], p, u, n);
            byte kind = (byte) nodes.get(i).section().ordinal();
            for (int k = 0; k < fine[i]; k++) {
                kinds[n + k] = kind;
            }
            n += fine[i];
        }
        p[n] = closed ? p[0] : at[count - 1];
        u[n] = closed ? u[0] : ups[count - 1];
        kinds[n] = closed ? kinds[0] : kinds[n - 1];
        if (!closed) {
            first[count - 1] = n;
        }

        // 2. Even spacing.
        double[] run = new double[total + 1];
        for (int i = 1; i <= total; i++) {
            run[i] = run[i - 1] + p[i].minus(p[i - 1]).length();
        }
        double length = run[total];
        int intervals = Math.max(8, (int) Math.round(length / SPACING));
        double step = length / intervals;
        int size = closed ? intervals : intervals + 1;
        double[] nodeAt = new double[count];
        for (int i = 0; i < count; i++) {
            nodeAt[i] = run[first[i]];
        }
        Vec[] q = new Vec[size];
        Vec[] w = new Vec[size];
        byte[] section = new byte[size];
        int j = 0;
        for (int i = 0; i < size; i++) {
            double s = Math.min(length, i * step);
            while (j < total - 1 && run[j + 1] < s) {
                j++;
            }
            double d = run[j + 1] - run[j];
            double t = d < 1.0E-9 ? 0 : (s - run[j]) / d;
            q[i] = p[j].times(1 - t).plus(p[j + 1].times(t));
            w[i] = u[j].times(1 - t).plus(u[j + 1].times(t)).unit();
            section[i] = kinds[j];
        }

        // 3. Round it.
        int reach = (int) Math.round(ROUNDING / step);
        for (int k = 0; k < ROUNDING_PASSES; k++) {
            q = rounded(q, reach, closed);
            w = rounded(w, reach, closed);
        }
        float[] pos = new float[3 * size];
        float[] dir = new float[3 * size];
        float[] up = new float[3 * size];
        float[] bend = new float[3 * size];
        Vec[] t = new Vec[size];
        for (int i = 0; i < size; i++) {
            t[i] = q[near(i + 1, size, closed)].minus(q[near(i - 1, size, closed)]).unit();
            put(pos, i, q[i]);
            put(dir, i, t[i]);
            put(up, i, w[i].without(t[i]).unit());
        }
        for (int i = 0; i < size; i++) {
            put(bend, i, t[near(i + BEND_REACH, size, closed)].minus(t[near(i - BEND_REACH, size, closed)])
                    .times(1 / (2 * BEND_REACH * step)));
        }
        return new TrackPath(size, step, closed, pos, dir, up, bend, section, headings(t, up, size, closed), nodeAt, origin);
    }

    /** The direction through every node. */
    private static Vec[] directions(List<TrackNode> nodes, Vec[] at, boolean closed) {
        int count = at.length;
        Vec[] out = new Vec[count];
        for (int i = 0; i < count; i++) {
            TrackNode node = nodes.get(i);
            boolean before = closed || i > 0;
            boolean after = closed || i < count - 1;
            Vec in = before ? at[i].minus(at[(i - 1 + count) % count]) : null;
            Vec on = after ? at[(i + 1) % count].minus(at[i]) : null;
            boolean straightIn = before && nodes.get((i - 1 + count) % count).section().straight();
            boolean straightOn = after && node.section().straight();
            if (straightOn && straightIn) {
                // A station meeting a lift: the station stays level, the lift bends into it.
                boolean stationIn = nodes.get((i - 1 + count) % count).section() == Section.STATION;
                out[i] = stationIn == (node.section() == Section.STATION) ? middle(in, on) : stationIn ? in.unit() : on.unit();
            } else if (straightOn) {
                out[i] = on.unit();
            } else if (straightIn) {
                out[i] = in.unit();
            } else if (node.steered()) {
                out[i] = node.direction();
            } else {
                out[i] = middle(in, on);
            }
        }
        return out;
    }

    /** The direction a circle through three neighbouring nodes would have at the middle one. */
    private static Vec middle(Vec in, Vec on) {
        if (in == null) {
            return on == null ? new Vec(0, 0, 1) : on.unit();
        }
        if (on == null) {
            return in.unit();
        }
        double a = in.length();
        double b = on.length();
        if (a < 1.0E-6 || b < 1.0E-6) {
            return (a < b ? on : in).unit();
        }
        Vec d = in.times(b / a).plus(on.times(a / b));
        return d.length() < 1.0E-6 * (a + b) ? in.unit() : d.unit();
    }

    /** The up direction at every node, lean included. */
    private static Vec[] ups(List<TrackNode> nodes, Vec[] dirs) {
        Vec[] out = new Vec[dirs.length];
        Vec last = Vec.UP;
        for (int i = 0; i < dirs.length; i++) {
            TrackNode node = nodes.get(i);
            Vec base = node.steered() ? node.up() : Vec.UP;
            Vec flat = base.without(dirs[i]);
            // Straight up or down there is no level: carry on from the node before.
            Vec up = flat.length() < 0.05 ? last.without(dirs[i]).unit() : flat.unit();
            last = up;
            out[i] = node.leaning() ? up.turned(dirs[i], Math.toRadians(node.lean())) : up;
        }
        return out;
    }

    /** One stretch as a cubic curve, its up direction carried along and turned evenly onto the next node's. */
    private static void stretch(Vec a, Vec da, Vec ua, Vec b, Vec db, Vec ub, int points, Vec[] p, Vec[] u, int from) {
        double chord = b.minus(a).length();
        // Longer handles for a sharper turn, so a quarter or half turn comes out close to a circle.
        double cos = Math.max(-1, Math.min(1, da.dot(db)));
        double quarter = Math.acos(cos) / 4;
        double pull = chord * (quarter < 0.05 ? 1 : 2 * Math.tan(quarter) / Math.sin(2 * quarter));
        pull = Math.min(pull, chord * 2);
        Vec[] t = new Vec[points + 1];
        for (int i = 0; i <= points; i++) {
            double x = (double) i / points;
            double x2 = x * x;
            double x3 = x2 * x;
            Vec at = a.times(2 * x3 - 3 * x2 + 1).plus(da.times(pull * (x3 - 2 * x2 + x)))
                    .plus(b.times(3 * x2 - 2 * x3)).plus(db.times(pull * (x3 - x2)));
            if (i < points) {
                p[from + i] = at;
            }
            Vec d = a.times(6 * x2 - 6 * x).plus(da.times(pull * (3 * x2 - 4 * x + 1)))
                    .plus(b.times(6 * x - 6 * x2)).plus(db.times(pull * (3 * x2 - 2 * x)));
            t[i] = d.length() < 1.0E-9 ? i == 0 ? da : t[i - 1] : d.unit();
        }
        Vec carried = ua;
        Vec[] free = new Vec[points + 1];
        free[0] = ua.without(t[0]).unit();
        for (int i = 1; i <= points; i++) {
            carried = carried.without(t[i]).unit();
            free[i] = carried;
        }
        double twist = Vec.angle(free[points], ub.without(t[points]).unit(), t[points]);
        for (int i = 0; i < points; i++) {
            double x = (double) i / points;
            u[from + i] = free[i].turned(t[i], twist * x * x * (3 - 2 * x));
        }
    }

    private static int near(int i, int size, boolean closed) {
        return closed ? Math.floorMod(i, size) : Math.max(0, Math.min(size - 1, i));
    }

    /** The mean over {@code reach} neighbours to either side; fewer near the ends of an open track, which stay put. */
    private static Vec[] rounded(Vec[] in, int reach, boolean closed) {
        int size = in.length;
        Vec[] out = new Vec[size];
        for (int i = 0; i < size; i++) {
            int r = closed ? Math.min(reach, (size - 1) / 2) : Math.min(reach, Math.min(i, size - 1 - i));
            double x = 0;
            double y = 0;
            double z = 0;
            for (int k = -r; k <= r; k++) {
                Vec v = in[near(i + k, size, closed)];
                x += v.x();
                y += v.y();
                z += v.z();
            }
            double m = 1.0 / (2 * r + 1);
            out[i] = new Vec(x * m, y * m, z * m);
        }
        return out;
    }

    /**
     * The heading a rider keeps along the track. It is the track's own heading wherever the rider is upright; through a
     * steep or upside-down part, where that heading would flip, it turns evenly from the last upright spot to the next.
     * One entry more than there are samples: the last one is the turn of a whole lap, always full turns.
     */
    private static float[] headings(Vec[] t, float[] up, int size, boolean closed) {
        float[] out = new float[size + 1];
        int first = -1;
        for (int i = 0; i < size && first < 0; i++) {
            if (upright(t[i], up[3 * i + 1])) {
                first = i;
            }
        }
        if (first < 0) {
            return out;
        }
        double last = yaw(t[first]);
        int from = first;
        out[first] = (float) last;
        int end = closed ? first + size : size - 1;
        for (int i = first + 1; i <= end; i++) {
            int k = i % size;
            if (!upright(t[k], up[3 * k + 1])) {
                continue;
            }
            double turn = yaw(t[k]) - last;
            turn -= 360 * Math.round(turn / 360);
            for (int g = from + 1; g <= i; g++) {
                float h = (float) (last + turn * (g - from) / (i - from));
                if (g < size) {
                    out[g] = h;
                } else if (g < first + size) {
                    out[g - size] = h;
                }
            }
            last += turn;
            from = i;
        }
        if (closed) {
            float lap = Math.round((last - out[first]) / 360) * 360F;
            for (int i = 0; i < first; i++) {
                out[i] -= lap;
            }
            out[size] = lap;
        } else {
            for (int i = 0; i < first; i++) {
                out[i] = out[first];
            }
            for (int i = from + 1; i < size; i++) {
                out[i] = (float) last;
            }
        }
        return out;
    }

    private static boolean upright(Vec t, float upY) {
        return upY > 0.2F && t.x() * t.x() + t.z() * t.z() > 0.1;
    }

    private static double yaw(Vec t) {
        return Math.toDegrees(Math.atan2(-t.x(), t.z()));
    }

    static void put(float[] values, int i, Vec v) {
        values[3 * i] = (float) v.x();
        values[3 * i + 1] = (float) v.y();
        values[3 * i + 2] = (float) v.z();
    }
}
