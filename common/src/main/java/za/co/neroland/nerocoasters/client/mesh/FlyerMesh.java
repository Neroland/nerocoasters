package za.co.neroland.nerocoasters.client.mesh;

import za.co.neroland.nerocoasters.flat.FlatKind;
import za.co.neroland.nerocoasters.flat.FlatPlaces;
import za.co.neroland.nerocoasters.track.Vec;

/** The Star Flyer: a turning head that climbs its mast, double chairs on chains under it, and a star on top. */
final class FlyerMesh {

    /** The head is clear of the mast inside this. */
    private static final double INSIDE = 1.68;
    private static final double OVER = 0.5;
    private static final double SIDE = 0.86;
    private static final double BAR_UP = 0.2;

    private final double reach;
    private final double height;
    private final int cabins;
    private final double chain;
    private final FlatPaint paint;

    FlyerMesh(int size, FlatPaint paint) {
        reach = FlatKind.STAR_FLYER.reach(size);
        height = FlatKind.STAR_FLYER.height(size);
        cabins = FlatKind.STAR_FLYER.cabins(size);
        chain = FlatPlaces.chain(size);
        this.paint = paint;
    }

    private int main() {
        return paint.main(0xFF7A4FE0);
    }

    Mesh fixed(boolean fine) {
        FlatKit flat = new FlatKit(false);
        TowerMesh.mast(flat, height, paint, fine);
        for (int side = 0; fine && side < 4; side++) {
            flat.block(side * 90, 0, 0, new Vec(-0.05, 0.1, 0.72), new Vec(0.05, height, 0.84), Skin.CHAIN, CarKit.STEEL);
        }
        // The crown: a neck that stays inside the head at its highest, a ring of points, and a star.
        flat.band(0.9, height, 0.9, height + 1, 1, 12, Skin.HULL, CarKit.GRAPHITE);
        flat.band(0.9, height + 0.95, 1.75, height + 1.25, 1, 16, Skin.METAL, FlatPaint.WHITE);
        flat.band(1.75, height + 1.25, 1.95, height + 1.75, 1, 16, Skin.TRIM, main(), Paint.shade(main(), 1.25));
        flat.band(1.95, height + 1.75, 0.3, height + 2.35, 1, 16, Skin.CLOTH, main(), FlatPaint.WHITE);
        for (int i = 0; i < 8; i++) {
            Vec low = flat.at(i * 45, 1.93, height + 1.72);
            flat.mesh.bar(low, flat.at(i * 45, 2.2, height + 2.35), Vec.UP.cross(flat.out(i * 45)), 0.05, Skin.METAL, FlatPaint.BRASS);
        }
        flat.rod(new Vec(0, height + 2.2, 0), new Vec(0, height + 3, 0), 0.07, 6, Skin.METAL, FlatPaint.BRASS);
        flat.shines(true);
        for (int i = 0; i < 8; i++) {
            flat.bulb(flat.at(i * 45, 2.2, height + 2.35), Vec.UP, 0.09, FlatPaint.WARM);
        }
        for (int side = 0; side < 4; side++) {
            flat.star(new Vec(0, height + 3.75, 0), flat.out(side * 90), Vec.UP, 0.95, 0.16, Skin.SHINE, CarKit.LIME);
        }
        flat.shines(false);
        return flat.done();
    }

    Mesh crownHalo() {
        FlatKit flat = new FlatKit(false);
        flat.mesh.fading();
        for (int side = 0; side < 4; side++) {
            flat.glow(new Vec(0, height + 3.7, 0).plus(flat.out(side * 90).times(0.25)), flat.out(side * 90), 2.1, CarKit.LIME, 80);
        }
        return flat.done();
    }

    /** What turns, measured from the height the chains hang at. */
    Mesh head(boolean fine) {
        FlatKit flat = new FlatKit(false);
        double rim = reach + OVER;
        int parts = cabins * 2;
        int light = FlatPaint.WHITE;
        flat.band(INSIDE, -0.9, INSIDE, 1.25, -1, 16, Skin.METAL, CarKit.DARK);
        flat.band(INSIDE + 0.12, -0.9, INSIDE + 0.12, 0.12, 1, 16, Skin.HULL, CarKit.GRAPHITE);
        flat.band(INSIDE, -0.9, INSIDE + 0.12, -0.9, 1, 16, Skin.METAL, CarKit.LIME);
        flat.band(INSIDE + 0.1, 0.12, rim, 0.12, 1, parts, Skin.PANEL, 0xFF2C3340, 0xFF353D4C);
        flat.band(rim, 0.05, rim, 0.75, 1, parts, Skin.TRIM, main(), Paint.shade(main(), 1.25));
        flat.band(rim, 0.05, rim + 0.07, 0.05, 1, parts, Skin.METAL, FlatPaint.BRASS);
        flat.band(rim + 0.07, 0.05, rim + 0.07, 0.14, 1, parts, Skin.METAL, FlatPaint.BRASS);
        flat.band(rim + 0.07, 0.14, rim, 0.14, 1, parts, Skin.METAL, FlatPaint.BRASS);
        flat.band(rim + 0.1, 0.74, INSIDE, 1.28, 1, parts, Skin.CLOTH, main(), light);
        flat.band(rim, 0.74, rim + 0.1, 0.74, 1, parts, Skin.METAL, light);
        flat.band(INSIDE + 0.06, 1.24, INSIDE, 1.36, 1, 16, Skin.METAL, CarKit.LIME);
        for (int i = 0; i < cabins; i++) {
            double a = 360.0 * i / cabins;
            // An arm to every pair of chains, braced to the drum.
            flat.block(a, 0, 0, new Vec(-0.09, -0.1, INSIDE), new Vec(0.09, 0.13, reach + 0.3), Skin.METAL, light);
            if (fine) {
                flat.beam(flat.at(a, INSIDE + 0.1, -0.7), flat.at(a, reach - 0.1, -0.08), 0.05, 0.05, Skin.METAL, light);
                flat.block(a, reach, -0.1, new Vec(-0.3, -0.05, -0.06), new Vec(0.3, 0.02, 0.06), Skin.METAL, CarKit.GRAPHITE);
                flat.shines(true);
                flat.block(a + 180.0 / cabins, rim, 0.4, new Vec(-0.24, -0.24, 0.01), new Vec(0.24, 0.24, 0.05), Skin.STAR, CarKit.LIME);
                flat.shines(false);
            }
        }
        return flat.done();
    }

    /** Lights round the rim of the head and on its arms. */
    Mesh bulbs(int group, boolean fine, boolean halo) {
        FlatKit flat = new FlatKit(false);
        if (halo) {
            flat.mesh.fading();
        }
        flat.shines(!halo);
        int all = cabins * 4;
        double rim = reach + OVER;
        for (int i = group; i < all; i += 4) {
            double a = 360.0 * (i + 0.5) / all;
            Vec out = flat.out(a);
            if (halo) {
                flat.halo(flat.at(a, rim + 0.2, 0.09), out, 0.34, FlatPaint.WARM, 120);
                flat.halo(flat.at(a, rim + 0.25, 0.72), out, 0.34, CarKit.LIME, 110);
            } else {
                flat.bulb(flat.at(a, rim + 0.07, 0.09), out, fine ? 0.07 : 0.11, FlatPaint.WARM);
                flat.bulb(flat.at(a, rim + 0.09, 0.72), out, fine ? 0.07 : 0.11, CarKit.LIME);
            }
        }
        for (int i = 0; i < cabins; i++) {
            // Under the arms, seen from the chairs and from the ground.
            double r = INSIDE + 0.35 + 0.3 * group;
            if (r < reach + 0.25) {
                Vec at = flat.at(360.0 * i / cabins, r, -0.1);
                if (halo) {
                    flat.halo(at.minus(Vec.UP.times(0.1)), Vec.UP.times(-1), 0.3, FlatPaint.WARM, 110);
                } else {
                    flat.bulb(at, Vec.UP.times(-1), 0.06, FlatPaint.WARM);
                }
            }
        }
        return flat.done();
    }

    /** A chair for two with the chains it hangs on, up to where they are fixed. */
    Mesh chair(int number, boolean fine) {
        CarKit kit = new CarKit();
        int body = paint.cabin(number);
        kit.plates(-SIDE, SIDE, -0.22, -0.12, -0.3, 0.32, 2, 1, Skin.SEAT, 0xFF3A404C);
        kit.plates(-SIDE, SIDE, -0.22, 0.5, -0.38, -0.29, 2, 1, Skin.HULL, body);
        kit.box(-SIDE - 0.02, SIDE + 0.02, 0.5, 0.56, -0.4, -0.27, Skin.METAL, CarKit.LIME);
        kit.sides(SIDE - 0.04, SIDE + 0.03, -0.26, 0.14, -0.36, 0.3, Skin.HULL, body);
        FlatKit flat = new FlatKit(false);
        for (int side = -1; side <= 1; side += 2) {
            for (int end = -1; end <= 1; end += 2) {
                Vec low = CarKit.place(side * SIDE, end < 0 ? 0.5 : 0.12, end < 0 ? -0.34 : 0.26);
                Vec high = CarKit.place(side * 0.27, chain - 0.12, 0);
                links(flat.mesh, low, high, fine);
            }
        }
        if (fine) {
            kit.plates(-0.03, 0.03, -0.12, 0.1, -0.29, 0.2, 1, 1, Skin.PAD, CarKit.DARK);
            for (int side = -1; side <= 1; side += 2) {
                flat.star(new Vec(side * 0.42, 0.16, 0.385), new Vec(0, 0, 1), Vec.UP, 0.2, 0.04, Skin.METAL, FlatPaint.WHITE);
            }
            kit.glow(-SIDE + 0.1, SIDE - 0.1, -0.27, -0.22, -0.2, 0.2, Skin.SHINE, CarKit.LIME);
        }
        kit.mesh.add(flat.mesh);
        return kit.mesh.trim();
    }

    /** A chain: two crossed strips of links. */
    private static void links(Mesh mesh, Vec from, Vec to, boolean fine) {
        if (!fine) {
            mesh.bar(from, to, CarKit.RIGHT, 0.025, Skin.METAL, CarKit.STEEL);
            return;
        }
        double length = to.minus(from).length();
        int pieces = (int) Math.ceil(length / 1.9);
        for (int i = 0; i < pieces; i++) {
            mesh.bar(from.plus(to.minus(from).times((double) i / pieces)), from.plus(to.minus(from).times((i + 1.0) / pieces)),
                    CarKit.RIGHT, 0.032, Skin.CHAIN, CarKit.STEEL);
        }
    }

    CarLook.Bars bar() {
        CarKit kit = new CarKit();
        for (int side = -1; side <= 1; side += 2) {
            kit.mesh.bar(CarKit.place(side * 0.78, 0, 0), CarKit.place(side * 0.78, 0.02, 0.5), CarKit.RIGHT, 0.03, Skin.METAL, CarKit.STEEL);
        }
        kit.mesh.bar(CarKit.place(-0.81, 0.02, 0.5), CarKit.place(0.81, 0.02, 0.5), Vec.UP, 0.045, Skin.RUBBER, CarKit.LIME);
        return new CarLook.Bars(kit.mesh.trim(), CarKit.place(0, BAR_UP, -0.28), false, 80);
    }
}
