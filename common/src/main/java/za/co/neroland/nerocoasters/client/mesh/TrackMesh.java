package za.co.neroland.nerocoasters.client.mesh;

import java.util.ArrayList;
import java.util.BitSet;
import java.util.Collection;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import org.jetbrains.annotations.Nullable;

import za.co.neroland.nerocoasters.track.Cell;
import za.co.neroland.nerocoasters.track.Section;
import za.co.neroland.nerocoasters.track.TrackPath;
import za.co.neroland.nerocoasters.track.Vec;

/** Builds what steel track looks like, stretch by stretch. Plain Java, for any thread. */
public final class TrackMesh {

    /** How finely a stretch is drawn. */
    public enum Detail {
        NEAR(6, 8, 1.5, 4),
        MIDDLE(4, 6, 2, 7),
        FAR(3, 3, 4, 14);

        final int railSides;
        final int spineSides;
        final double longest;
        final double sharpest;

        Detail(int railSides, int spineSides, double longest, double degrees) {
            this.railSides = railSides;
            this.spineSides = spineSides;
            this.longest = longest;
            this.sharpest = Math.cos(Math.toRadians(degrees));
        }
    }

    /** A colour for each place along the track. */
    public interface Tint {
        int at(double s);
    }

    /**
     * How a whole track is to look.
     *
     * @param tint   what colour the rails have where; null for steel
     * @param torn   whether an end where track is missing is bent and torn, rather than cleanly cut
     * @param finest the finest a stretch is ever drawn
     */
    public record Style(@Nullable Tint tint, boolean torn, Detail finest) {

        /** A ride as it stands. */
        public static final Style STANDING = new Style(null, true, Detail.NEAR);
        /** A ride being laid: what is not there yet is not broken. */
        public static final Style LAYING = new Style(null, false, Detail.NEAR);
    }

    /** About how long a stretch is. */
    public static final double STRETCH = 16;
    /** Blocks between two light samples. */
    public static final double LIGHT_EVERY = 2;

    /** Where the rails run: this far to each side, and this far under the centre line. */
    public static final double GAUGE = 0.45;
    static final double RAIL_DROP = 0.08;
    static final double RAIL = 0.07;
    static final double SPINE_DROP = 0.42;
    static final double SPINE = 0.14;
    /** The furthest any part reaches from the centre line. */
    static final double REACH = 2.2;

    private static final int STEEL = 0xFFC3CAD2;
    private static final int GRAPHITE = 0xFF59616C;
    private static final int LIME = 0xFFC8F02E;
    private static final int DARK = 0xFF7D8590;
    private static final int WHITE = 0xFFFFFFFF;

    private final TrackPath path;
    private final BitSet gone;
    private final double from;
    private final double to;
    private final Detail detail;
    private final Vec base;
    private final Style style;
    private final Mesh mesh = new Mesh();
    private final Mesh chain = new Mesh();

    /** One stretch: its track, and the chain that can move apart from it. */
    public record Built(Mesh track, Mesh chain) {
    }

    /** One cross-section of the track. */
    private record Ring(double s, Vec at, Vec along, Vec up, Vec right) {

        Vec point(double x, double y) {
            return at.plus(right.times(x)).plus(up.times(y));
        }
    }

    private TrackMesh(TrackPath path, BitSet gone, double from, double to, Detail detail, Vec base,
            Style style) {
        this.path = path;
        this.gone = gone;
        this.from = from;
        this.to = to;
        this.detail = detail;
        this.base = base;
        this.style = style;
    }

    /**
     * The track from {@code from} to {@code to}, with places measured from {@code base}, which itself is measured from
     * the track's origin.
     */
    public static Built build(TrackPath path, BitSet gone, double from, double to, Detail detail, Vec base) {
        return build(path, gone, from, to, detail, base, Style.STANDING);
    }

    public static Built build(TrackPath path, BitSet gone, double from, double to, Detail detail, Vec base,
            Style style) {
        return new TrackMesh(path, gone, from, to, detail, base, style).build();
    }

    /** The distances at which the stretches of a track start, and its length at the end. */
    public static double[] stretches(TrackPath path) {
        int count = Math.max(1, (int) Math.round(path.length() / STRETCH));
        double[] at = new double[count + 1];
        for (int i = 0; i <= count; i++) {
            at[i] = path.length() * i / count;
        }
        return at;
    }

    /** How many light samples a stretch takes. */
    public static int slots(double from, double to) {
        return (int) ((to - from) / LIGHT_EVERY) + 1;
    }

    /** The samples of the track that are not there, because a block of it within a block of them is broken. */
    public static BitSet gone(TrackPath path, Collection<Cell> broken) {
        BitSet out = new BitSet(path.size());
        if (broken.isEmpty()) {
            return out;
        }
        Set<Cell> cells = new HashSet<>(broken);
        for (int i = 0; i < path.size(); i++) {
            Vec at = path.origin().plus(path.localOf(i));
            Cell cell = Cell.of(at);
            for (int n = 0; n < 27 && !out.get(i); n++) {
                Cell near = new Cell(cell.x() + n % 3 - 1, cell.y() + n / 3 % 3 - 1, cell.z() + n / 9 - 1);
                out.set(i, cells.contains(near)
                        && new Vec(near.x() + 0.5, near.y() + 0.5, near.z() + 0.5).minus(at).length() < 1);
            }
        }
        return out;
    }

    private Built build() {
        List<Ring> run = new ArrayList<>();
        double s = from;
        while (true) {
            if (gone.get(path.index(Math.min(s, path.length() - 1.0E-6)))) {
                run(run, true);
                run.clear();
                if (s >= to) {
                    break;
                }
                s = Math.min(to, s + path.step());
                continue;
            }
            run.add(ring(s));
            if (s >= to) {
                run(run, false);
                break;
            }
            s = next(s);
        }
        return new Built(mesh.trim(), chain.trim());
    }

    /** The next cross-section: as far on as the track stays nearly straight, whole and in one section. */
    private double next(double s) {
        Ring here = ring(s);
        Section section = path.sectionAt(s + 1.0E-6);
        double at = s;
        while (true) {
            double further = at + path.step();
            if (further >= to - path.step() / 2) {
                further = to;
            }
            boolean bends = path.direction(further).dot(here.along) < detail.sharpest
                    || path.up(further).dot(here.up) < detail.sharpest;
            if (at > s && (bends || further - s > detail.longest)) {
                return at;
            }
            if (at > s && gone.get(path.index(Math.min(further, path.length() - 1.0E-6)))) {
                return at;
            }
            if (further >= to || gone.get(path.index(further)) || path.sectionAt(further + 1.0E-6) != section) {
                return further;
            }
            at = further;
        }
    }

    private Ring ring(double s) {
        Vec along = path.direction(s);
        Vec up = path.up(s);
        // Not wrapped: the end of a closed track is its start again.
        return new Ring(s, path.local(s).minus(base), along, up, along.cross(up));
    }

    private void slot(Ring ring) {
        mesh.slot((int) ((ring.s - from) / LIGHT_EVERY));
        chain.slot((int) ((ring.s - from) / LIGHT_EVERY));
    }

    /** A whole piece of track through these rings. */
    private void run(List<Ring> rings, boolean broken) {
        if (rings.isEmpty()) {
            return;
        }
        Ring first = rings.get(0);
        Ring last = rings.get(rings.size() - 1);
        boolean brokenBefore = first.s > from || atOpenStart(first);
        boolean brokenAfter = broken || atOpenEnd(last);
        for (int i = 0; i + 1 < rings.size(); i++) {
            Ring a = rings.get(i);
            Ring b = rings.get(i + 1);
            int before = style.tint == null ? STEEL : style.tint.at(a.s);
            int after = style.tint == null ? STEEL : style.tint.at(b.s);
            for (int side = -1; side <= 1; side += 2) {
                tube(a, b, side * GAUGE, -RAIL_DROP, RAIL, detail.railSides, Skin.RAIL, before, after);
            }
            tube(a, b, 0, -SPINE_DROP, SPINE, detail.spineSides, Skin.METAL, GRAPHITE, GRAPHITE);
            section(a, b);
        }
        if (detail != Detail.FAR) {
            ties(first.s, last.s);
            if (brokenBefore) {
                stubs(first, -1, style.torn && (first.s > from || path.closed()));
            }
            if (brokenAfter) {
                stubs(last, 1, style.torn && (broken || path.closed()));
            }
        }
    }

    /** Whether the track ends here: nothing joins the start of an open track. */
    private boolean atOpenStart(Ring ring) {
        return ring.s <= 0 && (!path.closed() || gone.get(path.size() - 1));
    }

    private boolean atOpenEnd(Ring ring) {
        return ring.s >= path.length() - 1.0E-6 && (!path.closed() || gone.get(0));
    }

    private void tube(Ring a, Ring b, double x, double y, double radius, int sides, Skin skin, int before,
            int after) {
        double length = (b.s - a.s) * Skin.SCALE;
        for (int k = 0; k < sides; k++) {
            // A flat side never points straight up, so a rail catches the light like a round one.
            double t0 = 2 * Math.PI * k / sides + Math.PI / 2;
            double t1 = 2 * Math.PI * (k + 1) / sides + Math.PI / 2;
            Vec na0 = a.right.times(Math.cos(t0)).plus(a.up.times(Math.sin(t0)));
            Vec na1 = a.right.times(Math.cos(t1)).plus(a.up.times(Math.sin(t1)));
            Vec nb0 = b.right.times(Math.cos(t0)).plus(b.up.times(Math.sin(t0)));
            Vec nb1 = b.right.times(Math.cos(t1)).plus(b.up.times(Math.sin(t1)));
            Vec ca = a.point(x, y);
            Vec cb = b.point(x, y);
            float u0 = skin.u((double) skin.width * k / sides);
            float u1 = skin.u((double) skin.width * (k + 1) / sides);
            float v0 = skin.v(0);
            float v1 = skin.v(length);
            // Along, then around from right to up, runs anticlockwise from outside.
            slot(a);
            mesh.vertex(ca.plus(na0.times(radius)), u0, v0, na0, before);
            slot(b);
            mesh.vertex(cb.plus(nb0.times(radius)), u0, v1, nb0, after);
            mesh.vertex(cb.plus(nb1.times(radius)), u1, v1, nb1, after);
            slot(a);
            mesh.vertex(ca.plus(na1.times(radius)), u1, v0, na1, before);
        }
    }

    /** The rails from the spine: one tie to about every block. */
    private void ties(double start, double end) {
        int count = end - start < 0.3 ? 0 : Math.max(1, (int) Math.round(end - start));
        for (int i = 0; i < count; i++) {
            Ring r = ring(start + (end - start) * (i + 0.5) / count);
            slot(r);
            if (detail == Detail.NEAR) {
                Vec foot = r.point(0, -SPINE_DROP);
                for (int side = -1; side <= 1; side += 2) {
                    mesh.bar(foot.plus(r.right.times(side * SPINE * 0.5)), r.point(side * GAUGE, -RAIL_DROP), r.along,
                            0.045, Skin.METAL, GRAPHITE);
                }
                mesh.bar(r.point(-GAUGE, -RAIL_DROP - 0.05), r.point(GAUGE, -RAIL_DROP - 0.05), r.up, 0.035,
                        Skin.METAL, GRAPHITE);
            } else {
                Vec a = r.point(-GAUGE, -RAIL_DROP);
                Vec b = r.point(GAUGE, -RAIL_DROP);
                Vec c = r.point(SPINE, -SPINE_DROP);
                Vec d = r.point(-SPINE, -SPINE_DROP);
                mesh.face(a, b, c, d, r.along, Skin.METAL, 20, 8, GRAPHITE);
                mesh.face(a, b, c, d, r.along.times(-1), Skin.METAL, 20, 8, GRAPHITE);
            }
        }
    }

    /** Torn rail ends, bent down and out, or the plain cut ends of a track that simply stops. */
    private void stubs(Ring end, int way, boolean torn) {
        Vec out = end.along.times(way);
        for (int side = -1; side <= 1; side += 2) {
            Vec a = end.point(side * GAUGE, -RAIL_DROP);
            slot(end);
            if (!torn) {
                cap(a, end, out, RAIL);
                continue;
            }
            Vec b = a.plus(out.times(0.28)).minus(end.up.times(0.05)).plus(end.right.times(side * 0.03));
            Vec c = a.plus(out.times(0.46)).minus(end.up.times(side > 0 ? 0.24 : 0.15))
                    .plus(end.right.times(side * 0.13));
            mesh.bar(a, b, end.up, RAIL * 0.85, Skin.RAIL, STEEL);
            mesh.bar(b, c, end.up, RAIL * 0.7, Skin.RAIL, DARK);
            cap(c, end, c.minus(b).unit(), RAIL * 0.7);
        }
        cap(end.point(0, -SPINE_DROP), end, out, SPINE);
    }

    private void cap(Vec at, Ring end, Vec out, double radius) {
        Vec up = end.up.without(out).unit().times(radius * 0.85);
        Vec right = out.cross(up);
        mesh.face(at.minus(right).minus(up), at.plus(right).minus(up), at.plus(right).plus(up),
                at.minus(right).plus(up), out, Skin.METAL, 4, 4, GRAPHITE);
    }

    // ---- what a section adds ------------------------------------------------------------------------------------

    private void section(Ring a, Ring b) {
        switch (path.sectionAt((a.s + b.s) / 2)) {
            case STATION -> station(a, b);
            case LIFT -> lift(a, b);
            case BRAKE -> brake(a, b);
            default -> { }
        }
    }

    /** A flat edge along both sides, with a lime lip. */
    private void station(Ring a, Ring b) {
        for (int side = -1; side <= 1; side += 2) {
            double in = side * 0.74;
            double out = side * 1.1;
            strip(a, b, in, -0.05, out, -0.05, 1, Skin.GRATE, WHITE);
            strip(a, b, out, -0.05, out, -0.17, side, Skin.STRIPE, LIME);
            if (detail != Detail.FAR) {
                strip(a, b, in, -0.17, out, -0.17, -1, Skin.METAL, DARK);
                strip(a, b, in, -0.17, in, -0.05, -side, Skin.METAL, DARK);
            }
        }
    }

    /**
     * A flat strip along the track between two lines. {@code facing} says which side is seen: for a level strip 1 is
     * up and -1 down, for an upright one 1 is right and -1 left.
     */
    private void strip(Ring a, Ring b, double x0, double y0, double x1, double y1, int facing, Skin skin, int colour) {
        Vec normal = (y0 == y1 ? a.up : a.right).times(facing);
        double wide = Math.max(Math.abs(x1 - x0), Math.abs(y1 - y0)) * Skin.SCALE;
        Vec p = a.point(x0, y0);
        Vec q = a.point(x1, y1);
        Vec r = b.point(x1, y1);
        Vec s = b.point(x0, y0);
        double length = (b.s - a.s) * Skin.SCALE;
        slot(a);
        if (skin == Skin.STRIPE) {
            mesh.quad(p, s, r, q, normal, skin.u(0), skin.v(0), skin.u(length), skin.v(skin.height), colour);
        } else {
            mesh.quad(p, q, r, s, normal, skin.u(0), skin.v(0), skin.u(wide), skin.v(length), colour);
        }
    }

    /** The chain in its trough, and a stair beside the track for whoever looks after it. */
    private void lift(Ring a, Ring b) {
        double half = 0.09;
        strip(a, b, -half - 0.03, -0.1, half + 0.03, -0.1, 1, Skin.METAL, DARK);
        // The chain is cut into blocks, so a moving link never runs off its part of the texture.
        int parts = Math.max(1, (int) Math.ceil(b.s - a.s - 1.0E-6));
        for (int i = 0; i < parts; i++) {
            double s0 = a.s + (b.s - a.s) * i / parts;
            double s1 = a.s + (b.s - a.s) * (i + 1) / parts;
            Ring p = parts == 1 ? a : ring(s0);
            Ring q = parts == 1 ? b : ring(s1);
            slot(p);
            double links = s0 * Skin.SCALE;
            double v0 = links - Math.floor(links / Skin.LINK) * Skin.LINK + Skin.LINK;
            chain.quad(p.point(-half, -0.04), p.point(half, -0.04), q.point(half, -0.04), q.point(-half, -0.04), p.up,
                    Skin.CHAIN.u(0), Skin.CHAIN.v(v0), Skin.CHAIN.u(Skin.CHAIN.width),
                    Skin.CHAIN.v(v0 + (s1 - s0) * Skin.SCALE), WHITE);
        }
        if (detail != Detail.FAR) {
            stair(a, b);
        }
    }

    private void stair(Ring a, Ring b) {
        Vec level = new Vec(a.along.x(), 0, a.along.z());
        if (level.length() < 0.35 || a.up.y() <= 0) {
            return;
        }
        level = level.unit();
        Vec right = level.cross(Vec.UP);
        double beside = 1.32;
        double half = 0.3;
        double down = -0.3;
        slot(a);
        Vec p = a.at.plus(right.times(beside)).plus(Vec.UP.times(down));
        Vec q = b.at.plus(right.times(beside)).plus(Vec.UP.times(down));
        for (int side = -1; side <= 1; side += 2) {
            mesh.bar(p.plus(right.times(side * half)), q.plus(right.times(side * half)), Vec.UP, 0.04, Skin.METAL,
                    GRAPHITE);
        }
        Vec rail = right.times(half).plus(Vec.UP.times(0.95));
        mesh.bar(p.plus(rail), q.plus(rail), Vec.UP, 0.025, Skin.METAL, LIME);
        mesh.bar(p.plus(right.times(half)), p.plus(rail), level, 0.025, Skin.METAL, GRAPHITE);
        if (detail != Detail.NEAR) {
            return;
        }
        Vec run = q.minus(p);
        int treads = Math.max(1, (int) Math.round(run.length() / 0.45));
        for (int i = 0; i < treads; i++) {
            Vec at = p.plus(run.times((i + 0.5) / treads));
            mesh.box(at, right, Vec.UP, level, new Vec(-half, -0.02, -0.16), new Vec(half, 0.02, 0.16), Skin.GRATE,
                    WHITE);
        }
    }

    /** Two upright fins in the middle that the cars run over. */
    private void brake(Ring a, Ring b) {
        for (int side = -1; side <= 1; side += 2) {
            double x = side * 0.13;
            strip(a, b, x + 0.025, -0.22, x + 0.025, 0.08, 1, Skin.STRIPE, WHITE);
            strip(a, b, x - 0.025, -0.22, x - 0.025, 0.08, -1, Skin.STRIPE, WHITE);
            strip(a, b, x - 0.025, 0.08, x + 0.025, 0.08, 1, Skin.METAL, LIME);
        }
        if (detail != Detail.FAR) {
            strip(a, b, -0.17, -0.22, 0.17, -0.22, -1, Skin.METAL, DARK);
        }
    }
}
