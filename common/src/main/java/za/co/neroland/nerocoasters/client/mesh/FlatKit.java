package za.co.neroland.nerocoasters.client.mesh;

import za.co.neroland.nerocoasters.track.Vec;

/**
 * The round parts flat rides are put together from, on top of {@link CarKit}. Places are given as an angle, a distance
 * from an axis and a height along it. The axis stands upright, with angle 0 ahead and 90 to the right; that of a wheel
 * lies along the way ahead, with angle 0 at the bottom, counted the way the wheel turns.
 */
final class FlatKit {

    private static final Vec AHEAD = new Vec(0, 0, -1);
    private static final int LIT = 1;

    final CarKit kit = new CarKit();
    final Mesh mesh = kit.mesh;
    private final boolean wheel;

    FlatKit(boolean wheel) {
        this.wheel = wheel;
    }

    /** The way from the axis at this angle. */
    Vec out(double degrees) {
        double a = Math.toRadians(degrees);
        return wheel ? new Vec(-Math.sin(a), -Math.cos(a), 0) : new Vec(Math.sin(a), 0, -Math.cos(a));
    }

    Vec axis() {
        return wheel ? AHEAD : Vec.UP;
    }

    Vec at(double degrees, double r, double h) {
        return out(degrees).times(r).plus(axis().times(h));
    }

    /**
     * A round band whose outline runs from (r0, h0) to (r1, h1), in {@code parts} flat pieces that each show the whole
     * of the picture. It is seen from outside when the outline runs up, for {@code side} 1, and from inside for -1.
     *
     * @param second the colour of every other piece
     */
    void band(double r0, double h0, double r1, double h1, int side, int parts, Skin skin, int colour, int second) {
        for (int i = 0; i < parts; i++) {
            piece(360.0 * i / parts, 360.0 * (i + 1) / parts, r0, h0, r1, h1, side, skin, i % 2 == 0 ? colour : second);
        }
    }

    void band(double r0, double h0, double r1, double h1, int side, int parts, Skin skin, int colour) {
        band(r0, h0, r1, h1, side, parts, skin, colour, colour);
    }

    void piece(double from, double to, double r0, double h0, double r1, double h1, int side, Skin skin, int colour) {
        double l = Math.hypot(r1 - r0, h1 - h0);
        double nr = side * (h1 - h0) / l;
        double nh = -side * (r1 - r0) / l;
        Vec a = at(from, r0, h0);
        Vec b = at(to, r0, h0);
        Vec c = at(to, r1, h1);
        Vec d = at(from, r1, h1);
        Vec na = out(from).times(nr).plus(axis().times(nh));
        Vec nb = out(to).times(nr).plus(axis().times(nh));
        // The picture stands upright: its top edge lies along the end of the outline.
        float u0 = skin.u(0);
        float u1 = skin.u(skin.width);
        float v0 = skin.v(skin.height);
        float v1 = skin.v(0);
        // A band that ends in a point has no far side to tell which way round it is.
        if (c.minus(a).cross(d.minus(b)).dot(na.plus(nb)) >= 0) {
            mesh.vertex(a, u0, v0, na, colour);
            mesh.vertex(b, u1, v0, nb, colour);
            mesh.vertex(c, u1, v1, nb, colour);
            mesh.vertex(d, u0, v1, na, colour);
        } else {
            mesh.vertex(d, u0, v1, na, colour);
            mesh.vertex(c, u1, v1, nb, colour);
            mesh.vertex(b, u1, v0, nb, colour);
            mesh.vertex(a, u0, v0, na, colour);
        }
    }

    /** A ring of square section. */
    void hoop(double r0, double r1, double h0, double h1, int parts, Skin skin, int colour) {
        band(r1, h0, r1, h1, 1, parts, skin, colour);
        band(r0, h0, r0, h1, -1, parts, skin, colour);
        band(r0, h1, r1, h1, -1, parts, skin, colour);
        band(r0, h0, r1, h0, 1, parts, skin, colour);
    }

    /** A box that stands at a place round the axis: x across, y along the axis and z outwards. */
    void block(double degrees, double r, double h, Vec low, Vec high, Skin skin, int colour) {
        Vec out = out(degrees);
        mesh.box(at(degrees, r, h), out.cross(axis()), axis(), out, low, high, skin, colour);
    }

    /** A round bar between two points. */
    void rod(Vec from, Vec to, double radius, int sides, Skin skin, int colour) {
        Vec along = to.minus(from).unit();
        mesh.tube(from, to, Math.abs(along.y()) > 0.9 ? CarKit.RIGHT : Vec.UP, radius, sides, 0, 0, skin, colour);
    }

    /** A square bar between two points. */
    void beam(Vec from, Vec to, double wide, double high, Skin skin, int colour) {
        Vec along = to.minus(from).unit();
        mesh.beam(from, to, Math.abs(along.y()) > 0.9 ? CarKit.RIGHT : Vec.UP, wide, high, skin, colour, 0, true);
    }

    /** What follows shines by itself, or takes the light it stands in. */
    void shines(boolean yes) {
        mesh.slot(yes ? LIT : 0);
    }

    /** A light bulb on something that faces {@code way}: a small box, bright from every side. */
    void bulb(Vec at, Vec way, double half, int colour) {
        Vec up = Math.abs(way.y()) > 0.9 ? CarKit.RIGHT : Vec.UP;
        Vec u = up.without(way).unit();
        Vec r = way.cross(u);
        int from = mesh.count();
        mesh.box(at, r, u, way, new Vec(-half, -half, 0), new Vec(half, half, half * 1.3), Skin.LAMP, colour);
        // What turns about its axis has no side that is always up.
        mesh.facing(from, wheel ? way : Vec.UP);
    }

    /** A soft shine in front of a light with a bright middle, for a mesh that is {@link Mesh#fading}. */
    void halo(Vec at, Vec way, double radius, int colour, int clear) {
        glow(at, way, radius * 1.7, colour, clear);
        glow(at.plus(way.times(0.02)), way, radius * 0.6, FlatPaint.WHITE, Math.min(255, clear * 2));
    }

    /** A soft shine without a middle. */
    void glow(Vec at, Vec way, double radius, int colour, int clear) {
        Vec up = Math.abs(way.y()) > 0.9 ? CarKit.RIGHT : Vec.UP;
        Vec u = up.without(way).unit();
        Vec r = way.cross(u);
        int middle = colour & 0xFFFFFF | clear << 24;
        int edge = colour & 0xFFFFFF;
        for (int i = 0; i < 8; i += 2) {
            fade(at, way, middle);
            for (int k = 0; k < 3; k++) {
                double t = Math.PI * (i + k) / 4;
                fade(at.plus(r.times(Math.cos(t) * radius)).plus(u.times(Math.sin(t) * radius)), way, edge);
            }
        }
    }

    private void fade(Vec at, Vec way, int colour) {
        mesh.vertex(at, Skin.SHINE.u(16), Skin.SHINE.v(16), way, colour);
    }

    /** A flat star of five points, seen from the side {@code way} points to. */
    void star(Vec at, Vec way, Vec up, double radius, double thick, Skin skin, int colour) {
        Vec right = up.cross(way);
        Vec[] rim = new Vec[10];
        for (int i = 0; i < 10; i++) {
            double t = Math.PI * i / 5;
            double r = i % 2 == 0 ? radius : radius * 0.45;
            rim[i] = at.plus(right.times(Math.sin(t) * r)).plus(up.times(Math.cos(t) * r));
        }
        Vec tip = at.plus(way.times(thick));
        for (int i = 0; i < 10; i += 2) {
            Vec point = rim[i];
            Vec left = rim[(i + 9) % 10];
            Vec next = rim[i + 1];
            for (int half = 0; half < 2; half++) {
                Vec notch = half == 0 ? left : next;
                Vec normal = point.minus(tip).cross(notch.minus(tip)).unit();
                normal = normal.dot(way) < 0 ? normal.times(-1) : normal;
                mesh.quad(tip, point, notch, notch, normal, skin.u(0), skin.v(0), skin.u(skin.width), skin.v(skin.height),
                        Paint.shade(colour, half == 0 ? 0.86 : 1));
            }
        }
    }

    Mesh done() {
        return mesh.trim();
    }
}
