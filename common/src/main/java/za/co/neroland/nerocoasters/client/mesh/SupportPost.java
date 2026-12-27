package za.co.neroland.nerocoasters.client.mesh;

import java.util.List;
import java.util.Set;

import org.jetbrains.annotations.Nullable;

import za.co.neroland.nerocoasters.ride.Livery;
import za.co.neroland.nerocoasters.track.Cell;
import za.co.neroland.nerocoasters.track.Support;
import za.co.neroland.nerocoasters.track.TrackPath;
import za.co.neroland.nerocoasters.track.Vec;

/**
 * One support while it is built, into a fine mesh and a plain one.
 *
 * @param base what places are measured from, in the world
 * @param slot the light sample at its foot; the one at its head is the next
 * @param path null for a post of a ride without a track
 * @param hold where it meets the track; null without one
 */
record SupportPost(@Nullable TrackPath path, Support support, Set<Cell> broken, Vec base, int slot, TrackLook track, Look look,
        @Nullable Hold hold) {

    /** Half as thick as a round post, a square one and a wooden one. */
    private static final double ROUND = 0.17;
    private static final double SQUARE = 0.18;
    private static final double LOG = 0.2;
    /** A square post beside the track carries an arm, so it is thicker. */
    private static final double STRONG = 0.24;
    private static final double ARM = 0.08;
    /** The fork starts this far under the track's centre line. */
    private static final double FORK = 1.15;
    /** An arm that reaches over runs this far beyond the spine it holds. */
    private static final double OVER = 0.6;
    /** A post is cut at least this often, so its texture is not drawn out. */
    private static final double PIECE = 2;
    /** Blocks between two collars. */
    private static final int COLLAR = 6;
    /** The legs of a trestle: how far apart at the head, and how much further for each block down, up to a most. */
    private static final double LEG = 1.0;
    private static final double SPLAY = 0.05;
    private static final double SPLAY_MOST = 0.7;
    private static final double LEG_HALF = 0.11;
    /** How far its legs go into the ground, which may be lower there than under its middle. */
    private static final double ROOT = 1.2;
    /** Blocks between two level beams of a trestle. */
    private static final double TIER = 3.6;
    /** A support is taken to hold track that always lies there, unless other track is this much nearer. */
    private static final double ELSEWHERE = 2;
    private static final Vec AHEAD = new Vec(0, 0, -1);

    /** The ways a post is made. */
    private enum Kind {
        ROUND, SQUARE, LOG, TRESTLE
    }

    /** What the supports of a kind of coaster look like: their build and their colours. */
    record Look(Kind kind, int post, int dark, int saddle, int foot) {

        private static final int CONCRETE = 0xFFB9BDC2;

        static Look of(Livery livery) {
            int paint = livery.supports();
            return switch (livery.family()) {
                case STEEL -> {
                    int post = Paint.of(paint, 0xFF6A7280);
                    yield new Look(Kind.ROUND, post, Paint.shade(post, 0.7), TrackLook.LIME, Paint.shade(post, 0.7));
                }
                case MINE_TRAIN -> made(Kind.LOG, Paint.of(paint, 0xFF8E5B34), 0xFF454B55);
                case TIMBER -> made(Kind.TRESTLE, Paint.of(paint, 0xFFE4D8BE), 0xFF454B55);
                case MAG -> made(Kind.SQUARE, Paint.of(paint, 0xFF6B7683), TrackLook.GLOW);
                default -> made(Kind.SQUARE, Paint.of(paint, 0xFFF4F6F8),
                        TrackLook.of(Livery.of(livery.family()).painted(Livery.Coat.TRACK, livery.track())).tie);
            };
        }

        private static Look made(Kind kind, int post, int saddle) {
            return new Look(kind, post, Paint.shade(post, 0.82), saddle, CONCRETE);
        }
    }

    /** Where the support meets the track: the frame of the track there, and the place it is held at. */
    record Hold(double s, Vec along, Vec up, Vec right, Vec at) {
    }

    static SupportPost of(@Nullable TrackPath path, Support support, Set<Cell> broken, Vec base, int slot, TrackLook track, Look look) {
        return new SupportPost(path, support, broken, base, slot, track, look,
                path == null ? null : held(path, support, base, track));
    }

    void build(Mesh near, Mesh far) {
        List<Cell> cells = support.cells();
        // Without a block of its own the fork stands on the ground.
        if (cells.isEmpty()) {
            head(near, far, support.bottom());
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
            if (look.kind == Kind.TRESTLE && !support.reaches()) {
                trestle(near, far, low, top ? Double.NaN : cells.get(to).y() + 1, from == 0);
            } else {
                double high = top ? Math.max(low + 0.1, height()) : cells.get(to).y() + 1;
                post(near, far, low, high, !top || support.reaches() || hold == null);
                if (from == 0) {
                    foot(near);
                }
                if (top) {
                    head(near, far, high);
                }
            }
            from = to + 1;
        }
    }

    /** How high the post itself goes. */
    private double height() {
        if (hold == null) {
            return Math.max(support.top(), support.bottom() + support.cells().size());
        }
        return support.reaches() ? armHeight() + base.y() + STRONG : support.top() - FORK;
    }

    private Vec at(double y) {
        return new Vec(support.x() - base.x(), y - base.y(), support.z() - base.z());
    }

    /** The light sample nearer to this height. */
    private int slot(double y) {
        return y < (support.bottom() + support.top()) / 2 ? slot : slot + 1;
    }

    private void foot(Mesh near) {
        near.slot(slot);
        Vec at = at(support.bottom());
        if (look.kind == Kind.ROUND) {
            near.box(at, CarMesh.RIGHT, Vec.UP, AHEAD, new Vec(-0.38, 0, -0.38), new Vec(0.38, 0.07, 0.38), Skin.METAL,
                    look.foot);
            near.box(at, CarMesh.RIGHT, Vec.UP, AHEAD, new Vec(-0.24, 0.07, -0.24), new Vec(0.24, 0.16, 0.24), Skin.METAL,
                    look.post);
            return;
        }
        near.box(at, CarMesh.RIGHT, Vec.UP, AHEAD, new Vec(-0.48, 0, -0.48), new Vec(0.48, 0.2, 0.48), Skin.STONE, look.foot);
        near.box(at, CarMesh.RIGHT, Vec.UP, AHEAD, new Vec(-0.3, 0.2, -0.3), new Vec(0.3, 0.27, 0.3), Skin.METAL,
                look.kind == Kind.LOG ? look.saddle : look.dark);
    }

    private void post(Mesh near, Mesh far, double low, double high, boolean cut) {
        boolean round = look.kind == Kind.ROUND;
        double half = round ? ROUND : look.kind != Kind.SQUARE ? LOG : support.reaches() ? STRONG : SQUARE;
        Skin skin = look.kind == Kind.SQUARE || round ? Skin.METAL : Skin.WOOD;
        far.tube(at(low), at(high), round ? CarMesh.RIGHT : CarMesh.RIGHT.plus(AHEAD), round ? ROUND : half * Math.sqrt(2), 4,
                slot(low), slot(high), skin, look.post);
        int pieces = Math.max(1, (int) Math.ceil((high - low) / PIECE));
        for (int i = 0; i < pieces; i++) {
            double y0 = low + (high - low) * i / pieces;
            double y1 = low + (high - low) * (i + 1) / pieces;
            if (round) {
                near.tube(at(y0), at(y1), CarMesh.RIGHT, ROUND, 8, slot(y0), slot(y1), skin, look.post);
            } else {
                near.slot(slot((y0 + y1) / 2));
                near.beam(at(y0), at(y1), CarMesh.RIGHT, half, half, skin, look.post, i, false);
            }
        }
        double collar = half + 0.06;
        for (int y = support.bottom() + COLLAR; y < high - 1; y += COLLAR) {
            if (y > low + 0.5) {
                near.slot(slot(y));
                near.box(at(y), CarMesh.RIGHT, Vec.UP, AHEAD, new Vec(-collar, -0.06, -collar),
                        new Vec(collar, 0.06, collar), Skin.METAL, look.kind == Kind.LOG ? look.saddle : look.dark);
            }
        }
        if (cut) {
            near.slot(slot(high));
            Vec up = at(high);
            double r = round ? half * 0.7 : half;
            near.face(up.plus(new Vec(-r, 0, -r)), up.plus(new Vec(r, 0, -r)), up.plus(new Vec(r, 0, r)),
                    up.plus(new Vec(-r, 0, r)), Vec.UP, skin, 6, 6, look.dark);
        }
    }

    /** What joins the post, which ends at {@code high}, to the track. */
    private void head(Mesh near, Mesh far, double high) {
        if (hold == null) {
            return;
        }
        int light = slot + 1;
        near.slot(light);
        far.slot(light);
        if (support.reaches()) {
            arm(near, far);
            return;
        }
        Vec head = at(Math.max(support.bottom(), Math.min(high, support.top() - FORK)));
        if (hold.at.minus(head).length() < 0.05) {
            return;
        }
        switch (look.kind) {
            case ROUND -> fork(near, far, head, light);
            case SQUARE -> stem(near, far, head);
            case LOG -> crossbeam(near, far, head);
            case TRESTLE -> trestle(near, far, support.bottom(), Double.NaN, true);
        }
    }

    /** Two arms from the head of the post to both sides of the spine, and the saddle it lies in. */
    private void fork(Mesh near, Mesh far, Vec head, int light) {
        far.tube(head, hold.at, hold.right, ARM, 3, light, light, Skin.METAL, look.post);
        double half = track.held;
        for (int side = -1; side <= 1; side += 2) {
            Vec end = hold.at.plus(hold.right.times(side * half));
            near.tube(head, end, hold.along, ARM, 6, light, light, Skin.METAL, look.post);
            near.slot(light);
            near.box(end, hold.right, hold.up, hold.along, new Vec(-0.05, -0.05, -0.12), new Vec(0.05, 0.2, 0.12), Skin.METAL,
                    look.saddle);
        }
        near.box(hold.at, hold.right, hold.up, hold.along, new Vec(-half, -0.05, -0.1), new Vec(half, 0, 0.1), Skin.METAL,
                look.dark);
        near.box(head, CarMesh.RIGHT, Vec.UP, AHEAD, new Vec(-0.21, -0.1, -0.21), new Vec(0.21, 0.04, 0.21), Skin.METAL,
                look.dark);
    }

    /** The square post carried on to the track, with a cradle around its spine. */
    private void stem(Mesh near, Mesh far, Vec head) {
        Vec to = hold.at.minus(hold.up.times(0.06));
        near.beam(head.minus(Vec.UP.times(0.04)), to, CarMesh.RIGHT, SQUARE - 0.01, SQUARE - 0.01, Skin.METAL,
                look.post, 3, false);
        far.beam(head, to, CarMesh.RIGHT, SQUARE, SQUARE, Skin.METAL, look.post, 3, false);
        cradle(near, 1);
    }

    /** A plate under the track with a cheek on both sides; {@code way} is -1 when it lies on top. */
    private void cradle(Mesh near, int way) {
        double half = track.held;
        Vec up = hold.up.times(way);
        near.box(hold.at, hold.right, up, hold.along, new Vec(-half, -0.1, -0.17), new Vec(half, -0.005, 0.17), Skin.METAL,
                look.dark);
        for (int side = -1; side <= 1; side += 2) {
            near.box(hold.at.plus(hold.right.times(side * half)), hold.right, up, hold.along, new Vec(-0.035, -0.12, -0.13),
                    new Vec(0.035, 0.14, 0.13), Skin.METAL, look.saddle);
        }
    }

    /** A log across under both rails, held by the post and two short braces. */
    private void crossbeam(Mesh near, Mesh far, Vec head) {
        Vec middle = hold.at.minus(hold.up.times(0.12));
        Vec left = middle.minus(hold.right.times(0.78));
        Vec right = middle.plus(hold.right.times(0.78));
        near.beam(left, right, hold.up, 0.15, 0.12, Skin.WOOD, look.dark, 5, true);
        far.beam(left, right, hold.up, 0.15, 0.12, Skin.WOOD, look.dark, 5, false);
        Vec to = middle.minus(hold.up.times(0.05));
        near.beam(head.minus(Vec.UP.times(0.05)), to, CarMesh.RIGHT, LOG - 0.01, LOG - 0.01, Skin.WOOD, look.post, 9, false);
        far.beam(head, to, CarMesh.RIGHT, LOG, LOG, Skin.WOOD, look.post, 9, false);
        double foot = Math.max(support.bottom() + 0.4, support.top() - FORK - 0.35);
        for (int side = -1; side <= 1; side += 2) {
            near.beam(at(foot), middle.plus(hold.right.times(side * 0.6)), hold.along, 0.08, 0.08, Skin.WOOD, look.dark, side,
                    false);
        }
        near.box(at(foot), CarMesh.RIGHT, Vec.UP, AHEAD, new Vec(-0.23, -0.07, -0.23), new Vec(0.23, 0.07, 0.23), Skin.METAL,
                look.saddle);
    }

    // ---- a post beside the track --------------------------------------------------------------------------------------

    /** How high the arm runs, measured from {@code base}: over a track that trains hang from, under any other. */
    private double armHeight() {
        return hold.at.y() - track.way * OVER;
    }

    /** The arm from the top of the post to right above the track, braced at the post, and down to the spine. */
    private void arm(Mesh near, Mesh far) {
        double y = armHeight();
        Vec top = new Vec(support.x() - base.x(), y, support.z() - base.z());
        Vec over = new Vec(hold.at.x(), y, hold.at.z());
        Vec way = over.minus(top);
        if (way.length() < 0.05) {
            return;
        }
        Vec ahead = way.unit();
        boolean wood = look.kind == Kind.LOG || look.kind == Kind.TRESTLE;
        Skin skin = wood ? Skin.WOOD : Skin.METAL;
        double half = STRONG - 0.04;
        Vec end = over.plus(ahead.times(0.3));
        near.beam(top, end, Vec.UP, half, half, skin, look.post, 2, true);
        far.beam(top, end, Vec.UP, half, half, skin, look.post, 2, true);
        double brace = Math.min(1.1, way.length() * 0.5);
        Vec low = top.minus(Vec.UP.times(brace));
        near.beam(low, top.plus(ahead.times(brace)), ahead.cross(Vec.UP), 0.1, 0.11, skin, look.dark, 4, false);
        near.box(top, CarMesh.RIGHT, Vec.UP, AHEAD, new Vec(-0.29, -0.34, -0.29), new Vec(0.29, -0.24, 0.29), Skin.METAL,
                look.dark);
        Vec to = hold.at.minus(hold.up.times(track.way * 0.06));
        near.beam(over, to, ahead, 0.15, 0.15, skin, look.post, 6, false);
        far.beam(over, to, ahead, 0.15, 0.15, skin, look.post, 6, false);
        cradle(near, track.way);
    }

    // ---- a trestle ------------------------------------------------------------------------------------------------------

    /**
     * Two legs under both sides of the track with level beams and crossed braces between them.
     *
     * @param high  where it is broken off, or not a number when it reaches the track
     * @param foot  whether it stands on the ground
     */
    private void trestle(Mesh near, Mesh far, double low, double high, boolean foot) {
        boolean whole = Double.isNaN(high);
        Vec cap = hold.at.minus(hold.up.times(0.1));
        Vec level = hold.along.cross(Vec.UP).unit();
        // Level beams are counted from the ground, so that a break does not move those that still stand.
        double ground = support.bottom() - base.y();
        double headY = cap.y();
        double bottom = low - base.y() - (foot ? ROOT : 0);
        double splay = Math.min(SPLAY_MOST, SPLAY * (headY - ground));
        Vec[] headAt = new Vec[2];
        Vec[] footAt = new Vec[2];
        for (int i = 0; i < 2; i++) {
            int side = i * 2 - 1;
            headAt[i] = cap.plus(hold.right.times(side * LEG));
            footAt[i] = new Vec(support.x() - base.x(), ground, support.z() - base.z()).plus(level.times(side * (LEG + splay)));
            double top = whole ? headAt[i].y() : high - base.y();
            leg(near, far, footAt[i], headAt[i], bottom, top, hold.along, i);
        }
        near.slot(slot + 1);
        far.slot(slot + 1);
        if (whole) {
            Vec left = cap.minus(hold.right.times(LEG + 0.3));
            Vec right = cap.plus(hold.right.times(LEG + 0.3));
            near.beam(left, right, hold.up, 0.13, 0.1, Skin.WOOD, look.dark, 1, true);
            far.beam(left, right, hold.up, 0.13, 0.1, Skin.WOOD, look.dark, 1, false);
        }
        lattice(near, far, footAt, headAt, whole ? Math.min(headAt[0].y(), headAt[1].y()) : high - base.y(),
                Math.max(ground, low - base.y()), hold.along);
        if (whole && headY - Math.max(ground, low - base.y()) > 1.6) {
            knees(near, far, footAt, headAt);
        }
    }

    /** Where a leg is at this height; beyond its ends it goes on straight. */
    private static Vec on(Vec foot, Vec head, double y) {
        double rise = head.y() - foot.y();
        return Math.abs(rise) < 0.05 ? new Vec(head.x(), y, head.z())
                : foot.plus(head.minus(foot).times((y - foot.y()) / rise));
    }

    private void leg(Mesh near, Mesh far, Vec foot, Vec head, double low, double high, Vec along, int piece) {
        if (high - low < 0.05) {
            return;
        }
        far.slot(slot);
        far.beam(on(foot, head, low), on(foot, head, high), along, LEG_HALF, LEG_HALF, Skin.WOOD, look.post, piece, false);
        int pieces = Math.max(1, (int) Math.ceil((high - low) / PIECE));
        for (int i = 0; i < pieces; i++) {
            double y0 = low + (high - low) * i / pieces;
            double y1 = low + (high - low) * (i + 1) / pieces;
            near.slot(slot((y0 + y1) / 2 + base.y()));
            near.beam(on(foot, head, y0), on(foot, head, y1), along, LEG_HALF, LEG_HALF, Skin.WOOD, look.post, piece + 2 * i,
                    i == pieces - 1);
        }
    }

    /** Level beams between the legs, and crossed braces in every field that is whole. */
    private void lattice(Mesh near, Mesh far, Vec[] foot, Vec[] head, double high, double low, Vec along) {
        double ground = foot[0].y();
        double tall = Math.min(head[0].y(), head[1].y()) - ground;
        if (tall < 1.2) {
            return;
        }
        int tiers = Math.max(1, (int) Math.round((tall - 0.35) / TIER));
        double each = (tall - 0.35) / tiers;
        for (int i = 0; i < tiers; i++) {
            double y0 = ground + 0.25 + each * i;
            double y1 = y0 + each;
            if (y0 < low || i < tiers - 1 && y1 > high || i == tiers - 1 && high < y1 - 0.2) {
                continue;
            }
            int light = slot((y0 + y1) / 2 + base.y());
            near.slot(light);
            far.slot(light);
            // The braces lie on the two faces of the legs, so they pass each other.
            Vec front = along.without(Vec.UP).unit().times(LEG_HALF + 0.03);
            Vec a = on(foot[0], head[0], y0 + 0.1);
            Vec b = on(foot[1], head[1], y1 - 0.12);
            Vec c = on(foot[1], head[1], y0 + 0.1);
            Vec d = on(foot[0], head[0], y1 - 0.12);
            near.beam(a.plus(front), b.plus(front), front, 0.075, 0.035, Skin.WOOD, look.dark, i, true);
            near.beam(c.minus(front), d.minus(front), front, 0.075, 0.035, Skin.WOOD, look.dark, i + 3, true);
            far.beam(a, b, front, 0.075, 0.035, Skin.WOOD, look.dark, i, false);
            far.beam(c, d, front, 0.075, 0.035, Skin.WOOD, look.dark, i, false);
            if (i > 0) {
                Vec left = on(foot[0], head[0], y0);
                Vec right = on(foot[1], head[1], y0);
                Vec more = right.minus(left).unit().times(0.2);
                near.beam(left.minus(more), right.plus(more), Vec.UP, 0.07, 0.09, Skin.WOOD, look.post, i + 5, true);
            }
        }
    }

    /** Braces from the legs forwards and back to the track. */
    private void knees(Mesh near, Mesh far, Vec[] foot, Vec[] head) {
        for (int ahead = -1; ahead <= 1; ahead += 2) {
            double s = hold.s + ahead * Math.min(2.4, head[0].y() - foot[0].y());
            if (!path.closed() && (s < 0 || s > path.length())
                    || path.sectionAt(s).moves() || broken.contains(Cell.of(path.position(path.onTrack(s))))) {
                continue;
            }
            Vec up = path.up(s);
            Vec right = path.direction(s).cross(up);
            Vec under = path.position(s).minus(base).minus(up.times(track.hold));
            for (int i = 0; i < 2; i++) {
                Vec from = on(foot[i], head[i], Math.max(foot[i].y() + 0.3, head[i].y() - 2.2));
                Vec to = under.plus(right.times((i * 2 - 1) * (LEG - 0.02)));
                near.beam(from, to, hold.right, 0.07, 0.06, Skin.WOOD, look.dark, i + 7, false);
                far.beam(from, to, hold.right, 0.07, 0.06, Skin.WOOD, look.dark, i + 7, false);
            }
        }
    }

    // ---- the track ---------------------------------------------------------------------------------------------------------

    private static Hold held(TrackPath path, Support support, Vec base, TrackLook track) {
        double s = nearest(path, support);
        Vec up = path.up(s);
        Vec along = path.direction(s);
        // A track that trains hang from is held from above, unless the post stands under it after all.
        double away = track.way < 0 && !support.reaches() ? 0.15 : track.way * track.hold;
        return new Hold(s, along, up, along.cross(up), path.position(s).minus(base).minus(up.times(away)));
    }

    /** The place along the track this support holds. */
    private static double nearest(TrackPath path, Support support) {
        Vec top = new Vec(support.toX(), support.top(), support.toZ()).minus(path.origin());
        int best = 0;
        double least = Double.MAX_VALUE;
        for (int i = 0; i < path.size(); i++) {
            double far = path.localOf(i).minus(top).length();
            double s = i * path.step();
            if (path.sectionOf(i).moves() || path.spurs().stream().anyMatch(spur -> s > spur.end() && s < spur.leave())) {
                far += ELSEWHERE;
            }
            if (far < least) {
                least = far;
                best = i;
            }
        }
        return best * path.step();
    }
}
