package za.co.neroland.nerocoasters.client.mesh;

import za.co.neroland.nerocoasters.track.Vec;

/**
 * What the guests of the Carousel ride on. Measured from the hips of who sits on it; the legs are to both sides of the
 * body ahead of that, so nothing wide is there above the saddle.
 */
final class MountMesh {

    static final int KINDS = 4;
    /** How high the back of a mount is, and where the middle of its body is. */
    private static final double SADDLE = -0.12;
    private static final double BODY = -0.46;
    private static final double POLE = 0.62;

    private MountMesh() {
    }

    static Mesh of(int kind, int colour, boolean fine) {
        CarKit kit = new CarKit();
        switch (kind) {
            case 0 -> rocket(kit, colour, fine);
            case 1 -> beast(kit, colour, fine);
            case 2 -> rover(kit, colour, fine);
            default -> comet(kit, colour, fine);
        }
        kit.box(-0.17, 0.17, SADDLE - 0.05, SADDLE + 0.02, -0.28, 0.24, Skin.SEAT, 0xFF7A3B2E);
        kit.box(-0.19, 0.19, SADDLE - 0.02, SADDLE + 0.14, -0.35, -0.27, Skin.SEAT, 0xFF7A3B2E);
        // What to hold on to, on the pole.
        kit.box(-0.2, 0.2, 0.26, 0.31, POLE - 0.025, POLE + 0.025, Skin.RUBBER, CarKit.LIME);
        return kit.mesh.trim();
    }

    /** A round body along the way ahead: pairs of how thick it is and how far ahead. */
    private static Mesh round(int sides, Skin skin, int colour, double... line) {
        FlatKit flat = new FlatKit(true);
        for (int i = 0; i + 3 < line.length; i += 2) {
            flat.band(line[i], line[i + 1], line[i + 2], line[i + 3], 1, sides, skin, colour);
        }
        return flat.done();
    }

    private static void rocket(CarKit kit, int colour, boolean fine) {
        int sides = fine ? 10 : 6;
        Vec middle = new Vec(0, BODY, 0);
        kit.mesh.add(round(sides, Skin.HULL, FlatPaint.WHITE, 0.24, -0.72, 0.33, -0.3, 0.33, 0.85), middle);
        kit.mesh.add(round(sides, Skin.METAL, colour, 0.33, 0.85, 0.25, 1.2, 0.13, 1.47, 0.02, 1.6), middle);
        kit.mesh.add(round(sides, Skin.METAL, CarKit.LIME, 0.345, 0.78, 0.345, 0.88), middle);
        kit.mesh.add(round(sides, Skin.METAL, CarKit.GRAPHITE, 0.02, -0.7, 0.3, -0.95, 0.2, -0.72), middle);
        for (int side = -1; side <= 1; side += 2) {
            fin(kit, new Vec(side, 0, 0), colour);
        }
        fin(kit, new Vec(0, -1, 0), colour);
        flame(kit, -0.8, 0.2, -1.45, 0xFFFFB02E);
        if (fine) {
            flame(kit, -0.8, 0.11, -1.25, 0xFFFFF3B0);
            for (int side = -1; side <= 1; side += 2) {
                FlatKit flat = new FlatKit(false);
                flat.star(new Vec(side * 0.335, BODY - 0.02, 0.45), new Vec(side, 0, 0), Vec.UP, 0.17, 0.03, Skin.METAL, colour);
                kit.mesh.add(flat.mesh);
                kit.box(side > 0 ? 0.29 : -0.37, side > 0 ? 0.37 : -0.29, BODY - 0.1, BODY + 0.1, 0.95, 1.13, Skin.LAMP, 0xFF9FE6FF);
            }
        }
    }

    /** A swept fin that stands out of a round body to {@code way}. */
    private static void fin(CarKit kit, Vec way, int colour) {
        Vec up = new Vec(way.y(), way.x(), 0).times(0.03);
        Vec at = new Vec(0, BODY, 0);
        Vec[] low = {at.plus(way.times(0.28)).plus(CarKit.place(0, 0, -0.1)), at.plus(way.times(0.62)).plus(CarKit.place(0, 0, -0.75)),
            at.plus(way.times(0.62)).plus(CarKit.place(0, 0, -0.98)), at.plus(way.times(0.24)).plus(CarKit.place(0, 0, -0.68))};
        plate(kit.mesh, low, up, colour);
    }

    /** A flat plate with four corners, {@code half} thick to both sides. */
    private static void plate(Mesh mesh, Vec[] corner, Vec half, int colour) {
        Vec middle = corner[0].plus(corner[1]).plus(corner[2]).plus(corner[3]).times(0.25);
        for (int side = -1; side <= 1; side += 2) {
            Vec by = half.times(side);
            mesh.face(corner[0].plus(by), corner[1].plus(by), corner[2].plus(by), corner[3].plus(by), by.unit(), Skin.METAL, 24, 24, colour);
        }
        for (int i = 0; i < 4; i++) {
            Vec a = corner[i];
            Vec b = corner[(i + 1) % 4];
            Vec out = b.minus(a).cross(half).unit();
            out = out.dot(a.minus(middle)) < 0 ? out.times(-1) : out;
            mesh.face(a.plus(half), b.plus(half), b.minus(half), a.minus(half), out, Skin.METAL, 24, 2, Paint.shade(colour, 0.8));
        }
    }

    private static void flame(CarKit kit, double from, double wide, double to, int colour) {
        FlatKit flat = new FlatKit(true);
        flat.shines(true);
        flat.band(0.01, to, wide, from - 0.2, 1, 6, Skin.SHINE, colour);
        flat.band(wide, from - 0.2, wide * 0.7, from, 1, 6, Skin.SHINE, colour);
        kit.mesh.add(flat.mesh, new Vec(0, BODY, 0));
    }

    /** Four legs in the middle of a jump, a long neck, horns and a tail that ends in a star. */
    private static void beast(CarKit kit, int colour, boolean fine) {
        int pale = Paint.shade(colour, 1.35);
        int dark = Paint.shade(colour, 0.7);
        kit.box(-0.24, 0.24, -0.66, SADDLE - 0.05, -0.62, 0.86, Skin.SLEEK, colour);
        kit.taper(new CarKit.End(0.24, -0.66, SADDLE - 0.05, 0.86), new CarKit.End(0.16, -0.5, -0.14, 1.02), Skin.SLEEK, Skin.SLEEK, colour, pale);
        limb(kit, 0, new Vec(0, -0.34, -0.9), new Vec(0, 0.34, -1.24), 0.15, colour);
        // The head, with ears and two horns that shine.
        kit.box(-0.17, 0.17, 0.26, 0.56, 1.06, 1.42, Skin.SLEEK, colour);
        kit.taper(new CarKit.End(0.15, 0.26, 0.5, 1.42), new CarKit.End(0.1, 0.27, 0.41, 1.7), Skin.SLEEK, Skin.SLEEK, pale, dark);
        for (int side = -1; side <= 1; side += 2) {
            limb(kit, side * 0.17, new Vec(0, -0.52, -0.72), new Vec(0, -0.7, -1.08), 0.08, colour);
            limb(kit, side * 0.17, new Vec(0, -0.68, -1.06), new Vec(0, -0.98, -0.9), 0.06, dark);
            limb(kit, side * 0.17, new Vec(0, -0.5, 0.5), new Vec(0, -0.76, 0.72), 0.09, colour);
            limb(kit, side * 0.17, new Vec(0, -0.74, 0.7), new Vec(0, -0.86, 1.08), 0.06, dark);
            kit.box(side > 0 ? 0.15 : -0.19, side > 0 ? 0.19 : -0.15, 0.4, 0.5, 1.24, 1.34, Skin.METAL, 0xFF141820);
            kit.mesh.slot(1);
            limb(kit, side * 0.1, new Vec(0, 0.55, -1.2), new Vec(0, 0.86, -1.08), 0.04, CarKit.LIME);
            kit.mesh.slot(0);
        }
        // Its mane.
        for (int i = 0; fine && i < 4; i++) {
            double t = i / 3.0;
            double ahead = 0.72 + t * 0.32;
            double up = -0.12 + t * 0.6;
            kit.box(-0.045, 0.045, up, up + 0.22, ahead - 0.08, ahead + 0.1, Skin.SLEEK, pale);
        }
        limb(kit, 0, new Vec(0, -0.26, 0.6), new Vec(0, -0.08, 0.98), 0.06, dark);
        FlatKit star = new FlatKit(false);
        star.shines(true);
        for (int side = -1; side <= 1; side += 2) {
            star.star(new Vec(side * 0.02, 0.02, 1.12), new Vec(side, 0, 0), Vec.UP, 0.24, 0.06, Skin.SHINE, FlatPaint.WARM);
        }
        kit.mesh.add(star.mesh);
        if (fine) {
            for (int side = -1; side <= 1; side += 2) {
                double in = side > 0 ? 0.235 : -0.265;
                kit.box(in, in + 0.03, -0.62, SADDLE - 0.03, -0.24, 0.2, Skin.CLOTH, FlatPaint.WHITE);
                kit.box(in - 0.002, in + 0.032, -0.66, -0.6, -0.26, 0.22, Skin.METAL, FlatPaint.BRASS);
            }
        }
    }

    private static void limb(CarKit kit, double x, Vec from, Vec to, double half, int colour) {
        Vec by = new Vec(x, 0, 0);
        kit.mesh.beam(from.plus(by), to.plus(by), CarKit.RIGHT, half, half, Skin.SLEEK, colour, 0, true);
    }

    /** Six fat wheels, a dish and headlights. */
    private static void rover(CarKit kit, int colour, boolean fine) {
        kit.plates(-0.28, 0.28, -0.6, -0.3, -0.72, 0.95, 1, 2, Skin.HULL, FlatPaint.WHITE);
        kit.plates(-0.2, 0.2, -0.3, SADDLE - 0.05, -0.62, 0.86, 1, 2, Skin.HULL, colour);
        kit.taper(new CarKit.End(0.28, -0.6, -0.18, 0.95), new CarKit.End(0.22, -0.52, -0.34, 1.25), Skin.HULL, Skin.GRATE, colour, CarKit.STEEL);
        for (int side = -1; side <= 1; side += 2) {
            for (int i = -1; i <= 1; i++) {
                kit.wheel(side * 0.4, -0.72, 0.12 + i * 0.6, fine ? 0.24 : 0.23, 0.09);
            }
            if (fine) {
                kit.mesh.bar(CarKit.place(side * 0.34, -0.55, -0.6), CarKit.place(side * 0.34, -0.55, 0.84), Vec.UP, 0.035, Skin.METAL, CarKit.LIME);
            }
            kit.glow(side > 0 ? 0.07 : -0.21, side > 0 ? 0.21 : -0.07, -0.49, -0.37, 1.22, 1.28, Skin.LAMP, FlatPaint.WARM);
        }
        // A mast with a camera for eyes, and a dish behind the seat.
        kit.box(-0.035, 0.035, -0.2, 0.36, 0.98, 1.05, Skin.METAL, CarKit.STEEL);
        kit.box(-0.17, 0.17, 0.34, 0.54, 0.92, 1.14, Skin.HULL, FlatPaint.WHITE);
        kit.glow(-0.13, -0.03, 0.39, 0.49, 1.13, 1.17, Skin.LAMP, 0xFF9FE6FF);
        kit.glow(0.03, 0.13, 0.39, 0.49, 1.13, 1.17, Skin.LAMP, 0xFF9FE6FF);
        kit.box(-0.03, 0.03, -0.2, 0.26, -0.63, -0.57, Skin.METAL, CarKit.STEEL);
        FlatKit dish = new FlatKit(true);
        dish.band(0.03, -0.02, 0.17, -0.06, -1, 8, Skin.METAL, FlatPaint.WHITE);
        dish.band(0.17, -0.06, 0.28, -0.18, -1, 8, Skin.METAL, FlatPaint.WHITE);
        dish.band(0.03, -0.04, 0.17, -0.08, 1, 8, Skin.METAL, CarKit.STEEL);
        dish.band(0.17, -0.08, 0.28, -0.18, 1, 8, Skin.METAL, CarKit.STEEL);
        // It looks back over the tail.
        kit.mesh.add(dish.mesh, new Vec(0, 0.36, 0.62));
        if (fine) {
            kit.box(-0.015, 0.015, 0.2, 0.52, -0.6, -0.57, Skin.METAL, CarKit.GRAPHITE);
            kit.glow(-0.03, 0.03, 0.52, 0.58, -0.62, -0.56, Skin.LAMP, 0xFFFF4438);
            kit.box(-0.24, 0.24, -0.56, -0.34, -0.8, -0.71, Skin.GRATE, CarKit.GRAPHITE);
        }
    }

    /** A ball of ice with a burning tail in three streamers. */
    private static void comet(CarKit kit, int colour, boolean fine) {
        int ice = 0xFFBFEFFF;
        FlatKit ball = new FlatKit(true);
        double[][] line = {{0.02, -0.52}, {0.3, -0.42}, {0.46, -0.16}, {0.46, 0.16}, {0.3, 0.42}, {0.02, 0.52}};
        for (int i = 0; i + 1 < line.length; i++) {
            ball.band(line[i][0], line[i][1], line[i + 1][0], line[i + 1][1], 1, fine ? 10 : 6, Skin.STONE, ice, Paint.shade(ice, 0.88));
        }
        kit.mesh.add(ball.mesh, new Vec(0, -0.38, -1.1));
        int sides = fine ? 8 : 5;
        Vec middle = new Vec(0, BODY, 0);
        kit.mesh.add(round(sides, Skin.SLEEK, colour, 0.16, -0.7, 0.29, -0.1, 0.32, 0.9), middle);
        for (int i = 0; i < 3; i++) {
            Vec from = new Vec((i - 1) * 0.17, BODY + (i == 1 ? 0.06 : -0.08), 0.45);
            Vec to = new Vec((i - 1) * 0.36, BODY + (i == 1 ? 0.32 : -0.14), i == 1 ? 1.75 : 1.4);
            tail(kit.mesh, from, to, i == 1 ? FlatPaint.WARM : 0xFF7FD8FF);
        }
        kit.mesh.slot(1);
        for (int i = 0; fine && i < 5; i++) {
            double t = Math.toRadians(72 * i + 20);
            Vec at = new Vec(Math.cos(t) * 0.36, -0.38 + Math.sin(t) * 0.36, -1.38);
            kit.mesh.box(at, CarKit.RIGHT, Vec.UP, new Vec(0, 0, -1), new Vec(-0.06, -0.06, -0.05), new Vec(0.06, 0.06, 0.05), Skin.SHINE, 0xFF7FD8FF);
        }
        kit.mesh.slot(0);
        for (int side = -1; side <= 1; side += 2) {
            // A face for the small ones.
            kit.box(side > 0 ? 0.1 : -0.2, side > 0 ? 0.2 : -0.1, -0.36, -0.18, 1.55, 1.6, Skin.METAL, 0xFF141820);
        }
    }

    /** Four sides that run out into a point, shining by themselves. */
    private static void tail(Mesh mesh, Vec from, Vec to, int colour) {
        Vec along = to.minus(from).unit();
        Vec up = Vec.UP.without(along).unit();
        Vec right = along.cross(up);
        Vec[] ring = {up.times(0.17), right.times(0.1), up.times(-0.17), right.times(-0.1)};
        mesh.slot(1);
        for (int i = 0; i < 4; i++) {
            Vec a = ring[i];
            Vec b = ring[(i + 1) % 4];
            mesh.quad(from.plus(a), from.plus(b), to, to, a.plus(b).unit(), Skin.SHINE.u(0), Skin.SHINE.v(0), Skin.SHINE.u(32), Skin.SHINE.v(32), colour);
        }
        mesh.slot(0);
    }
}
