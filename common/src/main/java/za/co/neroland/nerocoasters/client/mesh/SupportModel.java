package za.co.neroland.nerocoasters.client.mesh;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;

import org.jetbrains.annotations.Nullable;

import za.co.neroland.nerocoasters.track.Cell;
import za.co.neroland.nerocoasters.track.Support;
import za.co.neroland.nerocoasters.track.TrackPath;
import za.co.neroland.nerocoasters.track.Vec;

/**
 * The supports of a ride: steel posts on a foot plate, each with a fork that holds the track by its spine. A few make a
 * group that is drawn together, near by with everything and far away as plain posts. Slow to build, so never on the
 * render thread.
 */
public final class SupportModel {

    /** Supports to a group. */
    static final int TOGETHER = 16;
    private static final double NEAR = 72;
    private static final double POST = 0.17;
    private static final double ARM = 0.08;
    /** The fork starts this far under the track's centre line. */
    private static final double FORK = 1.15;
    /** Half as wide as the fork is at the spine. */
    private static final double SADDLE = 0.24;
    /** A post is cut at least this often, so its texture is not drawn out. */
    private static final double PIECE = 2;
    /** Blocks between two collars. */
    private static final int COLLAR = 6;
    private static final int GRAPHITE = 0xFF6A7280;
    private static final int DARK = 0xFF4A505B;
    private static final int LIME = 0xFFC8F02E;

    private final Group[] groups;

    private SupportModel(Group[] groups) {
        this.groups = groups;
    }

    /** @param broken blocks of supports that are not there */
    public static SupportModel build(TrackPath path, List<Support> supports, Set<Cell> broken) {
        List<Group> out = new ArrayList<>();
        for (int i = 0; i < supports.size(); i += TOGETHER) {
            out.add(new Group(path, supports.subList(i, Math.min(supports.size(), i + TOGETHER)), broken));
        }
        return new SupportModel(out.toArray(Group[]::new));
    }

    public Group[] groups() {
        return groups;
    }

    /** Some supports beside each other. */
    public static final class Group {

        private final Vec middle;
        private final double radius;
        private final Vec[] samples;
        private final Mesh near;
        private final Mesh far;
        /** One light value for each sample; null until it was looked up. The caller keeps it. */
        public int @Nullable [] light;

        private Group(TrackPath path, List<Support> supports, Set<Cell> broken) {
            Vec sum = Vec.ZERO;
            for (Support support : supports) {
                sum = sum.plus(new Vec(support.x(), (support.bottom() + support.top()) / 2, support.z()));
            }
            middle = sum.times(1.0 / supports.size());
            samples = new Vec[supports.size() * 2];
            Mesh fine = new Mesh();
            Mesh plain = new Mesh();
            double most = 0;
            for (int i = 0; i < supports.size(); i++) {
                Support support = supports.get(i);
                samples[2 * i] = new Vec(support.x(), support.bottom() + 0.5, support.z());
                samples[2 * i + 1] = new Vec(support.x(), support.top() - 0.5, support.z());
                most = Math.max(most, Math.max(samples[2 * i].minus(middle).length(),
                        samples[2 * i + 1].minus(middle).length()));
                new Post(path, support, broken, middle, 2 * i).build(fine, plain);
            }
            radius = most + 2;
            near = fine.trim();
            far = plain.trim();
        }

        /** In the world. */
        public Vec middle() {
            return middle;
        }

        public double radius() {
            return radius;
        }

        public int samples() {
            return samples.length;
        }

        /** The place of a light sample in the world. */
        public Vec sample(int i) {
            return samples[i];
        }

        public Mesh look(double away) {
            return away < NEAR ? near : far;
        }
    }

    /** One support while it is built. */
    private record Post(TrackPath path, Support support, Set<Cell> broken, Vec base, int slot) {

        void build(Mesh near, Mesh far) {
            List<Cell> cells = support.cells();
            // Without a block of its own the fork stands on the ground.
            if (cells.isEmpty()) {
                fork(near, far);
                return;
            }
            int from = 0;
            while (from < cells.size()) {
                if (broken.contains(cells.get(from))) {
                    from++;
                    continue;
                }
                int to = from;
                while (to + 1 < cells.size() && !broken.contains(cells.get(to + 1))) {
                    to++;
                }
                boolean top = to == cells.size() - 1;
                double low = cells.get(from).y();
                double high = top ? Math.max(low + 0.1, support.top() - FORK) : cells.get(to).y() + 1;
                post(near, far, low, high, !top);
                if (from == 0) {
                    near.slot(slot);
                    near.box(at(low), CarMesh.RIGHT, Vec.UP, new Vec(0, 0, -1), new Vec(-0.38, 0, -0.38),
                            new Vec(0.38, 0.07, 0.38), Skin.METAL, DARK);
                    near.box(at(low), CarMesh.RIGHT, Vec.UP, new Vec(0, 0, -1), new Vec(-0.24, 0.07, -0.24),
                            new Vec(0.24, 0.16, 0.24), Skin.METAL, GRAPHITE);
                }
                if (top) {
                    fork(near, far);
                }
                from = to + 1;
            }
        }

        private Vec at(double y) {
            return new Vec(support.x() - base.x(), y - base.y(), support.z() - base.z());
        }

        /** The light sample nearer to this height. */
        private int slot(double y) {
            return y < (support.bottom() + support.top()) / 2 ? slot : slot + 1;
        }

        private void post(Mesh near, Mesh far, double low, double high, boolean cut) {
            far.tube(at(low), at(high), CarMesh.RIGHT, POST, 4, slot(low), slot(high), Skin.METAL, GRAPHITE);
            int pieces = Math.max(1, (int) Math.ceil((high - low) / PIECE));
            for (int i = 0; i < pieces; i++) {
                double y0 = low + (high - low) * i / pieces;
                double y1 = low + (high - low) * (i + 1) / pieces;
                near.tube(at(y0), at(y1), CarMesh.RIGHT, POST, 8, slot(y0), slot(y1), Skin.METAL, GRAPHITE);
            }
            for (int y = support.bottom() + COLLAR; y < high - 1; y += COLLAR) {
                if (y > low + 0.5) {
                    near.slot(slot(y));
                    near.box(at(y), CarMesh.RIGHT, Vec.UP, new Vec(0, 0, -1), new Vec(-0.23, -0.06, -0.23),
                            new Vec(0.23, 0.06, 0.23), Skin.METAL, DARK);
                }
            }
            if (cut) {
                near.slot(slot(high));
                Vec up = at(high);
                double r = POST * 0.7;
                near.face(up.plus(new Vec(-r, 0, -r)), up.plus(new Vec(r, 0, -r)), up.plus(new Vec(r, 0, r)),
                        up.plus(new Vec(-r, 0, r)), Vec.UP, Skin.METAL, 6, 6, DARK);
            }
        }

        /** Two arms from the head of the post to both sides of the spine, and the saddle it lies in. */
        private void fork(Mesh near, Mesh far) {
            Vec head = at(Math.max(support.bottom(), support.top() - FORK));
            double s = nearest();
            Vec up = path.up(s);
            Vec right = path.direction(s).cross(up);
            Vec spine = path.position(s).minus(base).minus(up.times(TrackMesh.SPINE_DROP + TrackMesh.SPINE));
            if (spine.minus(head).length() < 0.05) {
                return;
            }
            int light = slot + 1;
            far.tube(head, spine, right, ARM, 3, light, light, Skin.METAL, GRAPHITE);
            for (int side = -1; side <= 1; side += 2) {
                Vec end = spine.plus(right.times(side * SADDLE));
                near.tube(head, end, path.direction(s), ARM, 6, light, light, Skin.METAL, GRAPHITE);
                near.slot(light);
                near.box(end, right, up, path.direction(s), new Vec(-0.05, -0.05, -0.12), new Vec(0.05, 0.2, 0.12),
                        Skin.METAL, LIME);
            }
            near.box(spine, right, up, path.direction(s), new Vec(-SADDLE, -0.05, -0.1), new Vec(SADDLE, 0, 0.1),
                    Skin.METAL, DARK);
            near.box(head, CarMesh.RIGHT, Vec.UP, new Vec(0, 0, -1), new Vec(-0.21, -0.1, -0.21),
                    new Vec(0.21, 0.04, 0.21), Skin.METAL, DARK);
        }

        /** The place along the track this support holds. */
        private double nearest() {
            Vec top = new Vec(support.x(), support.top(), support.z()).minus(path.origin());
            int best = 0;
            double least = Double.MAX_VALUE;
            for (int i = 0; i < path.size(); i++) {
                Vec way = path.localOf(i).minus(top);
                double far = way.dot(way);
                if (far < least) {
                    least = far;
                    best = i;
                }
            }
            return best * path.step();
        }
    }
}
