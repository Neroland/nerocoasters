package za.co.neroland.nerocoasters.client.mesh;

import za.co.neroland.nerocoasters.track.Vec;

/**
 * The parts cars are put together from. Everything is placed around the point of the track a car stands on: x to the
 * right, y up, and forwards along minus z.
 */
final class CarKit {

    static final int GRAPHITE = 0xFF545B67;
    static final int DARK = 0xFF3A3F48;
    static final int LIME = 0xFFC8F02E;
    static final int STEEL = 0xFFC3CAD2;

    static final Vec RIGHT = new Vec(1, 0, 0);
    private static final Vec AHEAD = new Vec(0, 0, -1);
    /** The light samples of a car: the light it stands in, and lamps that shine by themselves. */
    private static final int SHADED = 0;
    private static final int LIT = 1;
    static final int SLOTS = 2;

    final Mesh mesh = new Mesh();
    /** Half a turn, for what looks backwards. */
    private boolean back;

    static Vec place(double x, double y, double ahead) {
        return new Vec(x, y, -ahead);
    }

    /** Whether the following boxes are turned to look backwards. */
    CarKit backwards(boolean yes) {
        back = yes;
        return this;
    }

    /** A box whose texture runs on over it, 32 pixels to a block. */
    void box(double x0, double x1, double y0, double y1, double back, double front, Skin skin, int colour) {
        Vec right = this.back ? RIGHT.times(-1) : RIGHT;
        Vec along = this.back ? AHEAD.times(-1) : AHEAD;
        mesh.box(Vec.ZERO, right, Vec.UP, along, new Vec(x0, y0, back), new Vec(x1, y1, front), skin, colour);
    }

    /** The same box on the left and on the right: from {@code in} to {@code out} of the middle. */
    void sides(double in, double out, double y0, double y1, double back, double front, Skin skin, int colour) {
        box(in, out, y0, y1, back, front, skin, colour);
        box(-out, -in, y0, y1, back, front, skin, colour);
    }

    /** A box of plates: each shows its whole part of the texture, with so many side by side and one behind another. */
    void plates(double x0, double x1, double y0, double y1, double back, double front, int across, int along,
            Skin skin, int colour) {
        for (int i = 0; i < across; i++) {
            double a = x0 + (x1 - x0) * i / across;
            double b = x0 + (x1 - x0) * (i + 1) / across;
            whole(at(a, y0, back), at(b, y0, back), at(b, y1, back), at(a, y1, back), way(0, 0, -1), skin, colour);
            whole(at(a, y0, front), at(b, y0, front), at(b, y1, front), at(a, y1, front), way(0, 0, 1), skin, colour);
            for (int j = 0; j < along; j++) {
                double c = back + (front - back) * j / along;
                double d = back + (front - back) * (j + 1) / along;
                whole(at(a, y0, c), at(b, y0, c), at(b, y0, d), at(a, y0, d), way(0, -1, 0), skin, colour);
                whole(at(a, y1, c), at(b, y1, c), at(b, y1, d), at(a, y1, d), way(0, 1, 0), skin, colour);
            }
        }
        for (int j = 0; j < along; j++) {
            double c = back + (front - back) * j / along;
            double d = back + (front - back) * (j + 1) / along;
            whole(at(x0, y0, c), at(x0, y0, d), at(x0, y1, d), at(x0, y1, c), way(-1, 0, 0), skin, colour);
            whole(at(x1, y0, c), at(x1, y0, d), at(x1, y1, d), at(x1, y1, c), way(1, 0, 0), skin, colour);
        }
    }

    /** Plates on the left and on the right. */
    void plateSides(double in, double out, double y0, double y1, double back, double front, int along, Skin skin,
            int colour) {
        plates(in, out, y0, y1, back, front, 1, along, skin, colour);
        plates(-out, -in, y0, y1, back, front, 1, along, skin, colour);
    }

    /** Something that shines: seen at full brightness in the dark. */
    void glow(double x0, double x1, double y0, double y1, double back, double front, Skin skin, int colour) {
        mesh.slot(LIT);
        plates(x0, x1, y0, y1, back, front, 1, 1, skin, colour);
        mesh.slot(SHADED);
    }

    void glowSides(double in, double out, double y0, double y1, double back, double front, int colour) {
        glow(in, out, y0, y1, back, front, Skin.SHINE, colour);
        glow(-out, -in, y0, y1, back, front, Skin.SHINE, colour);
    }

    /** One end of a {@link #taper}: half its width, its bottom and top, and how far ahead it is. */
    record End(double half, double low, double high, double ahead) {

        private Vec[] corners() {
            return new Vec[] {place(-half, low, ahead), place(half, low, ahead), place(half, high, ahead),
                place(-half, high, ahead)};
        }

        private Vec middle() {
            return place(0, (low + high) / 2, ahead);
        }
    }

    /** A nose: four sides from one end to another, and the front. */
    void taper(End from, End to, Skin side, Skin front, int colour, int tip) {
        Vec[] a = from.corners();
        Vec[] b = to.corners();
        Vec middle = from.middle().plus(to.middle()).times(0.5);
        for (int i = 0; i < 4; i++) {
            int j = (i + 1) % 4;
            whole(a[i], a[j], b[j], b[i], away(a[i], a[j], b[j], b[i], middle), side, colour);
        }
        whole(b[0], b[1], b[2], b[3], AHEAD, front, tip);
    }

    /** A flat plate with any four corners, thick upwards and seen from everywhere. */
    void slab(Vec a, Vec b, Vec c, Vec d, double thick, Skin skin, int colour) {
        Vec[] low = {a, b, c, d};
        Vec up = Vec.UP.times(thick);
        Vec middle = a.plus(b).plus(c).plus(d).times(0.25).plus(up.times(0.5));
        whole(a, b, c, d, Vec.UP.times(-1), skin, colour);
        whole(a.plus(up), b.plus(up), c.plus(up), d.plus(up), Vec.UP, skin, colour);
        for (int i = 0; i < 4; i++) {
            Vec from = low[i];
            Vec to = low[(i + 1) % 4];
            whole(from, to, to.plus(up), from.plus(up), away(from, to, to.plus(up), from.plus(up), middle), skin, colour);
        }
    }

    /** A flat disc of eight sides around the car's middle. */
    void disc(double radius, double y0, double y1, Skin skin, int colour) {
        Vec[] rim = ring(radius);
        Vec low = Vec.UP.times(y0);
        Vec high = Vec.UP.times(y1);
        Vec middle = Vec.UP.times((y0 + y1) / 2);
        for (int i = 0; i < 8; i++) {
            Vec a = rim[i];
            Vec b = rim[(i + 1) % 8];
            whole(a.plus(low), b.plus(low), b.plus(high), a.plus(high),
                    away(a.plus(low), b.plus(low), b.plus(high), a.plus(high), middle), skin, colour);
        }
        for (int i = 0; i < 3; i++) {
            flat(rim[i].plus(high), rim[i + 1].plus(high), rim[6 - i].plus(high), rim[7 - i].plus(high), middle, skin,
                    colour);
            flat(rim[i].plus(low), rim[i + 1].plus(low), rim[6 - i].plus(low), rim[7 - i].plus(low), middle, skin,
                    colour);
        }
    }

    /** Side {@code i} of a wall of eight around the car's middle. */
    void wall(int i, double in, double out, double y0, double y1, Skin skin, int colour) {
        Vec[] inner = ring(in);
        Vec[] outer = ring(out);
        int j = (i + 1) % 8;
        Vec low = Vec.UP.times(y0);
        slab(inner[i].plus(low), outer[i].plus(low), outer[j].plus(low), inner[j].plus(low), y1 - y0, skin, colour);
    }

    private static Vec[] ring(double radius) {
        Vec[] rim = new Vec[8];
        for (int i = 0; i < 8; i++) {
            double t = Math.PI * (i + 0.5) / 4;
            rim[i] = new Vec(Math.sin(t) * radius, 0, -Math.cos(t) * radius);
        }
        return rim;
    }

    /** Three wheels around the rail on one side, on their carrier; upside down where a car hangs from its rails. */
    void wheels(int side, double ahead, boolean hangs) {
        double way = hangs ? -1 : 1;
        carrier(side, -0.32, 0.17, ahead, way);
        for (int end = -1; end <= 1; end += 2) {
            wheel(side * TrackMesh.GAUGE, way * 0.09, ahead + end * 0.13, 0.1, 0.05);
            guide(side, -0.13, ahead + end * 0.13, way);
        }
        wheel(side * TrackMesh.GAUGE, way * -0.24, ahead, 0.085, 0.05);
        double in = side * 0.45;
        double out = side * 0.62;
        box(Math.min(in, out), Math.max(in, out), way * -0.24 - 0.02, way * -0.24 + 0.02, ahead - 0.03, ahead + 0.03,
                Skin.METAL, STEEL);
    }

    /** Wheels on and beside a strap of steel, clear of the wood it lies on. */
    void strapWheels(int side, double ahead) {
        carrier(side, -0.12, 0.17, ahead, 1);
        for (int end = -1; end <= 1; end += 2) {
            wheel(side * TrackMesh.GAUGE, 0.09, ahead + end * 0.13, 0.1, 0.05);
            guide(side, -0.08, ahead + end * 0.13, 1);
        }
    }

    private void carrier(int side, double low, double high, double ahead, double way) {
        double in = side * 0.62;
        double out = side * 0.67;
        box(Math.min(in, out), Math.max(in, out), Math.min(way * low, way * high), Math.max(way * low, way * high),
                ahead - 0.24, ahead + 0.24, Skin.METAL, GRAPHITE);
    }

    /** A wheel that lies against the outside of the rail. */
    private void guide(int side, double low, double ahead, double way) {
        double in = side * 0.525;
        double out = side * 0.62;
        box(Math.min(in, out), Math.max(in, out), Math.min(way * low, way * (low + 0.1)),
                Math.max(way * low, way * (low + 0.1)), ahead - 0.08, ahead + 0.08, Skin.RUBBER, DARK);
    }

    void wheel(double x, double y, double ahead, double radius, double half) {
        int sides = 8;
        Vec middle = place(x, y, ahead);
        Vec[] rim = new Vec[sides];
        for (int i = 0; i < sides; i++) {
            double t = 2 * Math.PI * i / sides;
            rim[i] = new Vec(0, Math.sin(t) * radius, Math.cos(t) * radius);
        }
        Vec aside = RIGHT.times(half);
        for (int i = 0; i < sides; i++) {
            Vec a = middle.plus(rim[i]);
            Vec b = middle.plus(rim[(i + 1) % sides]);
            flat(a.minus(aside), a.plus(aside), b.plus(aside), b.minus(aside), middle, Skin.RUBBER, DARK);
        }
        for (int face = -1; face <= 1; face += 2) {
            Vec at = middle.plus(aside.times(face));
            for (int i = 0; i < 3; i++) {
                flat(at.plus(rim[i]), at.plus(rim[i + 1]), at.plus(rim[6 - i]), at.plus(rim[(7 - i) % sides]), middle,
                        Skin.METAL, STEEL);
            }
        }
    }

    private Vec at(double x, double y, double ahead) {
        return back ? place(-x, y, -ahead) : place(x, y, ahead);
    }

    private Vec way(double x, double y, double ahead) {
        return at(x, y, ahead);
    }

    /** A flat quad seen from the side away from {@code inside}. */
    private void flat(Vec a, Vec b, Vec c, Vec d, Vec inside, Skin skin, int colour) {
        mesh.face(a, b, c, d, away(a, b, c, d, inside), skin, b.minus(a).length() * Skin.SCALE,
                d.minus(a).length() * Skin.SCALE, colour);
    }

    /** A quad that shows a whole part of the texture. */
    private void whole(Vec a, Vec b, Vec c, Vec d, Vec normal, Skin skin, int colour) {
        mesh.face(a, b, c, d, normal, skin, skin.width, skin.height, colour);
    }

    private static Vec away(Vec a, Vec b, Vec c, Vec d, Vec inside) {
        Vec normal = c.minus(a).cross(d.minus(b)).unit();
        return normal.dot(a.plus(c).times(0.5).minus(inside)) < 0 ? normal.times(-1) : normal;
    }
}
