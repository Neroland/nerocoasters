package za.co.neroland.nerocoasters.client.mesh;

import java.util.List;

import za.co.neroland.nerocoasters.flat.FlatKind;
import za.co.neroland.nerocoasters.ride.Family.Seat;
import za.co.neroland.nerocoasters.track.Vec;

/** The Drop Tower and the mast it shares with the Star Flyer: a lattice between four posts. */
final class TowerMesh {

    /** The posts stand this far to both sides of the middle, and are this thick at most. */
    static final double MAST = 1;
    static final double FACE = MAST + 0.17;
    /** Blocks between two level beams. */
    private static final double FIELD = 2;
    /** What the guests sit on is measured from here: this far from the middle, and this high over the ground. */
    private static final double OUT = 2.2;
    private static final double SEAT = 0.95;
    /** The carriage: its inside, clear of the mast, and its four walls the seats are fixed to. */
    private static final double INSIDE = 1.32;
    private static final double WALL = 2.28;
    private static final double HALF = 1.72;
    private static final double LOW = 0.5;
    private static final double HIGH = 2.45;
    private static final double BAR_UP = 0.93;
    private static final int COPPER = 0xFFD98A4B;
    private static final int RED = 0xFFFF4438;

    private final double height;
    private final FlatPaint paint;

    TowerMesh(int size, FlatPaint paint) {
        height = FlatKind.DROP_TOWER.height(size);
        this.paint = paint;
    }

    /** The lattice of a mast up to {@code top}. */
    static void mast(FlatKit flat, double top, FlatPaint paint, boolean fine) {
        int post = paint.steel(0xFF6A7280);
        int brace = paint.steel(0xFF8A93A0);
        int fields = (int) Math.round(top / FIELD);
        double each = top / fields;
        for (int i = 0; i < fields; i++) {
            double y = each * i;
            for (int side = 0; side < 4; side++) {
                double a = side * 90;
                Vec out = flat.out(a).times(MAST);
                Vec along = flat.out(a + 90).times(MAST);
                Vec left = out.minus(along);
                Vec right = out.plus(along);
                boolean swap = (i + side) % 2 == 0;
                flat.beam((swap ? left : right).plus(Vec.UP.times(y + 0.06)), (swap ? right : left).plus(Vec.UP.times(y + each - 0.06)),
                        fine ? 0.055 : 0.08, fine ? 0.055 : 0.08, Skin.METAL, brace);
                if (fine) {
                    flat.beam(left.plus(Vec.UP.times(y + each)), right.plus(Vec.UP.times(y + each)), 0.06, 0.06, Skin.METAL, post);
                }
            }
        }
    }

    Mesh fixed(boolean fine) {
        FlatKit flat = new FlatKit(false);
        mast(flat, height, paint, fine);
        double fins = (9.8 * (height - 4) + 37.5) / 34.8 + 2.2;
        for (int side = 0; side < 4; side++) {
            double a = side * 90;
            // Copper fins the magnets of the carriage run over, from the ground to where it is caught.
            for (int fin = -1; fin <= 1; fin += 2) {
                double x = fin * 0.42;
                flat.block(a, FACE, 0, new Vec(x - 0.03, 0.25, -0.05), new Vec(x + 0.03, fins, 0.11), Skin.METAL, COPPER);
                flat.block(a, FACE, 0, new Vec(x - 0.05, fins, -0.05), new Vec(x + 0.05, fins + 0.3, 0.12), Skin.METAL, CarKit.LIME);
                if (fine) {
                    for (double y = 0.6; y < fins; y += 1.5) {
                        flat.block(a, FACE, y, new Vec(x - 0.06, 0, -0.09), new Vec(x + 0.06, 0.12, 0.05), Skin.METAL, CarKit.GRAPHITE);
                    }
                }
            }
            if (fine) {
                flat.block(a, FACE, 0, new Vec(-0.06, 0.1, -0.3), new Vec(0.06, height - 0.6, -0.12), Skin.CHAIN, CarKit.STEEL);
            }
        }
        cap(flat, fine);
        return flat.done();
    }

    private void cap(FlatKit flat, boolean fine) {
        int body = paint.main(0xFFE5484D);
        flat.kit.plates(-1.45, 1.45, height - 0.85, height - 0.7, -1.45, 1.45, 1, 1, Skin.GRATE, CarKit.GRAPHITE);
        flat.kit.plates(-1.3, 1.3, height - 0.7, height + 0.25, -1.3, 1.3, 2, 2, Skin.HULL, body);
        flat.kit.box(-1.5, 1.5, height + 0.25, height + 0.38, -1.5, 1.5, Skin.METAL, CarKit.LIME);
        // A roof of four faces that ends in a needle.
        Vec tip = new Vec(0, height + 1.75, 0);
        for (int side = 0; side < 4; side++) {
            Vec a = flat.at(side * 90 - 45, 1.42 * Math.sqrt(2), height + 0.38);
            Vec b = flat.at(side * 90 + 45, 1.42 * Math.sqrt(2), height + 0.38);
            Vec c = flat.at(side * 90 + 45, 0.16 * Math.sqrt(2), tip.y());
            Vec d = flat.at(side * 90 - 45, 0.16 * Math.sqrt(2), tip.y());
            Vec normal = flat.out(side * 90).times(tip.y() - a.y()).plus(Vec.UP.times(1.26)).unit();
            flat.mesh.face(a, b, c, d, normal, Skin.PANEL, 64, 40, Paint.shade(body, 0.85));
            for (int wheel = -1; fine && wheel <= 1; wheel += 2) {
                // The sheaves the ropes run over.
                flat.block(side * 90, 1.3, height - 0.25, new Vec(wheel * 0.55 - 0.07, -0.3, 0), new Vec(wheel * 0.55 + 0.07, 0.3, 0.16),
                        Skin.RUBBER, CarKit.DARK);
            }
            flat.shines(true);
            flat.block(side * 90, 1.3, height - 0.22, new Vec(-0.32, -0.32, 0), new Vec(0.32, 0.32, 0.05), Skin.STAR, CarKit.LIME);
            flat.shines(false);
        }
        flat.rod(tip.minus(new Vec(0, 0.1, 0)), tip.plus(new Vec(0, 0.55, 0)), 0.05, 5, Skin.METAL, CarKit.STEEL);
    }

    /** The lamp on the needle. */
    Mesh beacon() {
        FlatKit flat = new FlatKit(false);
        flat.shines(true);
        flat.kit.plates(-0.15, 0.15, height + 2.25, height + 2.55, -0.15, 0.15, 1, 1, Skin.LAMP, RED);
        return flat.done();
    }

    Mesh beaconHalo() {
        FlatKit flat = new FlatKit(false);
        flat.mesh.fading();
        for (int side = 0; side < 4; side++) {
            flat.halo(new Vec(0, height + 2.4, 0).plus(flat.out(side * 90).times(0.18)), flat.out(side * 90), 0.9, RED, 150);
        }
        return flat.done();
    }

    /** Lamps up the mast. */
    Mesh bulbs(int group, boolean fine, boolean halo) {
        FlatKit flat = new FlatKit(false);
        if (halo) {
            flat.mesh.fading();
        }
        flat.shines(!halo);
        int all = (int) Math.round(height / FIELD);
        for (int i = 0; i < all; i++) {
            if (i % 4 != group || i >= all - 1) {
                continue;
            }
            for (int side = 0; side < 4; side++) {
                Vec at = flat.at(side * 90, MAST + 0.05, FIELD * (i + 1));
                if (halo) {
                    flat.halo(at.plus(flat.out(side * 90).times(0.15)), flat.out(side * 90), 0.55, FlatPaint.WARM, 130);
                } else {
                    flat.block(side * 90, MAST + 0.05, FIELD * (i + 1), new Vec(-0.3, fine ? -0.06 : -0.1, 0),
                            new Vec(0.3, fine ? 0.06 : 0.1, 0.07), Skin.SHINE, FlatPaint.WARM);
                }
            }
        }
        return flat.done();
    }

    /** The ring round the mast that carries the seats, measured from the ground while it is down. */
    Mesh carriage(boolean fine) {
        FlatKit flat = new FlatKit(false);
        int body = paint.main(0xFFE5484D);
        int dark = 0xFF2C3340;
        double corner = (HALF + WALL) / Math.sqrt(2);
        double slant = (WALL - HALF) / Math.sqrt(2);
        for (int side = 0; side < 4; side++) {
            double a = side * 90;
            flat.block(a, 0, 0, new Vec(-HALF, LOW, WALL - 0.12), new Vec(HALF, HIGH, WALL), Skin.PANEL, dark);
            flat.block(a + 45, 0, 0, new Vec(-slant, LOW, corner - 0.12), new Vec(slant, HIGH, corner), Skin.HULL, body);
            // The lit collar over the seats, and a skirt below them.
            flat.shines(true);
            flat.block(a, 0, 0, new Vec(-HALF - 0.03, HIGH - 0.05, WALL - 0.1), new Vec(HALF + 0.03, HIGH + 0.13, WALL + 0.07), Skin.SHINE,
                    CarKit.LIME);
            flat.block(a + 45, 0, 0, new Vec(-slant - 0.03, HIGH - 0.05, corner - 0.1), new Vec(slant + 0.03, HIGH + 0.13, corner + 0.07),
                    Skin.SHINE, CarKit.LIME);
            flat.shines(false);
            flat.block(a, 0, 0, new Vec(-HALF - 0.04, HIGH + 0.13, WALL - 0.3), new Vec(HALF + 0.04, HIGH + 0.42, WALL + 0.12), Skin.HULL, body);
            flat.block(a + 45, 0, 0, new Vec(-slant - 0.04, HIGH + 0.13, corner - 0.3), new Vec(slant + 0.04, HIGH + 0.42, corner + 0.12),
                    Skin.HULL, body);
            flat.block(a, 0, 0, new Vec(-HALF, LOW - 0.14, WALL - 0.3), new Vec(HALF, LOW, WALL + 0.05), Skin.METAL, body);
            flat.block(a + 45, 0, 0, new Vec(-slant, LOW - 0.14, corner - 0.3), new Vec(slant, LOW, corner + 0.05), Skin.METAL, body);
            deck(flat, a, HIGH + 0.4, 1);
            deck(flat, a, LOW - 0.1, -1);
            // The inside, seen from above and below through the lattice.
            flat.block(a, 0, 0, new Vec(-INSIDE, LOW, INSIDE), new Vec(INSIDE, HIGH + 0.4, INSIDE + 0.05), Skin.METAL, CarKit.GRAPHITE);
            if (fine) {
                for (int end = 0; end < 2; end++) {
                    for (int way = -1; way <= 1; way += 2) {
                        // Rollers that run on the posts.
                        double y = end == 0 ? LOW + 0.15 : HIGH + 0.45;
                        flat.block(a, 0, y, new Vec(way * 0.98 - 0.07, -0.13, FACE + 0.01), new Vec(way * 0.98 + 0.07, 0.13, INSIDE + 0.1),
                                Skin.RUBBER, CarKit.DARK);
                    }
                }
                flat.shines(true);
                flat.block(a + 45, 0, (LOW + HIGH) / 2, new Vec(-0.24, -0.24, corner), new Vec(0.24, 0.24, corner + 0.03), Skin.STAR,
                        CarKit.LIME);
                flat.shines(false);
            }
        }
        return flat.done();
    }

    /** A quarter of the lid or the floor between the walls and the mast. */
    private static void deck(FlatKit flat, double a, double y, int way) {
        double corner = (HALF + WALL) / Math.sqrt(2);
        double slant = (WALL - HALF) / Math.sqrt(2);
        Vec left = flat.out(a - 90);
        Vec out = flat.out(a);
        Vec up = Vec.UP.times(y);
        Vec p = out.times(WALL).plus(left.times(HALF)).plus(up);
        Vec q = out.times(WALL).minus(left.times(HALF)).plus(up);
        Vec r = out.times(INSIDE).minus(left.times(INSIDE)).plus(up);
        Vec s = out.times(INSIDE).plus(left.times(INSIDE)).plus(up);
        flat.mesh.face(p, q, r, s, Vec.UP.times(way), Skin.GRATE, 64, 32, CarKit.GRAPHITE);
        Vec out45 = flat.out(a + 45);
        Vec side45 = flat.out(a - 45);
        Vec t = out45.times(corner).plus(side45.times(slant)).plus(up);
        Vec u = out45.times(corner).minus(side45.times(slant)).plus(up);
        Vec v = out45.times(INSIDE * Math.sqrt(2)).plus(up);
        flat.mesh.face(t, u, v, v, Vec.UP.times(way), Skin.GRATE, 32, 32, CarKit.GRAPHITE);
    }

    /** One row of four seats without its bars. */
    Mesh row(boolean fine) {
        CarKit kit = new CarKit();
        int body = paint.main(0xFFE5484D);
        double back = WALL - OUT;
        kit.box(-HALF, HALF, -0.34, -0.22, back, back + 0.3, Skin.METAL, CarKit.GRAPHITE);
        for (Seat seat : FlatKind.DROP_TOWER.seats()) {
            double x = -seat.aside();
            kit.plates(x - 0.3, x + 0.3, -0.24, -0.1, back + 0.05, 0.86, 1, 1, Skin.SEAT, 0xFF3A404C);
            kit.plates(x - 0.3, x + 0.3, -0.12, 0.95, back, back + 0.17, 1, 1, Skin.PAD, 0xFF3A404C);
            if (!fine) {
                continue;
            }
            kit.plates(x - 0.22, x + 0.22, 0.95, 1.32, back, back + 0.15, 1, 1, Skin.PAD, body);
            kit.box(x - 0.36, x - 0.3, -0.2, 0.85, back, back + 0.34, Skin.HULL, body);
            kit.box(x + 0.3, x + 0.36, -0.2, 0.85, back, back + 0.34, Skin.HULL, body);
            kit.box(x - 0.36, x - 0.3, -0.2, 0.06, back + 0.34, 0.74, Skin.HULL, body);
            kit.box(x + 0.3, x + 0.36, -0.2, 0.06, back + 0.34, 0.74, Skin.HULL, body);
            kit.glow(x - 0.2, x + 0.2, -0.22, -0.15, 0.86, 0.885, Skin.SHINE, CarKit.LIME);
            kit.box(x - 0.09, x + 0.09, -0.36, -0.22, 0.3, 0.7, Skin.METAL, CarKit.DARK);
        }
        return kit.mesh.trim();
    }

    CarLook.Bars bars() {
        List<Double> riders = FlatKind.DROP_TOWER.seats().stream().map(seat -> -seat.aside()).toList();
        return new CarLook.Bars(CarMesh.shoulderBars(riders, CarKit.LIME), CarKit.place(0, BAR_UP, 0.25), false, 68);
    }
}
