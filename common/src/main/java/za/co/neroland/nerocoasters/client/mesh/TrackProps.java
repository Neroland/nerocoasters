package za.co.neroland.nerocoasters.client.mesh;

import java.util.ArrayList;
import java.util.BitSet;
import java.util.List;

import za.co.neroland.nerocoasters.ride.Livery;
import za.co.neroland.nerocoasters.ride.RideTrack;
import za.co.neroland.nerocoasters.track.Section;
import za.co.neroland.nerocoasters.track.Spur;
import za.co.neroland.nerocoasters.track.TrackPath;
import za.co.neroland.nerocoasters.track.Vec;

/** Builds what stands at the sections of a track: winches, drive wheels, signals, lamps and buffer stops. Plain Java. */
final class TrackProps {

    private static final double DRUM = 0.4;
    /** Blocks between two drive wheels. */
    private static final double WHEELS = 2;
    private static final int RED = 0xFFFF4A3D;
    private static final int LIME = 0xFFB6FF2E;
    private static final int BLACK = 0xFF2C3139;
    private static final int TYRE = 0xFF454B55;
    private static final int CABLE = 0xFFC9CED4;

    private final TrackPath path;
    private final BitSet gone;
    private final TrackParts parts;
    private final TrackLook look;
    private final double beside;
    private final List<Prop> out = new ArrayList<>();

    /** The frame of the track where something stands. */
    private record Spot(Vec at, Vec right, Vec up, Vec along) {
    }

    private TrackProps(TrackPath path, BitSet gone, TrackParts parts, Livery livery) {
        this.path = path;
        this.gone = gone;
        this.parts = parts;
        this.look = TrackLook.of(livery);
        this.beside = livery.family().room().beside() + 0.12;
    }

    static List<Prop> of(TrackPath path, BitSet gone, TrackParts parts, Livery livery) {
        TrackProps props = new TrackProps(path, gone, parts, livery);
        List<double[]> blocks = pieces(path, Section.BLOCK);
        for (int i = 0; i < blocks.size(); i++) {
            props.signal(blocks.get(i)[1] - 0.6, i);
        }
        for (double[] piece : pieces(path, Section.CABLE)) {
            props.winch(piece[1] - Math.min(1.4, (piece[1] - piece[0]) / 2));
        }
        for (double[] piece : pieces(path, Section.PAUSE)) {
            props.lamps(piece[1] - 0.6);
        }
        for (double[] piece : pieces(path, Section.BOOSTER)) {
            int count = Math.max(1, (int) Math.round((piece[1] - piece[0]) / WHEELS));
            for (int i = 0; i < count; i++) {
                props.wheel(piece[0] + (piece[1] - piece[0]) * (i + 0.5) / count);
            }
        }
        for (Spur spur : path.spurs()) {
            props.buffer(spur.end() - 1.0E-5);
        }
        for (TrackParts.Switch one : parts.switches) {
            props.bed(one);
        }
        return props.out;
    }

    /** The start and end of every stretch of this kind; one across the first node ends past the length. */
    static List<double[]> pieces(TrackPath path, Section kind) {
        List<double[]> out = new ArrayList<>();
        for (double[] piece : RideTrack.pieces(path, kind)) {
            // A way out of a spur is the way in, seen once already.
            if (path.spurs().stream().noneMatch(spur -> piece[0] >= spur.end() - path.step() && piece[1] <= spur.leave() + path.step())) {
                out.add(piece);
            }
        }
        return out;
    }

    private boolean there(double s) {
        double at = path.onTrack(s);
        return parts.stays(at) && !gone.get(path.index(at));
    }

    /** Where the track is, with every place measured from there. */
    private Spot spot(double s) {
        Vec along = path.direction(s);
        Vec up = path.up(s);
        return new Spot(path.position(s), along.cross(up), up, along);
    }

    private static Vec at(Spot spot, double x, double y, double z) {
        return spot.right.times(x).plus(spot.up.times(y)).plus(spot.along.times(z));
    }

    private static void box(Mesh mesh, Spot spot, Vec low, Vec high, Skin skin, int colour) {
        mesh.box(Vec.ZERO, spot.right, spot.up, spot.along, low, high, skin, colour);
    }

    private Skin skin() {
        return look.wooden() ? Skin.WOOD : Skin.METAL;
    }

    private void add(Prop.Kind kind, int number, Spot spot, Vec from, Mesh fixed, List<Mesh> looks) {
        Vec middle = spot.at.plus(from);
        out.add(new Prop(kind, number, middle, spot.right.times(-look.way), fixed, looks, middle));
    }

    /** A post beside the track, from the track up, and where its head is. */
    private Vec post(Mesh mesh, Spot spot, double x, double high) {
        double under = -look.way * look.hold;
        mesh.beam(at(spot, 0, under, 0), at(spot, x, under, 0), spot.up, 0.06, 0.06, skin(), look.tie, 1, true);
        mesh.beam(at(spot, x, under, 0), at(spot, x, high, 0), spot.along, 0.055, 0.055, skin(), look.tie, 2, true);
        return at(spot, x, high, 0);
    }

    /** Two lamps on a post beside a block brake, one over the other, seen from both ways. */
    private void signal(double s, int number) {
        if (!there(s)) {
            return;
        }
        Spot spot = spot(s);
        Mesh fixed = new Mesh();
        Vec head = post(fixed, spot, beside, 1.3);
        fixed.box(head, spot.right, spot.up, spot.along, new Vec(-0.2, -0.1, -0.12), new Vec(0.2, 0.72, 0.12), Skin.METAL, BLACK);
        List<Mesh> looks = new ArrayList<>();
        for (int lit = 0; lit < 2; lit++) {
            Mesh lamps = new Mesh();
            for (int side = -1; side <= 1; side += 2) {
                for (int i = 0; i < 2; i++) {
                    int colour = i == 0 ? LIME : RED;
                    lamp(lamps, spot, head.plus(spot.up.times(0.13 + 0.34 * i)).plus(spot.along.times(side * 0.125)), side, 0.14,
                            i == lit ? colour : Paint.shade(colour, 0.22));
                }
            }
            looks.add(lamps);
        }
        add(Prop.Kind.SIGNAL, number, spot, Vec.ZERO, fixed, looks);
    }

    private static void lamp(Mesh mesh, Spot spot, Vec at, int side, double half, int colour) {
        Vec r = spot.right.times(half);
        Vec u = spot.up.times(half);
        mesh.face(at.minus(r).minus(u), at.plus(r).minus(u), at.plus(r).plus(u), at.minus(r).plus(u), spot.along.times(side),
                Skin.LAMP, 32, 32, colour);
    }

    /** An amber lamp on both sides of a holding brake. */
    private void lamps(double s) {
        if (!there(s)) {
            return;
        }
        Spot spot = spot(s);
        Mesh fixed = new Mesh();
        Mesh light = new Mesh();
        for (int side = -1; side <= 1; side += 2) {
            Vec head = post(fixed, spot, side * beside, 0.75);
            fixed.box(head, spot.right, spot.up, spot.along, new Vec(-0.14, 0, -0.14), new Vec(0.14, 0.06, 0.14), Skin.METAL, BLACK);
            fixed.box(head, spot.right, spot.up, spot.along, new Vec(-0.14, 0.34, -0.14), new Vec(0.14, 0.4, 0.14), Skin.METAL,
                    BLACK);
            light.box(head, spot.right, spot.up, spot.along, new Vec(-0.1, 0.06, -0.1), new Vec(0.1, 0.34, 0.1), Skin.GLOW,
                    TrackMesh.AMBER);
        }
        add(Prop.Kind.LAMP, 0, spot, Vec.ZERO, fixed, List.of(light));
    }

    /** The winch under the top of a cable lift, over the track when trains hang from it. */
    private void winch(double s) {
        if (!there(s)) {
            return;
        }
        Spot spot = spot(s);
        double under = -look.way * (look.hold + DRUM + 0.2);
        Vec axle = spot.up.times(under);
        Mesh house = new Mesh();
        for (int side = -1; side <= 1; side += 2) {
            double top = look.way * (DRUM + 0.2);
            double low = -look.way * 0.16;
            house.box(Vec.ZERO, spot.right, spot.up, spot.along,
                    new Vec(side * 0.5 - 0.05, Math.min(top, low), -0.2), new Vec(side * 0.5 + 0.05, Math.max(top, low), 0.2),
                    Skin.METAL, look.tie);
        }
        house.box(Vec.ZERO, spot.right, spot.up, spot.along, new Vec(0.55, -0.24, -0.3), new Vec(1.0, 0.24, 0.3), Skin.PANEL,
                look.accent);
        // The rope comes up from the drum to where it runs between the rails.
        house.tube(at(spot, 0, look.way * Prop.DRUM, 0.2), at(spot, 0, look.way * (look.hold + DRUM + 0.1), 0.9), spot.right, 0.03, 4, 0, 0,
                Skin.ROPE, CABLE);
        house.slot(0);
        Mesh drum = new Mesh();
        wheel(drum, spot, -0.36, 0.36, Prop.DRUM, 14, Skin.ROPE, CABLE, CABLE);
        for (int side = -1; side <= 1; side += 2) {
            wheel(drum, spot, side * 0.4 - 0.04, side * 0.4 + 0.04, DRUM, 14, Skin.METAL, look.accent, look.accent);
        }
        add(Prop.Kind.DRUM, 0, spot, axle, house, List.of(drum));
    }

    /** A pair of tyres in the middle of the track, driven by a motor beside its spine. */
    private void wheel(double s) {
        if (!there(s)) {
            return;
        }
        Spot spot = spot(s);
        double middle = look.way * (look.fins + 0.3 - Prop.WHEEL);
        Mesh motor = new Mesh();
        motor.beam(at(spot, -0.3, 0, 0), at(spot, 0.3, 0, 0), spot.up, 0.035, 0.035, Skin.METAL, look.tie, 0, false);
        double out = Math.max(look.spineHalf + 0.2, 0.42);
        double low = -look.way * look.hold - middle;
        box(motor, spot, new Vec(-out, low - 0.14, -0.24), new Vec(-out + 0.28, low + 0.14, 0.24), Skin.METAL, look.accent);
        Mesh tyres = new Mesh();
        for (int side = -1; side <= 1; side += 2) {
            wheel(tyres, spot, side * 0.12 - 0.055, side * 0.12 + 0.055, Prop.WHEEL, 12, Skin.RUBBER, TYRE, look.accent);
        }
        add(Prop.Kind.WHEEL, 0, spot, spot.up.times(middle), motor, List.of(tyres));
    }

    /** A wheel across the track, from {@code x0} to {@code x1}; its spokes show that it turns. */
    private static void wheel(Mesh mesh, Spot spot, double x0, double x1, double radius, int sides, Skin skin, int colour, int hub) {
        Vec from = spot.right.times(x0);
        Vec to = spot.right.times(x1);
        mesh.tube(from, to, spot.up, radius, sides, 0, 0, skin, colour);
        mesh.slot(0);
        for (int end = 0; end < 2; end++) {
            Vec at = end == 0 ? from : to;
            Vec out = spot.right.times(end == 0 ? -1 : 1);
            for (int k = 0; k < sides; k += 2) {
                Vec a = rim(spot, radius, k, sides);
                Vec b = rim(spot, radius, k + 1, sides);
                Vec c = rim(spot, radius, k + 2, sides);
                mesh.quad(at, at.plus(a), at.plus(b), at.plus(c), out, Skin.METAL.u(4), Skin.METAL.v(4), Skin.METAL.u(12),
                        Skin.METAL.v(12), k % 4 == 0 ? hub : Paint.shade(colour, 0.7));
            }
        }
    }

    private static Vec rim(Spot spot, double radius, int k, int sides) {
        double t = 2 * Math.PI * k / sides + Math.PI / 2;
        return spot.along.times(-Math.cos(t) * radius).plus(spot.up.times(Math.sin(t) * radius));
    }

    /** The beams a switch slides on, from the way in to the way on. */
    private void bed(TrackParts.Switch one) {
        Mesh mesh = new Mesh();
        double from = one.spur().enter();
        double to = one.spur().leave();
        Vec middle = path.position(from).plus(path.position(from - one.length())).times(0.5);
        for (double share : new double[] {0.55, 0.93}) {
            Vec[] end = new Vec[2];
            for (int i = 0; i < 2; i++) {
                double s = path.onTrack(i == 0 ? from - one.length() * share : to + one.length() * share);
                end[i] = path.position(s).minus(path.up(s).times(look.way * (look.hold + 0.12))).minus(middle);
            }
            Vec across = end[1].minus(end[0]);
            Vec more = (across.length() < 0.05 ? path.direction(from).cross(path.up(from)) : across.unit()).times(0.5);
            Vec up = path.up(from);
            mesh.beam(end[0].minus(more), end[1].plus(more), up, 0.13, 0.06, skin(), look.tie, 0, true);
            for (int i = 0; i < 2; i++) {
                Vec stop = end[i].plus(more.times(i == 0 ? -0.9 : 0.9)).plus(up.times(look.way * 0.14));
                Vec x = more.unit();
                mesh.box(stop, x, up.without(x).unit(), x.cross(up.without(x).unit()), new Vec(-0.06, -0.09, -0.13),
                        new Vec(0.06, 0.09, 0.13), Skin.METAL, look.accent);
            }
        }
        out.add(new Prop(Prop.Kind.FIXED, 0, middle, Vec.UP, mesh, List.of(), middle));
    }

    /** A striped beam across the end of a spur, on two posts with a stay behind each. */
    private void buffer(double s) {
        if (gone.get(path.index(s))) {
            return;
        }
        Spot spot = spot(s);
        Mesh mesh = new Mesh();
        int way = look.way;
        double wide = look.ties == TrackLook.Ties.BANDS ? 0.32 : TrackMesh.GAUGE;
        double root = -way * 0.2;
        for (int side = -1; side <= 1; side += 2) {
            Vec foot = at(spot, side * wide, root, 0.24);
            Vec head = at(spot, side * wide, way * 0.82, 0.24);
            mesh.beam(foot, head, spot.along, 0.09, 0.09, skin(), look.tie, side, true);
            Vec back = at(spot, side * wide, root, 1.15);
            mesh.beam(back, at(spot, side * wide, way * 0.6, 0.28), spot.right, 0.06, 0.06, skin(), look.tie, 3 + side, false);
            mesh.beam(at(spot, side * wide, root, -0.05), back, spot.up, 0.075, 0.075, skin(), look.tie, 5 + side, true);
            mesh.box(at(spot, side * 0.34, way * 0.58, 0), spot.right, spot.up, spot.along, new Vec(-0.13, -0.13, -0.1),
                    new Vec(0.13, 0.13, 0.12), Skin.RUBBER, TYRE);
        }
        mesh.beam(at(spot, -wide - 0.1, root, 1.1), at(spot, wide + 0.1, root, 1.1), spot.up, 0.07, 0.07, skin(), look.tie, 9, true);
        // The stripes run along the beam, so its two long faces are drawn by hand.
        double low = Math.min(way * 0.4, way * 0.76);
        double high = Math.max(way * 0.4, way * 0.76);
        for (int side = -1; side <= 1; side += 2) {
            double z = 0.24 + side * 0.12;
            mesh.face(at(spot, -0.74, low, z), at(spot, 0.74, low, z), at(spot, 0.74, high, z), at(spot, -0.74, high, z),
                    spot.along.times(side), Skin.STRIPE, 47, 12, look.wooden() ? 0xFFF2E4C4 : look.accent);
            double y = side < 0 ? low : high;
            mesh.face(at(spot, -0.74, y, 0.12), at(spot, 0.74, y, 0.12), at(spot, 0.74, y, 0.36), at(spot, -0.74, y, 0.36),
                    spot.up.times(side), Skin.METAL, 47, 8, BLACK);
            mesh.face(at(spot, side * 0.74, low, 0.12), at(spot, side * 0.74, low, 0.36), at(spot, side * 0.74, high, 0.36),
                    at(spot, side * 0.74, high, 0.12), spot.right.times(side), Skin.METAL, 8, 12, BLACK);
        }
        add(Prop.Kind.FIXED, 0, spot, Vec.ZERO, mesh, List.of());
    }
}
