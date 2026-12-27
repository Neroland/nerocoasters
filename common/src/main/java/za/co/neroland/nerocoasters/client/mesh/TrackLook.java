package za.co.neroland.nerocoasters.client.mesh;

import java.util.ArrayList;
import java.util.List;

import za.co.neroland.nerocoasters.client.mesh.TrackMesh.Detail;
import za.co.neroland.nerocoasters.ride.Family;
import za.co.neroland.nerocoasters.ride.Livery;

/**
 * What the track of a kind of coaster is put together from: the parts that run along it, given by their place in its
 * cross-section, and what is added across them. Plain Java.
 */
final class TrackLook {

    static final int TOP = 1;
    static final int BOTTOM = 2;
    static final int LEFT = 4;
    static final int RIGHT = 8;
    static final int SIDES = LEFT | RIGHT;
    static final int ALL = 15;

    static final int STEEL = 0xFFC3CAD2;
    static final int GRAPHITE = 0xFF59616C;
    static final int LIME = 0xFFC8F02E;
    static final int DARK = 0xFF7D8590;
    static final int GLOW = 0xFF66FFE4;
    private static final int BLACK = 0xFF343A44;
    private static final int GOLD = 0xFFE0B040;

    /** What joins the parts, across the track. */
    enum Ties {
        /** Arms from a spine to both rails. */
        FRAME,
        /** Thick wooden sleepers. */
        SLEEPERS,
        /** Long beams that also carry a walkway and its railings. */
        LEDGERS,
        /** A band around a single rail. */
        BANDS,
        /** Dark plates with a light on them, between two beams. */
        PLATES
    }

    /**
     * One part that runs along the track.
     *
     * @param finest   the finest look it is part of
     * @param coarsest the coarsest look it is part of
     * @param round    whether it is a tube, with its middle at x0, y0 and its radius in x1
     * @param faces    which sides of a beam are drawn
     * @param tinted   whether it shows the colours of a test
     * @param lit      whether it shines
     * @param platform whether it is also there in a station
     */
    record Part(Detail finest, Detail coarsest, boolean round, double x0, double x1, double y0, double y1, Skin skin,
            int colour, int faces, boolean tinted, boolean lit, boolean platform) {

        boolean in(Detail detail, boolean station) {
            return detail.compareTo(finest) >= 0 && detail.compareTo(coarsest) <= 0 && (platform || !station);
        }

        Part tint() {
            return new Part(finest, coarsest, round, x0, x1, y0, y1, skin, colour, faces, true, lit, platform);
        }

        /** Whether it closes its own end where the track stops: of parts that share a cross-section only one does. */
        boolean closes() {
            return (faces & TOP) != 0 || (faces & BOTTOM) != 0 && (faces & SIDES) != 0;
        }
    }

    /** The flat edge beside the track in a station: from {@code in} to {@code out} on both sides, its top at y. */
    record Edge(double in, double out, double y, Skin skin, boolean carried) {
    }

    /** The stair beside a lift: how far beside the track, and how far above its centre line. */
    record Stair(double beside, double y, Skin skin, int frame, int tread) {
    }

    /** What sticks out where track is torn: a bar on each side. */
    record Torn(double x, double y, double half, Skin skin, int colour, int end) {
    }

    final List<Part> parts = new ArrayList<>();
    final Family family;
    /** 1 when trains run on top of the track, -1 when they hang under it. */
    final int way;
    Ties ties = Ties.FRAME;
    int tie = GRAPHITE;
    int accent = LIME;
    /** The middle of the spine, from the rails away from the train, and half its width. */
    double spine = TrackMesh.SPINE_DROP;
    double spineHalf = TrackMesh.SPINE;
    /** Where a support takes hold: this far from the centre line, away from the train. */
    double hold = TrackMesh.SPINE_DROP + TrackMesh.SPINE;
    /** Half as wide as what it holds is there. */
    double held = 0.24;
    double chain = -0.04;
    double fins = -0.22;
    /** How far beside the middle the magnets of a launch stand, and the colour of its lights. */
    double magnets = 0.24;
    int light = LIME;
    Edge edge = new Edge(0.74, 1.1, -0.05, Skin.GRATE, false);
    Stair stair = new Stair(1.32, -0.3, Skin.METAL, GRAPHITE, 0xFFFFFFFF);
    Torn torn = new Torn(TrackMesh.GAUGE, -TrackMesh.RAIL_DROP, TrackMesh.RAIL, Skin.RAIL, STEEL, DARK);
    /** The furthest any part reaches from the centre line. */
    double reach = 2.2;

    private TrackLook(Family family) {
        this.family = family;
        this.way = family.hangs() ? -1 : 1;
    }

    /** Whether what stands around the track is made of wood. */
    boolean wooden() {
        return ties == Ties.SLEEPERS || ties == Ties.LEDGERS;
    }

    static TrackLook of(Livery livery) {
        TrackLook look = new TrackLook(livery.family());
        int paint = livery.track();
        switch (livery.family()) {
            case STEEL -> {
                look.rails();
                look.tie = Paint.of(paint, GRAPHITE);
                look.tube(0, -look.spine, look.spineHalf, look.tie);
            }
            case MINE_TRAIN -> look.mineTrain(Paint.of(paint, 0xFFA06A3C));
            case TIMBER -> look.timber(Paint.of(paint, 0xFFEBD3A2));
            case SPINNER -> {
                look.rails();
                look.box(Paint.of(paint, 0xFF9A55DB), 0.3, 0.32, 0.52);
                look.accent = 0xFFF2CF3A;
            }
            case INVERTED -> {
                look.rails();
                look.box(Paint.of(paint, 0xFF4F70EC), 0.17, 0.28, 0.62);
                look.accent = 0xFFF4C430;
                look.stair = new Stair(1.25, 0.12, Skin.METAL, look.tie, 0xFFFFFFFF);
            }
            case WING -> {
                look.rails();
                look.box(Paint.of(paint, 0xFF1FA99A), 0.2, 0.26, 0.6);
                look.accent = 0xFFF4F7F8;
                look.edge = new Edge(2.3, 2.66, -0.5, Skin.GRATE, true);
                look.stair = new Stair(3.05, -0.9, Skin.METAL, look.tie, 0xFFFFFFFF);
                look.reach = 3.7;
            }
            case SINGLE_RAIL -> look.singleRail(Paint.of(paint, 0xFFF59B2B));
            case MAG -> look.mag(Paint.of(paint, 0xFFF4F7FA));
        }
        return look;
    }

    // ---- the kinds ------------------------------------------------------------------------------------------------

    private void rails() {
        for (int side = -1; side <= 1; side += 2) {
            parts.add(new Part(Detail.NEAR, Detail.FAR, true, side * TrackMesh.GAUGE, TrackMesh.RAIL,
                    -way * TrackMesh.RAIL_DROP, 0, Skin.RAIL, STEEL, ALL, true, false, true));
        }
    }

    /** A square spine from {@code near} to {@code far} away from the rails. */
    private void box(int colour, double half, double near, double far) {
        tie = Paint.shade(colour, 0.88);
        spine = (near + far) / 2;
        spineHalf = half;
        hold = far;
        held = half + 0.06;
        double low = way > 0 ? -far : near;
        double high = way > 0 ? -near : far;
        beam(Detail.NEAR, Detail.FAR, -half, half, low, high, Skin.METAL, colour, TOP | SIDES);
        beam(Detail.NEAR, Detail.FAR, -half, half, low, high, Skin.METAL, Paint.shade(colour, 0.8), BOTTOM);
    }

    /** Steel straps on two planks, over thick sleepers. */
    private void mineTrain(int wood) {
        ties = Ties.SLEEPERS;
        tie = wood;
        accent = GOLD;
        hold = 0.5;
        held = 0.62;
        int dark = Paint.shade(wood, 0.72);
        for (int side = -1; side <= 1; side += 2) {
            double x = side * TrackMesh.GAUGE;
            strap(x, 0.055, -0.15);
            beam(Detail.NEAR, Detail.MIDDLE, x - 0.11, x + 0.11, -0.5, -0.27, Skin.WOOD, dark, SIDES | BOTTOM);
        }
        beam(Detail.FAR, Detail.FAR, -0.66, 0.66, -0.5, -0.17, Skin.WOOD, Paint.shade(wood, 0.85), ALL);
        edge = new Edge(0.74, 1.12, -0.05, Skin.BOARDS, true);
        stair = new Stair(1.36, -0.3, Skin.WOOD, dark, wood);
    }

    /** Steel straps on stacked timbers, with a walkway and railings on both sides. */
    private void timber(int wood) {
        ties = Ties.LEDGERS;
        tie = Paint.shade(wood, 0.86);
        accent = GOLD;
        hold = 0.48;
        held = 1.12;
        int rail = Paint.shade(wood, 0.93);
        for (int side = -1; side <= 1; side += 2) {
            double x = side * TrackMesh.GAUGE;
            strap(x, 0.06, -0.09);
            beam(Detail.NEAR, Detail.MIDDLE, x - 0.14, x + 0.14, -0.36, -0.09, Skin.WOOD, wood, ALL);
            double in = side * 0.76;
            double out = side * 1.22;
            parts.add(new Part(Detail.NEAR, Detail.MIDDLE, false, Math.min(in, out), Math.max(in, out), -0.36, -0.3,
                    Skin.BOARDS, wood, TOP | BOTTOM, false, false, false));
            int outer = side < 0 ? LEFT : RIGHT;
            beam(Detail.NEAR, Detail.MIDDLE, Math.min(in, out), Math.max(in, out), -0.36, -0.3, Skin.WOOD, rail, outer);
            double x1 = side * 1.2;
            parts.add(new Part(Detail.NEAR, Detail.MIDDLE, false, x1 - 0.045, x1 + 0.045, 0.56, 0.66, Skin.WOOD, rail,
                    ALL, false, false, false));
            parts.add(new Part(Detail.NEAR, Detail.NEAR, false, x1 - 0.03, x1 + 0.03, 0.14, 0.22, Skin.WOOD, rail, ALL,
                    false, false, false));
            parts.add(new Part(Detail.FAR, Detail.FAR, false, x1, x1, 0.5, 0.66, Skin.WOOD, rail, SIDES, false, false, false));
        }
        beam(Detail.FAR, Detail.FAR, -1.22, 1.22, -0.46, -0.3, Skin.WOOD, tie, ALL);
        edge = new Edge(0.76, 1.22, -0.05, Skin.BOARDS, true);
        stair = null;
    }

    /** One box rail with a steel strip where the wheels run. */
    private void singleRail(int colour) {
        ties = Ties.BANDS;
        tie = Paint.shade(colour, 0.72);
        accent = colour;
        hold = 0.48;
        held = 0.22;
        chain = 0.03;
        fins = -0.76;
        magnets = 0.26;
        double top = -0.01;
        for (int side = -1; side <= 1; side += 2) {
            beam(Detail.NEAR, Detail.MIDDLE, Math.min(side * 0.1, side * 0.18), Math.max(side * 0.1, side * 0.18), -0.48,
                    top, Skin.METAL, colour, TOP);
        }
        beam(Detail.NEAR, Detail.MIDDLE, -0.1, 0.1, -0.48, top, Skin.RAIL, STEEL, TOP);
        parts.set(parts.size() - 1, parts.get(parts.size() - 1).tint());
        beam(Detail.NEAR, Detail.FAR, -0.18, 0.18, -0.48, top, Skin.METAL, colour, SIDES);
        parts.set(parts.size() - 1, parts.get(parts.size() - 1).tint());
        beam(Detail.NEAR, Detail.FAR, -0.18, 0.18, -0.48, top, Skin.METAL, Paint.shade(colour, 0.8), BOTTOM);
        beam(Detail.FAR, Detail.FAR, -0.18, 0.18, -0.48, top, Skin.METAL, colour, TOP);
        parts.set(parts.size() - 1, parts.get(parts.size() - 1).tint());
        edge = new Edge(0.74, 1.1, -0.05, Skin.GRATE, true);
        torn = new Torn(0.07, -0.2, 0.1, Skin.METAL, colour, tie);
    }

    /** Two smooth beams, dark underneath, with a line of light along their edges. */
    private void mag(int colour) {
        ties = Ties.PLATES;
        tie = BLACK;
        accent = GLOW;
        light = GLOW;
        magnets = 0.17;
        hold = 0.6;
        held = 0.31;
        spine = 0.46;
        spineHalf = 0.25;
        chain = -0.05;
        for (int side = -1; side <= 1; side += 2) {
            int outer = side < 0 ? LEFT : RIGHT;
            mag(side, 0.24, 0.68, TOP, -0.17, -0.02, colour, false);
            mag(side, 0.68, 0.76, TOP, -0.17, -0.02, GLOW, true);
            mag(side, 0.24, 0.76, SIDES, -0.13, -0.02, colour, false);
            mag(side, 0.24, 0.76, SIDES, -0.2, -0.13, GLOW, true);
            mag(side, 0.24, 0.76, outer | BOTTOM, -0.34, -0.2, BLACK, false);
            Part inner = new Part(Detail.NEAR, Detail.MIDDLE, false, side < 0 ? -0.76 : 0.24, side < 0 ? -0.24 : 0.76,
                    -0.34, -0.2, Skin.METAL, BLACK, SIDES - outer, false, false, true);
            parts.add(inner);
        }
        beam(Detail.NEAR, Detail.FAR, -spineHalf, spineHalf, -hold, -0.32, Skin.METAL, BLACK, ALL);
        edge = new Edge(0.86, 1.18, -0.05, Skin.GRATE, true);
        stair = new Stair(1.4, -0.3, Skin.METAL, BLACK, 0xFFFFFFFF);
        torn = new Torn(0.5, -0.17, 0.09, Skin.METAL, colour, BLACK);
    }

    private void mag(int side, double in, double out, int faces, double low, double high, int colour, boolean lit) {
        Part part = new Part(Detail.NEAR, Detail.FAR, false, side < 0 ? -out : in, side < 0 ? -in : out, low, high,
                lit ? Skin.GLOW : Skin.METAL, colour, faces, !lit, lit, true);
        parts.add(part);
    }

    private void tube(double x, double y, double radius, int colour) {
        parts.add(new Part(Detail.NEAR, Detail.FAR, true, x, radius, y, 0, Skin.METAL, colour, ALL, false, false, true));
    }

    /** A flat steel rail: only its top is drawn from afar. */
    private void strap(double x, double half, double low) {
        double top = -TrackMesh.RAIL_DROP + TrackMesh.RAIL;
        parts.add(new Part(Detail.NEAR, Detail.FAR, false, x - half, x + half, low, top, Skin.RAIL, STEEL, TOP, true, false,
                true));
        parts.add(new Part(Detail.NEAR, Detail.NEAR, false, x - half, x + half, low, top, Skin.METAL, STEEL, SIDES, true, false,
                true));
    }

    private void beam(Detail finest, Detail coarsest, double x0, double x1, double y0, double y1, Skin skin, int colour,
            int faces) {
        parts.add(new Part(finest, coarsest, false, x0, x1, y0, y1, skin, colour, faces, false, false, true));
    }
}
