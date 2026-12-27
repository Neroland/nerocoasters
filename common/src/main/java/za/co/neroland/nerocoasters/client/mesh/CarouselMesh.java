package za.co.neroland.nerocoasters.client.mesh;

import za.co.neroland.nerocoasters.flat.FlatKind;
import za.co.neroland.nerocoasters.track.Vec;

/** The Carousel without its mounts: floor, canopy and mirrors, which all turn, and the step it stands on. */
final class CarouselMesh {

    /** The mounts of a pair are this far from each other. */
    private static final double PAIR = 1.3;
    /** Poles go through the mounts this far in front of who sits on them. */
    private static final double POLE = 0.62;
    private static final double FLOOR = 0.35;
    private static final double DRUM = 1.5;
    private static final double CEILING = 3.55;
    private static final double EAVES = 3.95;
    private static final double TOP = 5.2;
    private static final int CREAM = 0xFFFFF1D2;

    private final double reach;
    private final double height;
    private final int cabins;
    private final int parts;
    private final FlatPaint paint;

    CarouselMesh(int size, FlatPaint paint) {
        reach = FlatKind.CAROUSEL.reach(size);
        height = FlatKind.CAROUSEL.height(size);
        cabins = FlatKind.CAROUSEL.cabins(size);
        parts = cabins * 2;
        this.paint = paint;
    }

    private int main() {
        return paint.main(0xFFD9365E);
    }

    private double rim() {
        return reach + 0.95;
    }

    /** The ring the floor runs on. */
    Mesh fixed() {
        FlatKit flat = new FlatKit(false);
        double r = reach + 0.62;
        flat.band(r, 0, r, 0.2, 1, 24, Skin.METAL, CarKit.DARK);
        return flat.done();
    }

    /** Everything that turns, measured from the middle on the ground. */
    Mesh turning(boolean fine) {
        FlatKit flat = new FlatKit(false);
        double edge = reach + 0.72;
        flat.band(edge, 0.12, edge, FLOOR, 1, parts, Skin.TRIM, main(), Paint.shade(main(), 1.25));
        flat.band(edge, FLOOR, reach - 0.65, FLOOR, 1, parts, Skin.PLANK, 0xFFD9A066, 0xFFC98F55);
        flat.band(reach - 0.65, FLOOR, DRUM, FLOOR, 1, parts, Skin.PLANK, 0xFFC98F55, 0xFFD9A066);
        flat.band(edge, FLOOR, edge - 0.09, FLOOR + 0.01, 1, parts, Skin.METAL, CarKit.LIME);
        drum(flat, fine);
        canopy(flat, fine);
        for (int i = 0; i < cabins; i++) {
            double a = 360.0 * i / cabins;
            for (double r = reach; r > reach - PAIR - 0.1; r -= PAIR) {
                Vec foot = flat.at(a, r, FLOOR).plus(flat.out(a + 90).times(POLE));
                Vec head = foot.plus(Vec.UP.times(CEILING - FLOOR));
                flat.rod(foot, head, fine ? 0.045 : 0.055, fine ? 6 : 4, Skin.ROPE, FlatPaint.BRASS);
                if (fine) {
                    flat.rod(foot, foot.plus(Vec.UP.times(0.07)), 0.12, 6, Skin.METAL, FlatPaint.BRASS);
                    flat.rod(head.minus(Vec.UP.times(0.09)), head, 0.13, 6, Skin.METAL, FlatPaint.BRASS);
                }
            }
        }
        return flat.done();
    }

    /** The middle: mirrors in gold frames between painted boards. */
    private void drum(FlatKit flat, boolean fine) {
        flat.band(DRUM + 0.12, FLOOR, DRUM + 0.12, 0.95, 1, 12, Skin.TRIM, main(), CREAM);
        flat.band(DRUM + 0.12, 0.95, DRUM, 0.95, 1, 12, Skin.METAL, FlatPaint.BRASS);
        flat.band(DRUM, 0.95, DRUM, 2.75, 1, 12, Skin.MIRROR, 0xFFFFFFFF);
        flat.band(DRUM, 2.75, DRUM + 0.4, CEILING, 1, 12, Skin.TRIM, CREAM, main());
        if (fine) {
            double corner = DRUM + 0.01;
            for (int i = 0; i < 12; i++) {
                flat.rod(flat.at(i * 30, corner, 0.95), flat.at(i * 30, corner, 2.75), 0.055, 5, Skin.METAL, FlatPaint.BRASS);
            }
        }
    }

    private void canopy(FlatKit flat, boolean fine) {
        double rim = rim();
        int main = main();
        flat.band(DRUM + 0.4, CEILING, rim, CEILING, 1, parts, Skin.CLOTH, CREAM, Paint.shade(main, 1.3));
        for (int i = 0; i < parts; i++) {
            // The fascia dips between its boards like a curtain.
            double from = 360.0 * i / parts;
            double to = 360.0 * (i + 1) / parts;
            int colour = i % 2 == 0 ? main : CREAM;
            flat.piece(from, to, rim, CEILING - 0.02, rim, EAVES, 1, Skin.TRIM, colour);
            flat.piece(from, to, rim - 0.03, CEILING - 0.02, rim - 0.03, EAVES, -1, Skin.TRIM, Paint.shade(colour, 0.8));
            drop(flat, (from + to) / 2, (to - from) / 2, colour);
        }
        flat.band(rim, EAVES, rim + 0.1, EAVES + 0.03, 1, parts, Skin.METAL, FlatPaint.BRASS);
        flat.band(rim + 0.1, EAVES + 0.03, rim + 0.1, EAVES + 0.12, 1, parts, Skin.METAL, FlatPaint.BRASS);
        double half = (rim + 0.35) / 2;
        flat.band(rim + 0.1, EAVES + 0.12, half, EAVES + 0.68, 1, parts, Skin.CLOTH, main, FlatPaint.WHITE);
        flat.band(half, EAVES + 0.68, 0.35, TOP + 0.1, 1, parts, Skin.CLOTH, main, FlatPaint.WHITE);
        // A small crown with a planet and its ring on it.
        flat.band(0.42, TOP, 0.42, TOP + 0.3, 1, 8, Skin.METAL, FlatPaint.BRASS);
        flat.band(0.42, TOP + 0.3, 0.1, TOP + 0.45, 1, 8, Skin.METAL, main);
        planet(flat, height + 1.02);
        for (int i = 0; fine && i < parts; i++) {
            Vec at = flat.at(360.0 * i / parts, rim + 0.08, EAVES + 0.1);
            flat.rod(at, at.plus(Vec.UP.times(0.35)), 0.03, 4, Skin.METAL, FlatPaint.BRASS);
            flat.mesh.box(at.plus(Vec.UP.times(0.4)), CarKit.RIGHT, Vec.UP, new Vec(0, 0, -1), new Vec(-0.07, -0.07, -0.07),
                    new Vec(0.07, 0.07, 0.07), Skin.METAL, CarKit.LIME);
        }
    }

    private static void planet(FlatKit flat, double up) {
        double[][] line = {{0.02, -0.3}, {0.2, -0.22}, {0.3, 0}, {0.2, 0.22}, {0.02, 0.3}};
        for (int i = 0; i + 1 < line.length; i++) {
            flat.band(line[i][0], up + line[i][1], line[i + 1][0], up + line[i + 1][1], 1, 8, Skin.METAL, CarKit.LIME);
        }
        flat.band(0.36, up - 0.02, 0.58, up - 0.02, 1, 10, Skin.METAL, FlatPaint.BRASS);
        flat.band(0.36, up + 0.02, 0.58, up + 0.02, -1, 10, Skin.METAL, FlatPaint.BRASS);
        flat.band(0.58, up - 0.02, 0.58, up + 0.02, 1, 10, Skin.METAL, FlatPaint.BRASS);
    }

    /** A pointed piece of canvas under one board of the fascia, seen from both sides. */
    private void drop(FlatKit flat, double middle, double half, int colour) {
        double y = CEILING - 0.02;
        for (int side = -1; side <= 1; side += 2) {
            double r = rim() - (side < 0 ? 0.03 : 0);
            Vec left = flat.at(middle - half, r, y);
            Vec right = flat.at(middle + half, r, y);
            Vec low = left.plus(right).times(0.5).minus(Vec.UP.times(0.3));
            flat.mesh.quad(left, right, low, low, flat.out(middle).times(side), Skin.TRIM.u(0), Skin.TRIM.v(0), Skin.TRIM.u(64),
                    Skin.TRIM.v(16), Paint.shade(colour, side < 0 ? 0.8 : 1));
        }
    }

    /** Lights along the canopy, under it and over the mirrors. */
    Mesh bulbs(int group, boolean fine, boolean halo) {
        FlatKit flat = new FlatKit(false);
        if (halo) {
            flat.mesh.fading();
        }
        flat.shines(!halo);
        int each = fine ? 4 : 2;
        int all = parts * each;
        double half = fine ? 0.065 : 0.1;
        for (int i = group; i < all; i += 4) {
            double a = 360.0 * (i + 0.5) / all;
            // The boards are flat, so what is fixed on them is nearer to the middle than their corners.
            double off = Math.toRadians(Math.IEEEremainder(a - 180.0 / parts, 360.0 / parts));
            double flatAt = Math.cos(Math.PI / parts) / Math.cos(off);
            light(flat, flat.at(a, rim() * flatAt, EAVES - 0.08), flat.out(a), half, FlatPaint.WARM, halo);
        }
        Vec down = Vec.UP.times(-1);
        for (int i = 0; i < parts; i++) {
            int k = 0;
            for (double r = DRUM + 0.9; r < rim() - 0.2; r += 0.75, k++) {
                if (k % 4 == group) {
                    light(flat, flat.at(360.0 * i / parts, r, CEILING - 0.005), down, half, FlatPaint.WARM, halo);
                }
            }
        }
        for (int i = group; i < 12; i += 4) {
            light(flat, flat.at(i * 30 + 15, DRUM * 0.966 + 0.13, 2.95), flat.out(i * 30 + 15), half, CarKit.LIME, halo);
        }
        return flat.done();
    }

    private static void light(FlatKit flat, Vec at, Vec way, double half, int colour, boolean halo) {
        if (halo) {
            flat.halo(at.plus(way.times(0.12)), way, 0.3, colour, 120);
        } else {
            flat.bulb(at, way, half, colour);
        }
    }
}
