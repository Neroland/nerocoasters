package za.co.neroland.nerocoasters.client.mesh;

import java.util.ArrayList;
import java.util.List;

import za.co.neroland.nerocoasters.track.Section;
import za.co.neroland.nerocoasters.track.Support;
import za.co.neroland.nerocoasters.track.TrackPath;
import za.co.neroland.nerocoasters.track.Vec;

/**
 * A ride drawn as a line, for the little model above a Ride Designer and the picture in its screen. Everything is
 * measured from the middle of the ride at the height of its lowest point.
 *
 * @param points  the line, x, y and z of each point
 * @param colours the colour of the line from each point on
 * @param nodes   the place of each node, as in {@code points}
 * @param posts   four numbers a support: x, z, its foot and its top
 * @param stalled where a train stopped, or an empty array
 * @param reach   how far the furthest point is from the middle, level
 * @param height  how high the highest point is
 */
public record RideLines(float[] points, int[] colours, float[] nodes, float[] posts, float[] stalled, double reach,
        double height) {

    /** The most points a line is made of, whatever the ride's length. */
    static final int MOST = 640;
    /** Without forces: plain track, and what is driven. */
    private static final int PLAIN = 0xFFD5DBE2;
    private static final int STATION = 0xFFC8F02E;
    private static final int LIFT = 0xFFFFC95C;
    private static final int BRAKE = 0xFFFF7A6E;
    private static final int LAUNCH = 0xFF57D9F2;
    private static final int BOOSTER = 0xFF4F9BFF;
    private static final int BLOCK = 0xFFE0455F;
    private static final int PAUSE = 0xFFFFE08A;
    private static final int CABLE = 0xFFFF9F43;
    private static final int DROP = 0xFFB57BFF;
    private static final int TURNTABLE = 0xFFD07BFF;
    private static final int TRANSFER = 0xFF9AA7FF;
    private static final int SPUR = 0xFF8FA0B0;
    /** The way a piece of track moves, between the two places it joins. */
    private static final int MOVES = 0xFF6F7A88;
    /** How close to a break in the line the last point before it is. */
    private static final double SEAM = 1.0E-6;

    /**
     * @param seat      as in a plan; empty: the sections show instead
     * @param stalledAt in blocks from the first node; NaN when no train stopped
     */
    public static RideLines of(TrackPath path, short[] seat, List<Support> supports, double stalledAt) {
        double sharp = 6;
        List<Double> at = places(path, sharp);
        while (at.size() > MOST) {
            sharp *= 1.4;
            at = places(path, sharp);
        }
        Vec low = path.position(0);
        Vec high = low;
        Vec[] line = new Vec[at.size()];
        for (int i = 0; i < line.length; i++) {
            Vec p = path.origin().plus(path.local(at.get(i)));
            line[i] = p;
            low = new Vec(Math.min(low.x(), p.x()), Math.min(low.y(), p.y()), Math.min(low.z(), p.z()));
            high = new Vec(Math.max(high.x(), p.x()), Math.max(high.y(), p.y()), Math.max(high.z(), p.z()));
        }
        Vec middle = new Vec((low.x() + high.x()) / 2, low.y(), (low.z() + high.z()) / 2);
        float[] points = new float[line.length * 3];
        int[] colours = new int[line.length];
        double reach = 1;
        double[] seams = path.seams();
        for (int i = 0; i < line.length; i++) {
            Vec p = line[i].minus(middle);
            put(points, i, p);
            colours[i] = jumps(seams, at.get(i), path.length()) ? MOVES
                    : SeatColour.at(seat, at.get(i), section(path.sectionAt(at.get(i))));
            reach = Math.max(reach, Math.hypot(p.x(), p.z()));
        }
        float[] nodes = new float[path.nodes() * 3];
        for (int i = 0; i < path.nodes(); i++) {
            put(nodes, i, path.position(path.nodeAt(i)).minus(middle));
        }
        float[] posts = new float[supports.size() * 4];
        for (int i = 0; i < supports.size(); i++) {
            Support support = supports.get(i);
            posts[i * 4] = (float) (support.x() - middle.x());
            posts[i * 4 + 1] = (float) (support.z() - middle.z());
            posts[i * 4 + 2] = (float) (support.bottom() - middle.y());
            posts[i * 4 + 3] = (float) (support.top() - middle.y());
        }
        float[] stalled = new float[Double.isNaN(stalledAt) ? 0 : 3];
        if (stalled.length > 0) {
            put(stalled, 0, path.position(stalledAt).minus(middle));
        }
        return new RideLines(points, colours, nodes, posts, stalled, reach, high.y() - low.y());
    }

    private static void put(float[] out, int i, Vec p) {
        out[i * 3] = (float) p.x();
        out[i * 3 + 1] = (float) p.y();
        out[i * 3 + 2] = (float) p.z();
    }

    private static int section(Section section) {
        return switch (section) {
            case STATION -> STATION;
            case LIFT -> LIFT;
            case BRAKE -> BRAKE;
            case LAUNCH -> LAUNCH;
            case BOOSTER -> BOOSTER;
            case BLOCK -> BLOCK;
            case PAUSE -> PAUSE;
            case CABLE -> CABLE;
            case DROP -> DROP;
            case TURNTABLE -> TURNTABLE;
            case TRANSFER -> TRANSFER;
            case SPUR -> SPUR;
            default -> PLAIN;
        };
    }

    /** Whether the line breaks off right after {@code s}. */
    private static boolean jumps(double[] seams, double s, double length) {
        for (double seam : seams) {
            double on = (seam < SEAM ? length : seam) - s;
            if (on > 0 && on < 2 * SEAM) {
                return true;
            }
        }
        return false;
    }

    /** Points close enough that no piece turns by more than {@code sharp} degrees, and both sides of every break. */
    private static List<Double> places(TrackPath path, double sharp) {
        double straight = Math.cos(Math.toRadians(sharp));
        double longest = Math.max(4, path.length() / 200);
        List<Double> out = new ArrayList<>();
        out.add(0.0);
        double from = 0;
        double[] seams = path.seams();
        int next = 0;
        while (next < seams.length && seams[next] < SEAM) {
            next++;
        }
        for (double s = path.step(); s < path.length() - 1.0E-6; s += path.step()) {
            if (next < seams.length && s > seams[next] - SEAM) {
                double seam = seams[next++];
                out.add(seam - SEAM);
                out.add(seam);
                from = seam;
                continue;
            }
            if (s - from > longest || path.direction(s).dot(path.direction(from)) < straight
                    || path.sectionAt(s) != path.sectionAt(from + 1.0E-6)) {
                out.add(s);
                from = s;
            }
        }
        for (; next < seams.length; next++) {
            out.add(seams[next] - SEAM);
            if (seams[next] < path.length() - SEAM) {
                out.add(seams[next]);
            }
        }
        if (path.closed() && seams.length > 0 && seams[0] < SEAM) {
            out.add(path.length() - SEAM);
        }
        out.add(path.length());
        return out;
    }

    /** The line as thin glowing bars that fit a space {@code size} wide and high, standing on 0. */
    public Mesh model(double size) {
        double scale = Math.min(size / (2 * reach), size / Math.max(1, height));
        Mesh mesh = new Mesh();
        Vec last = point(0).times(scale);
        for (int i = 1; i < colours.length; i++) {
            Vec next = point(i).times(scale);
            if (next.minus(last).length() > 1.0E-4) {
                glow(mesh, last, next, 0.009, colours[i - 1]);
                last = next;
            }
        }
        int each = Math.max(1, posts.length / 4 / 96);
        for (int i = 0; i + 3 < posts.length; i += 4 * each) {
            // Only what is above the model's own floor: its lowest track.
            double foot = Math.max(0, posts[i + 2]);
            if (posts[i + 3] - foot > 0.5) {
                glow(mesh, new Vec(posts[i], foot, posts[i + 1]).times(scale),
                        new Vec(posts[i], posts[i + 3], posts[i + 1]).times(scale), 0.003, 0xFF6F8A94);
            }
        }
        return mesh.trim();
    }

    private Vec point(int i) {
        return new Vec(points[i * 3], points[i * 3 + 1], points[i * 3 + 2]);
    }

    /** A bar that is as bright from every side: all its normals point up. */
    private static void glow(Mesh mesh, Vec from, Vec to, double half, int colour) {
        Vec along = to.minus(from).unit();
        Vec u = (Math.abs(along.y()) > 0.9 ? CarMesh.RIGHT : Vec.UP).without(along).unit().times(half);
        Vec r = along.cross(u);
        Vec[] corner = {r.plus(u), u.minus(r), r.times(-1).minus(u), r.minus(u)};
        for (int i = 0; i < 4; i++) {
            Vec a = corner[i];
            Vec b = corner[(i + 1) % 4];
            Vec[] c = {from.plus(a), from.plus(b), to.plus(b), to.plus(a)};
            boolean turns = Mesh.turnsTo(c[0], c[1], c[2], c[3], a.plus(b));
            for (int k = 0; k < 4; k++) {
                mesh.vertex(c[turns ? k : 3 - k], Skin.METAL.u(32), Skin.METAL.v(32), Vec.UP, colour);
            }
        }
    }
}
