package za.co.neroland.nerocoasters.client.mesh;

import za.co.neroland.nerocoasters.ride.Family;
import za.co.neroland.nerocoasters.ride.Livery;
import za.co.neroland.nerocoasters.track.Mover;
import za.co.neroland.nerocoasters.track.Section;
import za.co.neroland.nerocoasters.track.Vec;

/** Builds what carries a piece of moving track, and what that runs in. Places are measured from the piece's middle. */
final class MoverMesh {

    private static final int DARK = 0xFF59616C;
    private static final int SIDES = 28;
    /** How far a sled and its rails reach beyond the middle of its two lanes. */
    private static final double SLED = 0.95;
    private static final double RAILS = 1.3;

    private final Mover mover;
    private final TrackLook look;
    private final Family.Room room;
    private final Vec right;
    private final Vec along;
    private final double half;
    private final Skin skin;
    private final boolean fine;

    private MoverMesh(Mover mover, Livery livery, boolean fine) {
        this.mover = mover;
        this.look = TrackLook.of(livery);
        this.room = livery.family().room();
        this.right = mover.side();
        this.along = Vec.UP.cross(mover.side());
        this.half = (mover.to() - mover.from()) / 2;
        this.fine = fine;
        this.skin = look.wooden() ? Skin.WOOD : Skin.METAL;
    }

    /** What moves with the piece. */
    static Mesh deck(Mover mover, Livery livery, boolean fine) {
        MoverMesh made = new MoverMesh(mover, livery, fine);
        return switch (mover.kind()) {
            case DROP -> made.lift();
            case TURNTABLE -> made.table();
            default -> made.sled();
        };
    }

    /** What stays where it is. */
    static Mesh frame(Mover mover, Livery livery, boolean fine) {
        MoverMesh made = new MoverMesh(mover, livery, fine);
        return switch (mover.kind()) {
            case DROP -> made.columns();
            case TURNTABLE -> made.foot();
            default -> made.rails();
        };
    }

    private Vec at(double x, double y, double z) {
        return right.times(x).plus(Vec.UP.times(y)).plus(along.times(z));
    }

    /** A height on the side of the track its trains are not on. */
    private double under(double more) {
        return -look.way * (look.hold + more);
    }

    private void beam(Mesh mesh, Vec from, Vec to, double thick, int colour, int piece) {
        Vec up = Math.abs(to.minus(from).unit().y()) > 0.9 ? along : Vec.UP;
        // The texture is two blocks long.
        int parts = fine ? Math.max(1, (int) Math.ceil(to.minus(from).length() / 2)) : 1;
        for (int i = 0; i < parts; i++) {
            Vec a = from.plus(to.minus(from).times((double) i / parts));
            Vec b = from.plus(to.minus(from).times((i + 1.0) / parts));
            mesh.beam(a, b, up, thick, thick, skin, colour, piece + i, fine && (i == 0 || i == parts - 1));
        }
    }

    private void block(Mesh mesh, Vec at, double x, double y, double z, Skin skin, int colour) {
        if (!fine) {
            return;
        }
        mesh.box(at, right, Vec.UP, along, new Vec(-x, -y, -z), new Vec(x, y, z), skin, colour);
    }

    // ---- a drop track -------------------------------------------------------------------------------------------------

    private double column() {
        return room.beside() + 0.4;
    }

    private double corner() {
        return Math.max(0.6, half - 0.9);
    }

    /** Two beams under the piece that run up and down the columns. */
    private Mesh lift() {
        Mesh mesh = new Mesh();
        double y = under(0.14);
        double x = column() - 0.2;
        for (int end = -1; end <= 1; end += 2) {
            double z = end * corner();
            beam(mesh, at(-x, y, z), at(x, y, z), 0.13, look.accent, end);
            for (int side = -1; side <= 1; side += 2) {
                block(mesh, at(side * (x - 0.02), y, z), 0.1, 0.34, 0.24, Skin.METAL, DARK);
            }
        }
        for (int side = -1; side <= 1; side += 2) {
            beam(mesh, at(side * 0.5, under(0.2), -corner()), at(side * 0.5, under(0.2), corner()), 0.09, DARK, 4 + side);
        }
        return mesh.trim();
    }

    /** Four columns from under the lower track to above the upper one, braced on both sides. */
    private Mesh columns() {
        Mesh mesh = new Mesh();
        boolean hangs = look.way < 0;
        double low = -mover.value() - (hangs ? room.below() + 0.3 : look.hold + 0.6);
        double high = hangs ? look.hold + 0.75 : room.above() + 0.3;
        double x = column();
        double z = corner();
        int colour = look.tie;
        for (int side = -1; side <= 1; side += 2) {
            for (int end = -1; end <= 1; end += 2) {
                beam(mesh, at(side * x, low, end * z), at(side * x, high, end * z), 0.17, colour, side + end);
                block(mesh, at(side * x, low - 0.08, end * z), 0.34, 0.08, 0.34, Skin.METAL, DARK);
            }
            int tiers = Math.max(1, (int) Math.round((high - low) / 4));
            for (int i = 0; i <= tiers; i++) {
                double y = low + (high - low) * i / tiers + (i == 0 ? 0.12 : i == tiers ? -0.12 : 0);
                beam(mesh, at(side * x, y, -z), at(side * x, y, z), 0.09, colour, i);
                if (fine && i < tiers) {
                    double top = low + (high - low) * (i + 1) / tiers;
                    int way = i % 2 == 0 ? 1 : -1;
                    beam(mesh, at(side * (x + 0.06), y, -way * z), at(side * (x + 0.06), top, way * z), 0.055, DARK, i + 3);
                }
            }
        }
        for (int end = -1; end <= 1; end += 2) {
            beam(mesh, at(-x, high, end * z), at(x, high, end * z), 0.14, colour, 7 + end);
            // The wheels its ropes run over.
            for (int side = -1; side <= 1; side += 2) {
                block(mesh, at(side * (x - 0.3), high + 0.24, end * z), 0.08, 0.18, 0.18, Skin.METAL, look.accent);
            }
        }
        return mesh.trim();
    }

    // ---- a turntable --------------------------------------------------------------------------------------------------

    private Vec rim(double radius, double y, int k) {
        double t = 2 * Math.PI * k / SIDES;
        return at(Math.cos(t) * radius, y, Math.sin(t) * radius);
    }

    /** A round deck with a striped edge. */
    private Mesh table() {
        Mesh mesh = new Mesh();
        double radius = half + 0.1;
        double near = under(0.04);
        double far = under(0.26);
        double top = Math.max(near, far);
        double low = Math.min(near, far);
        int rings = fine ? Math.max(2, (int) Math.ceil(radius / 2)) : 1;
        for (int k = 0; k < SIDES; k++) {
            for (int i = 0; i < rings; i++) {
                ring(mesh, k, radius * i / rings, radius * (i + 1) / rings, top, 1, look.wooden() ? Skin.WOOD : Skin.GRATE,
                        look.wooden() ? look.tie : 0xFFFFFFFF);
            }
            ring(mesh, k, 0, radius, low, -1, Skin.METAL, DARK);
            Vec out = rim(1, 0, k).plus(rim(1, 0, k + 1)).unit();
            mesh.face(rim(radius, low, k), rim(radius, low, k + 1), rim(radius, top, k + 1), rim(radius, top, k), out,
                    Skin.STRIPE, 48, 7, look.accent);
        }
        // What holds the track on it.
        for (int end = -1; end <= 1; end += 2) {
            beam(mesh, at(-0.7, under(0), end * half * 0.6), at(0.7, under(0), end * half * 0.6), 0.06, look.tie, end);
        }
        return mesh.trim();
    }

    /** One part of a ring; in the middle its inner side is half as long as a sector, so it is never quite a point. */
    private void ring(Mesh mesh, int k, double in, double out, double y, int up, Skin skin, int colour) {
        double from = Math.max(0.05, in);
        double wide = Math.min(skin.width, 2 * Math.PI * out / SIDES * Skin.SCALE);
        mesh.face(rim(from, y, k), rim(from, y, k + 1), rim(out, y, k + 1), rim(out, y, k), Vec.UP.times(up), skin, wide,
                (out - from) * Skin.SCALE, colour);
    }

    /** The drum a round deck turns on, with arms to the wheels under its edge. */
    private Mesh foot() {
        Mesh mesh = new Mesh();
        double near = under(0.27);
        double far = under(1.15);
        double radius = Math.min(0.9, half * 0.3);
        mesh.tube(at(0, far, 0), at(0, near, 0), along, radius, 12, 0, 0, Skin.METAL, look.tie);
        mesh.slot(0);
        for (int k = 0; k < 12; k += 2) {
            Vec[] c = new Vec[3];
            for (int i = 0; i < 3; i++) {
                double t = 2 * Math.PI * (k + i) / 12 + Math.PI / 2;
                c[i] = at(Math.cos(t) * radius, far, Math.sin(t) * radius);
            }
            mesh.face(at(0, far, 0), c[0], c[1], c[2], Vec.UP.times(-look.way), Skin.METAL, 16, 16, look.tie);
        }
        double arm = under(0.5);
        for (int k = 0; k < 4; k++) {
            double t = Math.PI / 4 + Math.PI / 2 * k;
            Vec out = at(Math.cos(t), 0, Math.sin(t));
            Vec end = out.times(half * 0.85).plus(Vec.UP.times(arm));
            beam(mesh, out.times(radius * 0.9).plus(Vec.UP.times(arm)), end, 0.11, look.tie, k);
            Vec wheel = out.times(half * 0.85 - 0.1).plus(Vec.UP.times(under(0.36)));
            mesh.box(wheel, out, Vec.UP, out.cross(Vec.UP), new Vec(-0.07, -0.09, -0.12), new Vec(0.07, 0.09, 0.12),
                    Skin.RUBBER, look.accent);
        }
        return mesh.trim();
    }

    // ---- a transfer track ---------------------------------------------------------------------------------------------

    /** Where its cross beams and rails are, along the track. */
    private double[] bays() {
        int count = Math.max(2, (int) Math.round(half * 2 / 4) + 1);
        double[] out = new double[count];
        for (int i = 0; i < count; i++) {
            out[i] = (half - 0.7) * (2.0 * i / (count - 1) - 1);
        }
        return out;
    }

    /** A sled under both lanes, on wheels. */
    private Mesh sled() {
        Mesh mesh = new Mesh();
        double y = under(0.11);
        double[] bays = bays();
        for (double z : bays) {
            beam(mesh, at(-Section.LANE - SLED, y, z), at(SLED, y, z), 0.1, look.accent, (int) z);
            for (int i = 0; i <= 2; i++) {
                double x = -Section.LANE - SLED + 0.25 + i * (Section.LANE + 2 * SLED - 0.5) / 2;
                block(mesh, at(x, under(0.3), z), 0.15, 0.1, 0.09, Skin.RUBBER, DARK);
            }
        }
        for (double x : new double[] {-Section.LANE - SLED, -Section.LANE / 2.0, SLED}) {
            beam(mesh, at(x, y, -half + 0.6), at(x, y, half - 0.6), 0.08, look.tie, 3);
        }
        return mesh.trim();
    }

    /** The rails across the track, with a stop at both ends of each. */
    private Mesh rails() {
        Mesh mesh = new Mesh();
        double y = under(0.48);
        double least = -Section.LANE - RAILS;
        double most = Section.LANE + RAILS;
        for (double z : bays()) {
            beam(mesh, at(least, y, z), at(most, y, z), 0.08, look.tie, (int) z);
            for (double x : new double[] {least + 0.08, most - 0.08}) {
                block(mesh, at(x, under(0.24), z), 0.08, 0.2, 0.14, Skin.STRIPE, look.accent);
            }
        }
        for (double x : new double[] {least, -Section.LANE / 2.0, Section.LANE / 2.0, most}) {
            beam(mesh, at(x, under(0.64), -half + 0.5), at(x, under(0.64), half - 0.5), 0.08, DARK, 5);
        }
        return mesh.trim();
    }
}
