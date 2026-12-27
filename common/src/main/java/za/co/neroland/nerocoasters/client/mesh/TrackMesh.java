package za.co.neroland.nerocoasters.client.mesh;

import java.util.ArrayList;
import java.util.BitSet;
import java.util.Collection;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import org.jetbrains.annotations.Nullable;

import za.co.neroland.nerocoasters.client.mesh.TrackLook.Part;
import za.co.neroland.nerocoasters.client.mesh.TrackLook.Ties;
import za.co.neroland.nerocoasters.ride.Livery;
import za.co.neroland.nerocoasters.track.Cell;
import za.co.neroland.nerocoasters.track.Section;
import za.co.neroland.nerocoasters.track.TrackPath;
import za.co.neroland.nerocoasters.track.Vec;

/** Builds what the track of any kind of coaster looks like, stretch by stretch. Plain Java, for any thread. */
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
     * @param livery the kind of coaster and its paint
     * @param tint   what colour the rails have where; null for their own
     * @param torn   whether an end where track is missing is bent and torn, rather than cleanly cut
     * @param finest the finest a stretch is ever drawn
     */
    public record Style(Livery livery, @Nullable Tint tint, boolean torn, Detail finest) {

        /** A ride as it stands. */
        public static Style standing(Livery livery) {
            return new Style(livery, null, true, Detail.NEAR);
        }

        /** A ride being laid: what is not there yet is not broken. */
        public static Style laying(Livery livery) {
            return new Style(livery, null, false, Detail.NEAR);
        }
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
    private static final int GRAPHITE = TrackLook.GRAPHITE;
    private static final int DARK = TrackLook.DARK;
    private static final int WHITE = 0xFFFFFFFF;
    /** The fins of a brake. */
    private static final int FIN = 0xFFDDE3E6;

    /** How thick the edge of a station is. */
    private static final double LIP = 0.12;

    private final TrackPath path;
    private final BitSet gone;
    private final double from;
    private final double to;
    private final Detail detail;
    private final Vec base;
    private final Style style;
    private final TrackLook look;
    private final Mesh mesh = new Mesh();
    private final Mesh glow = new Mesh();
    private final Mesh chain = new Mesh();

    /**
     * One stretch: its track, what shines on it, and the chain that can move apart from it.
     *
     * @param chainShines whether the chain is a row of lights
     */
    public record Built(Mesh track, Mesh glow, Mesh chain, boolean chainShines) {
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
        this.look = TrackLook.of(style.livery);
    }

    /**
     * The track from {@code from} to {@code to}, with places measured from {@code base}, which itself is measured from
     * the track's origin.
     */
    public static Built build(TrackPath path, BitSet gone, double from, double to, Detail detail, Vec base) {
        return build(path, gone, from, to, detail, base, Style.standing(Livery.PLAIN));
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
        return new Built(mesh.trim(), glow.trim(), chain.trim(), look.ties == Ties.PLATES);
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

    private int slotOf(Ring ring) {
        return (int) ((ring.s - from) / LIGHT_EVERY);
    }

    private void slot(Ring ring) {
        mesh.slot(slotOf(ring));
        chain.slot(slotOf(ring));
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
            boolean station = path.sectionAt((a.s + b.s) / 2) == Section.STATION;
            for (Part part : look.parts) {
                if (!part.in(detail, station)) {
                    continue;
                }
                boolean tinted = part.tinted() && style.tint != null;
                int before = tinted ? style.tint.at(a.s) : part.colour();
                int after = tinted ? style.tint.at(b.s) : part.colour();
                if (part.round()) {
                    int sides = part.x1() > 0.1 ? detail.spineSides : detail.railSides;
                    tube(a, b, part.x0(), part.y0(), part.x1(), sides, part.skin(), before, after);
                } else {
                    beam(part, a, b, before, after);
                }
            }
            section(a, b);
            if (detail != Detail.FAR) {
                platformEnd(a, station, -1);
                platformEnd(b, station, 1);
            }
        }
        if (detail != Detail.FAR) {
            ties(first.s, last.s);
            if (brokenBefore) {
                ends(first, -1, style.torn && (first.s > from || path.closed()));
            }
            if (brokenAfter) {
                ends(last, 1, style.torn && (broken || path.closed()));
            }
        }
    }

    /** The four sides of a beam along the track, as far as they are drawn. */
    private void beam(Part part, Ring a, Ring b, int before, int after) {
        double x0 = part.x0();
        double x1 = part.x1();
        double y0 = part.y0();
        double y1 = part.y1();
        if ((part.faces() & TrackLook.TOP) != 0) {
            side(part, a, b, x0, y1, x1, y1, a.up, b.up, before, after);
        }
        if ((part.faces() & TrackLook.BOTTOM) != 0) {
            side(part, a, b, x0, y0, x1, y0, a.up.times(-1), b.up.times(-1), before, after);
        }
        if ((part.faces() & TrackLook.LEFT) != 0) {
            side(part, a, b, x0, y0, x0, y1, a.right.times(-1), b.right.times(-1), before, after);
        }
        if ((part.faces() & TrackLook.RIGHT) != 0) {
            side(part, a, b, x1, y0, x1, y1, a.right, b.right, before, after);
        }
    }

    private void side(Part part, Ring a, Ring b, double x0, double y0, double x1, double y1, Vec near, Vec far,
            int before, int after) {
        Skin skin = part.skin();
        double wide = Math.max(Math.abs(x1 - x0), Math.abs(y1 - y0)) * Skin.SCALE;
        double start = skin.start((int) Math.round(97 * (x0 + x1) + 31 * (y0 + y1)), wide);
        (part.lit() ? glow : mesh).ribbon(a.point(x0, y0), a.point(x1, y1), b.point(x1, y1), b.point(x0, y0), near, far,
                skin.u(start), skin.v(0), skin.u(start + wide), skin.v(along(skin, b.s - a.s)), before, after,
                slotOf(a), slotOf(b));
    }

    /** How much of a part of the texture a piece this long shows: always whole boards. */
    private static double along(Skin skin, double blocks) {
        double pixels = blocks * Skin.SCALE;
        return skin == Skin.BOARDS ? Math.max(1, Math.round(pixels / Skin.BOARD)) * Skin.BOARD : pixels;
    }

    /** Closes what is only beside a station, or only beside all other track, where one becomes the other. */
    private void platformEnd(Ring ring, boolean station, int way) {
        double next = path.onTrack(ring.s + way * 0.01);
        if ((path.sectionAt(next) == Section.STATION) == station) {
            return;
        }
        Vec out = ring.along.times(way);
        slot(ring);
        if (station) {
            TrackLook.Edge edge = look.edge;
            for (int side = -1; side <= 1; side += 2) {
                block(ring, out, side * edge.in(), side * edge.out(), edge.y() - LIP, edge.y(), Skin.METAL, DARK);
            }
            return;
        }
        for (Part part : look.parts) {
            if (!part.platform() && part.in(detail, false) && part.closes()) {
                block(ring, out, part.x0(), part.x1(), part.y0(), part.y1(), part.skin(), part.colour());
            }
        }
    }

    /** The end of a beam. */
    private void block(Ring ring, Vec out, double x0, double x1, double y0, double y1, Skin skin, int colour) {
        mesh.face(ring.point(x0, y0), ring.point(x1, y0), ring.point(x1, y1), ring.point(x0, y1), out, skin,
                Math.abs(x1 - x0) * Skin.SCALE, Math.abs(y1 - y0) * Skin.SCALE, colour);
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

    /** What joins the parts across the track. */
    private void ties(double start, double end) {
        double apart = switch (look.ties) {
            case SLEEPERS -> 0.62;
            case BANDS -> 2;
            default -> 1;
        };
        int count = end - start < 0.3 ? 0 : Math.max(1, (int) Math.round((end - start) / apart));
        for (int i = 0; i < count; i++) {
            Ring r = ring(start + (end - start) * (i + 0.5) / count);
            slot(r);
            int number = (int) Math.round(r.s / apart);
            boolean station = path.sectionAt(r.s) == Section.STATION;
            if (station && look.edge.carried()) {
                double y = Math.min(look.edge.y() - LIP - 0.05, -0.26);
                boolean wood = look.edge.skin() == Skin.BOARDS;
                mesh.beam(r.point(-look.edge.out() + 0.04, y), r.point(look.edge.out() - 0.04, y), r.up, 0.06, 0.05,
                        wood ? Skin.WOOD : Skin.METAL, wood ? look.tie : GRAPHITE, number, true);
            }
            switch (look.ties) {
                case FRAME -> frame(r);
                case SLEEPERS -> {
                    if (!station) {
                        sleeper(r, 0.7, -0.21, 0.12, 0.065, Paint.shade(look.tie, 0.9 + number % 3 * 0.06), number);
                    }
                }
                case LEDGERS -> {
                    sleeper(r, 1.3, -0.42, 0.08, 0.06, look.tie, number);
                    if (!station && number % 2 == 0) {
                        posts(r, number);
                    }
                }
                case BANDS -> band(r);
                case PLATES -> plate(r);
            }
        }
    }

    /** Arms from the spine to both rails, and a bar between them. */
    private void frame(Ring r) {
        int way = look.way;
        double spine = -way * look.spine;
        double rails = -way * RAIL_DROP;
        if (detail == Detail.NEAR) {
            Vec foot = r.point(0, spine);
            for (int side = -1; side <= 1; side += 2) {
                mesh.bar(foot.plus(r.right.times(side * look.spineHalf * 0.5)), r.point(side * GAUGE, rails), r.along, 0.045,
                        Skin.METAL, look.tie);
            }
            mesh.bar(r.point(-GAUGE, rails - way * 0.05), r.point(GAUGE, rails - way * 0.05), r.up, 0.035, Skin.METAL,
                    look.tie);
            return;
        }
        Vec a = r.point(-GAUGE, rails);
        Vec b = r.point(GAUGE, rails);
        Vec c = r.point(look.spineHalf, spine);
        Vec d = r.point(-look.spineHalf, spine);
        mesh.face(a, b, c, d, r.along, Skin.METAL, 20, 8, look.tie);
        mesh.face(a, b, c, d, r.along.times(-1), Skin.METAL, 20, 8, look.tie);
    }

    private void sleeper(Ring r, double half, double y, double wide, double high, int colour, int piece) {
        mesh.beam(r.point(-half, y), r.point(half, y), r.up, wide, high, Skin.WOOD, colour, piece, true);
    }

    /** The posts of the railings beside a walkway. */
    private void posts(Ring r, int piece) {
        for (int side = -1; side <= 1; side += 2) {
            mesh.beam(r.point(side * 1.2, -0.36), r.point(side * 1.2, 0.57), r.along, 0.04, 0.04, Skin.WOOD, look.tie,
                    piece + side, false);
        }
    }

    /** A band around a single rail where two pieces of it meet. */
    private void band(Ring r) {
        for (int side = -1; side <= 1; side += 2) {
            mesh.beam(r.point(side * 0.185, -0.52), r.point(side * 0.185, -0.12), r.along, 0.025, 0.07, Skin.METAL, look.tie, 0,
                    true);
        }
        mesh.beam(r.point(-0.16, -0.5), r.point(0.16, -0.5), r.up, 0.07, 0.02, Skin.METAL, look.tie, 0, false);
    }

    private void plate(Ring r) {
        mesh.beam(r.point(-0.25, -0.24), r.point(0.25, -0.24), r.up, 0.2, 0.07, Skin.METAL, look.tie, 0, false);
        double y = -0.168;
        glow.face(r.point(-0.16, y).minus(r.along.times(0.07)), r.point(0.16, y).minus(r.along.times(0.07)),
                r.point(0.16, y).plus(r.along.times(0.07)), r.point(-0.16, y).plus(r.along.times(0.07)), r.up, Skin.GLOW, 10, 4,
                TrackLook.GLOW);
    }

    /** The ends of a track that stops: torn rails, bent down and out, or plain cut ones. */
    private void ends(Ring end, int way, boolean torn) {
        Vec out = end.along.times(way);
        slot(end);
        boolean station = path.sectionAt(path.onTrack(end.s - way * 0.01)) == Section.STATION;
        for (Part part : look.parts) {
            if (!part.in(detail, station) || !part.closes()) {
                continue;
            }
            if (part.round()) {
                // Out of the end of a torn rail comes the bent piece.
                if (!torn || !part.tinted()) {
                    cap(end.point(part.x0(), part.y0()), end, out, part.x1(), part.tinted() ? GRAPHITE : part.colour());
                }
            } else {
                block(end, out, part.x0(), part.x1(), part.y0(), part.y1(), part.skin(), part.colour());
            }
        }
        if (!torn) {
            return;
        }
        TrackLook.Torn bent = look.torn;
        for (int side = -1; side <= 1; side += 2) {
            Vec a = end.point(side * bent.x(), look.way * bent.y());
            Vec b = a.plus(out.times(0.28)).minus(end.up.times(0.05)).plus(end.right.times(side * 0.03));
            Vec c = a.plus(out.times(0.46)).minus(end.up.times(side > 0 ? 0.24 : 0.15))
                    .plus(end.right.times(side * 0.13));
            mesh.bar(a, b, end.up, bent.half() * 0.85, bent.skin(), bent.colour());
            mesh.bar(b, c, end.up, bent.half() * 0.7, bent.skin(), bent.end());
            cap(c, end, c.minus(b).unit(), bent.half() * 0.7, GRAPHITE);
        }
    }

    private void cap(Vec at, Ring end, Vec out, double radius, int colour) {
        Vec up = end.up.without(out).unit().times(radius * 0.85);
        Vec right = out.cross(up);
        mesh.face(at.minus(right).minus(up), at.plus(right).minus(up), at.plus(right).plus(up),
                at.minus(right).plus(up), out, Skin.METAL, 4, 4, colour);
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

    /** A flat edge along both sides, with a bright lip. */
    private void station(Ring a, Ring b) {
        for (int side = -1; side <= 1; side += 2) {
            double in = side * look.edge.in();
            double out = side * look.edge.out();
            double top = look.edge.y();
            double low = top - LIP;
            strip(a, b, in, top, out, top, 1, look.edge.skin(), look.edge.skin() == Skin.GRATE ? WHITE : look.tie);
            strip(a, b, out, top, out, low, side, Skin.STRIPE, look.accent);
            if (detail != Detail.FAR) {
                strip(a, b, in, low, out, low, -1, Skin.METAL, DARK);
                strip(a, b, in, low, in, top, -side, Skin.METAL, DARK);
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
        double length = along(skin, b.s - a.s);
        slot(a);
        if (skin == Skin.STRIPE) {
            mesh.quad(p, s, r, q, normal, skin.u(0), skin.v(0), skin.u(length), skin.v(skin.height), colour);
        } else {
            mesh.quad(p, q, r, s, normal, skin.u(0), skin.v(0), skin.u(wide), skin.v(length), colour);
        }
    }

    /** The chain in its trough, and a stair beside the track for whoever looks after it. */
    private void lift(Ring a, Ring b) {
        boolean lights = look.ties == Ties.PLATES;
        Skin links = lights ? Skin.PULSE : Skin.CHAIN;
        int way = look.way;
        double half = lights ? 0.16 : 0.09;
        double y = way * look.chain;
        // A single rail carries the chain on its own top.
        if (look.ties != Ties.BANDS) {
            strip(a, b, -half - 0.03, y - way * 0.06, half + 0.03, y - way * 0.06, way, Skin.METAL, lights ? look.tie : DARK);
        }
        // The chain is cut into blocks, so a moving link never runs off its part of the texture.
        int parts = Math.max(1, (int) Math.ceil(b.s - a.s - 1.0E-6));
        for (int i = 0; i < parts; i++) {
            double s0 = a.s + (b.s - a.s) * i / parts;
            double s1 = a.s + (b.s - a.s) * (i + 1) / parts;
            Ring p = parts == 1 ? a : ring(s0);
            Ring q = parts == 1 ? b : ring(s1);
            slot(p);
            double pixels = s0 * Skin.SCALE;
            double v0 = pixels - Math.floor(pixels / Skin.LINK) * Skin.LINK + Skin.LINK;
            chain.quad(p.point(-half, y), p.point(half, y), q.point(half, y), q.point(-half, y), p.up.times(way), links.u(0),
                    links.v(v0), links.u(links.width), links.v(v0 + (s1 - s0) * Skin.SCALE), lights ? TrackLook.GLOW : WHITE);
        }
        if (detail != Detail.FAR) {
            stair(a, b);
        }
    }

    private void stair(Ring a, Ring b) {
        Vec level = new Vec(a.along.x(), 0, a.along.z());
        if (look.stair == null || level.length() < 0.35 || a.up.y() <= 0) {
            return;
        }
        level = level.unit();
        Vec right = level.cross(Vec.UP);
        double beside = look.stair.beside();
        double half = 0.3;
        double down = look.stair.y();
        Skin skin = look.stair.skin();
        int frame = look.stair.frame();
        slot(a);
        Vec p = a.at.plus(right.times(beside)).plus(Vec.UP.times(down));
        Vec q = b.at.plus(right.times(beside)).plus(Vec.UP.times(down));
        for (int side = -1; side <= 1; side += 2) {
            mesh.bar(p.plus(right.times(side * half)), q.plus(right.times(side * half)), Vec.UP, 0.04, skin, frame);
        }
        Vec rail = right.times(half).plus(Vec.UP.times(0.95));
        mesh.bar(p.plus(rail), q.plus(rail), Vec.UP, 0.025, Skin.METAL, look.accent);
        mesh.bar(p.plus(right.times(half)), p.plus(rail), level, 0.025, skin, frame);
        // What holds it: an arm that stays clear of the train.
        double under = -look.way * look.hold;
        mesh.beam(a.point(0, under + look.way * 0.05), p.plus(right.times(half)).minus(Vec.UP.times(0.09)), level, 0.04, 0.05,
                skin, frame, 0, true);
        if (detail != Detail.NEAR) {
            return;
        }
        Vec run = q.minus(p);
        int treads = Math.max(1, (int) Math.round(run.length() / 0.45));
        for (int i = 0; i < treads; i++) {
            Vec at = p.plus(run.times((i + 0.5) / treads));
            mesh.box(at, right, Vec.UP, level, new Vec(-half, -0.02, -0.16), new Vec(half, 0.02, 0.16),
                    skin == Skin.WOOD ? Skin.WOOD : Skin.GRATE, look.stair.tread());
        }
    }

    /** Two upright fins in the middle that the cars run over; under a single rail, which has no middle. */
    private void brake(Ring a, Ring b) {
        double root = look.way * look.fins;
        double tip = look.way * (look.fins + 0.3);
        double low = Math.min(root, tip);
        double high = Math.max(root, tip);
        for (int side = -1; side <= 1; side += 2) {
            double x = side * 0.13;
            strip(a, b, x + 0.025, low, x + 0.025, high, 1, Skin.METAL, FIN);
            strip(a, b, x - 0.025, low, x - 0.025, high, -1, Skin.METAL, FIN);
            strip(a, b, x - 0.025, tip, x + 0.025, tip, look.way, Skin.METAL, look.accent);
        }
        if (detail != Detail.FAR) {
            strip(a, b, -0.17, root, 0.17, root, -look.way, Skin.METAL, DARK);
        }
    }
}
