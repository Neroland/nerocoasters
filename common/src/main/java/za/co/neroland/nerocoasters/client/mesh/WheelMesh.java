package za.co.neroland.nerocoasters.client.mesh;

import za.co.neroland.nerocoasters.flat.FlatKind;
import za.co.neroland.nerocoasters.track.Vec;

/** The Sky Wheel: two rims on spokes between its four legs, and gondolas that hang from bars between the rims. */
final class WheelMesh {

    /** How far ahead of the middle the rims, the flanges of the hub and the legs are. */
    private static final double RIM = 1.25;
    private static final double FLANGE = 1.5;
    private static final double LEG = 2;
    private static final double INNER = 0.95;
    private static final double AXLE = 0.34;
    /** The legs end this far over the hub. */
    private static final double OVER = 2.5;
    /** Half as wide as a gondola, and half as deep. */
    private static final double WIDE = 0.92;
    private static final double DEEP = 1.06;
    private static final double FLOOR = -2.1;
    private static final double RAIL = -1.32;
    private static final double ROOF = -0.24;
    static final double DOOR = 0.36;

    private final double reach;
    private final double hub;
    private final int cabins;
    private final FlatPaint paint;
    private final int steel;

    WheelMesh(int size, FlatPaint paint) {
        reach = FlatKind.SKY_WHEEL.reach(size);
        hub = FlatKind.SKY_WHEEL.height(size);
        cabins = FlatKind.SKY_WHEEL.cabins(size);
        this.paint = paint;
        steel = paint.steel(FlatPaint.WHITE);
    }

    /** How many pieces a rim has: every other joint carries a bulb. */
    private int parts() {
        return cabins * 4;
    }

    Mesh turning(boolean fine) {
        FlatKit flat = new FlatKit(true);
        int parts = fine ? parts() : cabins * 2;
        int dark = Paint.shade(steel, 0.78);
        for (int side = -1; side <= 1; side += 2) {
            double h = side * RIM;
            flat.hoop(reach - 0.11, reach + 0.11, h - 0.07, h + 0.07, parts, Skin.METAL, steel);
            flat.hoop(reach - INNER - 0.06, reach - INNER + 0.06, h - 0.05, h + 0.05, cabins * 2, Skin.METAL, steel);
            for (int i = 0; i < cabins * 2; i++) {
                double a = 180.0 * i / cabins;
                double next = 180.0 * (i + 1) / cabins;
                boolean cabin = i % 2 == 0;
                if (fine) {
                    Vec from = flat.at(cabin ? a : next, reach - 0.08, h);
                    flat.beam(from, flat.at(cabin ? next : a, reach - INNER, h), 0.035, 0.035, Skin.METAL, dark);
                }
                if (!cabin) {
                    flat.rod(flat.at(a, 0.6, side * FLANGE), flat.at(a, reach - INNER, h), fine ? 0.075 : 0.09, fine ? 6 : 3,
                            Skin.METAL, steel);
                } else if (fine) {
                    // Pairs of rods that cross on the way out, as on a bicycle.
                    for (int way = -1; way <= 1; way += 2) {
                        flat.rod(flat.at(a + way * 50, 0.72, side * FLANGE), flat.at(a, reach - 0.1, h), 0.025, 3,
                                Skin.METAL, FlatPaint.WHITE);
                    }
                }
            }
            flat.band(0.62, side * (FLANGE - 0.06), 0.95, side * (FLANGE - 0.06), side, 16, Skin.METAL, dark);
            flat.band(0.62, side * (FLANGE + 0.02), 0.95, side * (FLANGE + 0.02), -side, 16, Skin.METAL, dark);
            flat.band(0.95, side * FLANGE - 0.06, 0.95, side * FLANGE + 0.06, 1, 16, Skin.METAL, CarKit.LIME);
            face(flat, side);
        }
        flat.band(0.62, -FLANGE, 0.62, FLANGE, 1, 12, Skin.HULL, paint.main(0xFF2C3340));
        flat.band(AXLE, -LEG - 0.4, AXLE, LEG + 0.4, 1, 10, Skin.METAL, CarKit.GRAPHITE);
        for (int i = 0; i < cabins; i++) {
            double a = 360.0 * i / cabins;
            flat.rod(flat.at(a, reach, -RIM), flat.at(a, reach, RIM), 0.06, fine ? 6 : 3, Skin.METAL, CarKit.GRAPHITE);
            flat.rod(flat.at(a + 180.0 / cabins, reach, -RIM), flat.at(a + 180.0 / cabins, reach, RIM), 0.05, 3, Skin.METAL, dark);
        }
        return flat.done();
    }

    /** The shield on the end of the axle: a star in a ring. */
    private void face(FlatKit flat, int side) {
        double h = side * (LEG + 0.4);
        double back = side * (LEG + 0.28);
        flat.band(0, h, 1.2, h, side > 0 ? -1 : 1, 20, Skin.METAL, 0xFF232830);
        flat.band(0, back, 1.2, back, side > 0 ? 1 : -1, 20, Skin.METAL, CarKit.DARK);
        flat.band(1.2, Math.min(h, back), 1.2, Math.max(h, back), 1, 20, Skin.METAL, CarKit.LIME);
        Vec way = flat.axis().times(side);
        flat.shines(true);
        flat.band(1.02, h + side * 0.02, 1.13, h + side * 0.02, side > 0 ? -1 : 1, 20, Skin.SHINE, CarKit.LIME);
        flat.star(flat.at(0, 0, h + side * 0.02), way, Vec.UP, 0.9, 0.14, Skin.SHINE, paint.main(CarKit.LIME));
        flat.shines(false);
    }

    /** The bulbs that are lit together in step {@code group} of four. */
    Mesh bulbs(int group, boolean fine) {
        FlatKit flat = new FlatKit(true);
        flat.shines(true);
        each(flat, group, fine, false);
        return flat.done();
    }

    Mesh halos(int group) {
        FlatKit flat = new FlatKit(true);
        flat.mesh.fading();
        each(flat, group, true, true);
        return flat.done();
    }

    private void each(FlatKit flat, int group, boolean fine, boolean halo) {
        int parts = parts();
        for (int side = -1; side <= 1; side += 2) {
            Vec way = flat.axis().times(side);
            for (int i = group; i < parts; i += 4) {
                bulb(flat, flat.at(360.0 * i / parts, reach, side * (RIM + 0.07)), way, fine ? 0.085 : 0.12, FlatPaint.WARM, halo);
            }
            // Along the spokes, so that the light runs outwards.
            for (int spoke = 0; spoke < cabins; spoke++) {
                int k = 0;
                for (double r = 1.5; r < reach - INNER - 0.3; r += 0.9, k++) {
                    if (Math.floorMod(k, 4) == group && (fine || k % 2 == 0)) {
                        double share = (r - 0.6) / (reach - INNER - 0.6);
                        double h = side * (FLANGE + (RIM - FLANGE) * share + 0.08);
                        bulb(flat, flat.at((spoke + 0.5) * 360 / cabins, r, h), way, fine ? 0.065 : 0.1,
                                paint.cars() == 0 ? CarKit.LIME : Paint.shade(paint.main(0), 1.3), halo);
                    }
                }
            }
        }
    }

    private static void bulb(FlatKit flat, Vec at, Vec way, double half, int colour, boolean halo) {
        if (halo) {
            flat.halo(at.plus(way.times(0.14)), way, half * 4.2, colour, 120);
        } else {
            flat.bulb(at, way, half, colour);
        }
    }

    /** What holds the axle: a beam between both legs on each side, ties up to their heads, and braces further down. */
    Mesh fixed(boolean fine) {
        FlatKit flat = new FlatKit(false);
        int post = paint.steel(0xFF6A7280);
        int dark = Paint.shade(post, 0.7);
        for (int side = -1; side <= 1; side += 2) {
            double z = -side * LEG;
            flat.beam(new Vec(-LEG, hub, z), new Vec(LEG, hub, z), 0.12, 0.2, Skin.METAL, post);
            flat.beam(new Vec(-LEG, hub + OVER - 0.1, z), new Vec(LEG, hub + OVER - 0.1, z), 0.09, 0.09, Skin.METAL, post);
            flat.mesh.box(new Vec(0, hub, z), CarKit.RIGHT, Vec.UP, new Vec(0, 0, -side), new Vec(-0.5, -0.5, -0.2),
                    new Vec(0.5, 0.5, 0.2), Skin.HULL, CarKit.GRAPHITE);
            for (int row = -1; row <= 1; row += 2) {
                double x = row * LEG;
                flat.rod(new Vec(x, hub + OVER - 0.2, z), new Vec(row * 0.45, hub + 0.3, z), 0.045, fine ? 5 : 3, Skin.METAL,
                        CarKit.STEEL);
                flat.beam(new Vec(x, hub - 2.4, z), new Vec(row * 0.4, hub - 0.35, z), 0.09, 0.09, Skin.METAL, post);
                flat.mesh.box(new Vec(x, hub + OVER, z), CarKit.RIGHT, Vec.UP, new Vec(0, 0, -1), new Vec(-0.24, -0.02, -0.24),
                        new Vec(0.24, 0.12, 0.24), Skin.METAL, dark);
                flat.shines(true);
                flat.mesh.box(new Vec(x, hub + OVER, z), CarKit.RIGHT, Vec.UP, new Vec(0, 0, -1), new Vec(-0.13, 0.12, -0.13),
                        new Vec(0.13, 0.42, 0.13), Skin.LAMP, CarKit.LIME);
                flat.shines(false);
            }
            // Crosses below, clear of the heads of the guests.
            double low = 3.2;
            int fields = Math.max(1, (int) Math.round((hub - 2.6 - low) / 3.2));
            double each = (hub - 2.6 - low) / fields;
            for (int i = 0; i < fields; i++) {
                double y = low + each * i;
                flat.beam(new Vec(-LEG, y, z), new Vec(LEG, y, z), 0.07, 0.07, Skin.METAL, post);
                flat.beam(new Vec(-LEG, y, z - 0.05), new Vec(LEG, y + each, z - 0.05), 0.045, 0.045, Skin.METAL, dark);
                flat.beam(new Vec(LEG, y, z + 0.05), new Vec(-LEG, y + each, z + 0.05), 0.045, 0.045, Skin.METAL, dark);
            }
            flat.beam(new Vec(-LEG, hub - 2.6, z), new Vec(LEG, hub - 2.6, z), 0.07, 0.07, Skin.METAL, post);
        }
        return flat.done();
    }

    /** One gondola, measured from the bar it hangs from. */
    Mesh gondola(int number, boolean fine) {
        CarKit kit = new CarKit();
        int body = paint.cabin(number);
        int dark = Paint.shade(body, 0.72);
        kit.box(-0.16, 0.16, -0.14, 0.13, -0.2, 0.2, Skin.METAL, CarKit.GRAPHITE);
        // The roof: two steps up to the bar, with a pale edge.
        kit.plates(-WIDE - 0.1, WIDE + 0.1, ROOF, ROOF + 0.09, -DEEP - 0.1, DEEP + 0.1, 1, 1, Skin.METAL, FlatPaint.WHITE);
        roof(kit, body);
        // The tub.
        kit.box(-WIDE, WIDE, FLOOR, FLOOR + 0.09, -DEEP, DEEP, Skin.PANEL, CarKit.DARK);
        for (int end = -1; end <= 1; end += 2) {
            double a = end * DEEP;
            double b = end * (DEEP - 0.07);
            kit.plates(-WIDE, WIDE, FLOOR + 0.02, RAIL, Math.min(a, b), Math.max(a, b), 1, 1, Skin.HULL, body);
            kit.box(-WIDE - 0.03, WIDE + 0.03, RAIL, RAIL + 0.06, Math.min(a, b) - 0.02, Math.max(a, b) + 0.02, Skin.METAL, CarKit.LIME);
            double from = end * DOOR;
            kit.plateSides(WIDE - 0.07, WIDE, FLOOR + 0.02, RAIL, Math.min(from, a), Math.max(from, a), 1, Skin.HULL, body);
            kit.sides(WIDE - 0.08, WIDE + 0.03, RAIL, RAIL + 0.06, Math.min(from, a), Math.max(from, a), Skin.METAL, CarKit.LIME);
            kit.sides(WIDE - 0.07, WIDE - 0.01, RAIL + 0.06, ROOF, Math.min(a, b), Math.max(a, b), Skin.METAL, FlatPaint.WHITE);
            if (!fine) {
                continue;
            }
            kit.sides(WIDE - 0.06, WIDE - 0.02, RAIL + 0.06, ROOF, Math.min(from, from + end * 0.05),
                    Math.max(from, from + end * 0.05), Skin.METAL, FlatPaint.WHITE);
            // The bench along this end, and its back.
            double seat = end * 0.36;
            kit.plates(-0.82, 0.82, -1.66, -1.53, Math.min(seat, b), Math.max(seat, b), 2, 1, Skin.SEAT, 0xFF4A505C);
            kit.box(-0.8, 0.8, FLOOR + 0.09, -1.66, Math.min(end * 0.5, b), Math.max(end * 0.5, b), Skin.METAL, CarKit.GRAPHITE);
            double back = end * (DEEP - 0.16);
            kit.plates(-0.82, 0.82, -1.53, -0.92, Math.min(back, b), Math.max(back, b), 2, 1, Skin.PAD, 0xFF4A505C);
            kit.glow(-0.5, 0.5, ROOF - 0.04, ROOF, Math.min(end * 0.3, end * 0.42), Math.max(end * 0.3, end * 0.42), Skin.SHINE,
                    FlatPaint.WARM);
        }
        if (fine) {
            // A star on both ends, and a lit line under the floor.
            FlatKit art = new FlatKit(false);
            for (int end = -1; end <= 1; end += 2) {
                art.star(new Vec(0, (FLOOR + RAIL) / 2 + 0.02, end * (DEEP + 0.005)), new Vec(0, 0, end), Vec.UP, 0.27, 0.05,
                        Skin.METAL, FlatPaint.WHITE);
            }
            kit.mesh.add(art.mesh);
        } else {
            kit.plates(-WIDE + 0.08, WIDE - 0.08, FLOOR + 0.09, RAIL - 0.1, -DEEP + 0.08, DEEP - 0.08, 1, 1, Skin.SEAT, dark);
        }
        return kit.mesh.trim();
    }

    private static void roof(CarKit kit, int body) {
        double low = ROOF + 0.09;
        double top = ROOF + 0.3;
        Vec[] a = {CarKit.place(-WIDE, low, -DEEP), CarKit.place(WIDE, low, -DEEP), CarKit.place(WIDE, low, DEEP),
            CarKit.place(-WIDE, low, DEEP)};
        Vec[] b = {CarKit.place(-0.45, top, -0.55), CarKit.place(0.45, top, -0.55), CarKit.place(0.45, top, 0.55),
            CarKit.place(-0.45, top, 0.55)};
        Vec inside = new Vec(0, low, 0);
        for (int i = 0; i < 4; i++) {
            int j = (i + 1) % 4;
            Vec normal = b[j].minus(a[i]).cross(b[i].minus(a[j])).unit();
            normal = normal.dot(a[i].plus(a[j]).times(0.5).minus(inside)) < 0 ? normal.times(-1) : normal;
            kit.mesh.face(a[i], a[j], b[j], b[i], normal, Skin.HULL, 64, 32, body);
        }
        kit.mesh.face(b[0], b[1], b[2], b[3], Vec.UP, Skin.HULL, 64, 32, body);
    }

    /** The door on the right; the one on the left is the same, turned round. It turns about its hinge. */
    Mesh door(int number) {
        CarKit kit = new CarKit();
        int body = paint.cabin(number);
        kit.plates(-0.06, 0, FLOOR + 0.02, RAIL, 0, 2 * DOOR, 1, 1, Skin.HULL, Paint.shade(body, 1.12));
        kit.box(-0.07, 0.03, RAIL, RAIL + 0.06, 0, 2 * DOOR, Skin.METAL, CarKit.LIME);
        kit.box(0, 0.04, RAIL - 0.2, RAIL - 0.15, 2 * DOOR - 0.2, 2 * DOOR - 0.06, Skin.METAL, CarKit.STEEL);
        return kit.mesh.trim();
    }

    /** What a door turns about: the edge further back, of the one on the right. */
    static Vec hinge() {
        return CarKit.place(WIDE, 0, -DOOR);
    }
}
