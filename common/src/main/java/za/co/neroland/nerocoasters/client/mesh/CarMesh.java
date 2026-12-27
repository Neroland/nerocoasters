package za.co.neroland.nerocoasters.client.mesh;

import java.util.List;

import za.co.neroland.nerocoasters.client.mesh.CarKit.End;
import za.co.neroland.nerocoasters.ride.Family;
import za.co.neroland.nerocoasters.ride.Family.Seat;
import za.co.neroland.nerocoasters.track.Vec;

/** Builds what the cars of each kind of coaster look like, around the seats {@link Family} gives them. */
final class CarMesh {

    static final Vec RIGHT = CarKit.RIGHT;
    private static final int RED = 0xFFB4343C;
    private static final int GOLD = 0xFFE3B341;
    private static final int LEATHER = 0xFF7C4529;
    private static final int WARM = 0xFFFFE9B8;
    private static final int WHITE = 0xFFF1F4F6;
    private static final int YELLOW = 0xFFF2C832;
    private static final int ORANGE = 0xFFF08A24;
    private static final int TEAL = 0xFF23B5A9;
    private static final int MINT = 0xFF8CFFEA;
    private static final int VISOR = 0xFF222831;
    private static final int COOL = 0xFFE9FAFF;
    /** Where the wheels are, from a car's middle. */
    private static final double AXLE = 0.85;
    /** The inside of a car's side, clear of its riders' knees, and the outside. */
    private static final double SIDE = 0.87;
    private static final double EDGE = 0.94;

    private final Family family;
    private final int body;
    private final CarKit kit = new CarKit();

    private CarMesh(Family family, int body) {
        this.family = family;
        this.body = body;
    }

    /** The colour of a car nobody painted. */
    static int own(Family family) {
        return switch (family) {
            case STEEL -> CarKit.GRAPHITE;
            case MINE_TRAIN -> 0xFFA9713F;
            case TIMBER -> 0xFF23744C;
            case SPINNER -> 0xFF35B8C2;
            case INVERTED -> YELLOW;
            case WING -> TEAL;
            case SINGLE_RAIL -> 0xFF474E5B;
            case MAG -> WHITE;
        };
    }

    /** What stays in line with the track; the first car has a nose. */
    static Mesh body(Family family, int colour, boolean first) {
        CarMesh car = new CarMesh(family, colour);
        switch (family) {
            case STEEL -> car.steel(first);
            case MINE_TRAIN -> car.mineTrain(first);
            case TIMBER -> car.timber(first);
            case SPINNER -> car.chassis(first);
            case INVERTED -> car.inverted(first);
            case WING -> car.wing(first);
            case SINGLE_RAIL -> car.singleRail(first);
            case MAG -> car.mag(first);
        }
        return car.kit.mesh.trim();
    }

    /** The part that turns freely, around the car's middle. */
    static Mesh tub(Family family, int colour) {
        CarMesh car = new CarMesh(family, colour);
        car.tub();
        return car.kit.mesh.trim();
    }

    /** A row's lap bar in its closed place, around the point it turns about. */
    static Mesh lapBar(double half, int grip) {
        CarKit kit = new CarKit();
        double back = -0.3;
        double top = 0.53;
        for (int side = -1; side <= 1; side += 2) {
            kit.mesh.bar(new Vec(side * half, 0, 0), new Vec(side * half, top, -back), CarKit.RIGHT, 0.025, Skin.METAL,
                    CarKit.STEEL);
        }
        kit.box(-half - 0.03, half + 0.03, top - 0.045, top + 0.045, back - 0.045, back + 0.045, Skin.RUBBER, CarKit.DARK);
        double hold = Math.min(0.2, half * 0.6);
        kit.box(-hold, hold, top - 0.055, top + 0.055, back - 0.055, back + 0.055, Skin.METAL, grip);
        return kit.mesh.trim();
    }

    /** The bars that come down over the shoulders of a row, around the point behind the heads they turn about. */
    static Mesh shoulderBars(List<Double> riders, int colour) {
        CarKit kit = new CarKit();
        for (double x : riders) {
            for (int side = -1; side <= 1; side += 2) {
                double at = x + side * 0.27;
                Vec[] way = {CarKit.place(at, 0, 0), CarKit.place(at, -0.02, 0.3), CarKit.place(at, -0.2, 0.44),
                    CarKit.place(at, -0.62, 0.42)};
                for (int i = 0; i + 1 < way.length; i++) {
                    kit.mesh.bar(way[i], way[i + 1], CarKit.RIGHT, 0.04, Skin.RUBBER, i == 1 ? colour : CarKit.DARK);
                }
            }
            kit.plates(x - 0.31, x + 0.31, -0.7, -0.6, 0.35, 0.49, 1, 1, Skin.PAD, CarKit.DARK);
            kit.plates(x - 0.23, x + 0.23, -0.52, -0.38, 0.38, 0.46, 1, 1, Skin.HULL, colour);
        }
        return kit.mesh.trim();
    }

    /** One block of coupler, forwards from where it starts. */
    static Mesh coupler() {
        CarKit kit = new CarKit();
        kit.box(-0.05, 0.05, -0.05, 0.05, 0, 1, Skin.METAL, CarKit.DARK);
        return kit.mesh.trim();
    }

    // --- Steel ---

    private void steel(boolean first) {
        rolling(AXLE, -AXLE);
        kit.box(-0.88, 0.88, 0.16, 0.24, -1.3, 1.2, Skin.PANEL, CarKit.DARK);
        kit.plateSides(SIDE, EDGE, 0.17, 0.6, -1.28, 1.15, 3, Skin.HULL, body);
        kit.sides(SIDE - 0.01, EDGE + 0.02, 0.6, 0.67, -1.28, 1.15, Skin.METAL, CarKit.LIME);
        end(-1.36, -1.28, 0.6, CarKit.LIME);
        seats(RED, CarKit.DARK);
        if (!first) {
            end(1.15, 1.23, 0.6, CarKit.LIME);
            return;
        }
        kit.plates(-EDGE, EDGE, 0.17, 0.82, 1.15, 1.25, 3, 1, Skin.HULL, body);
        kit.box(-EDGE - 0.02, EDGE + 0.02, 0.82, 0.87, 1.14, 1.26, Skin.METAL, CarKit.LIME);
        kit.taper(new End(EDGE - 0.02, 0.17, 0.8, 1.25), new End(0.58, 0.2, 0.48, 1.75), Skin.HULL, Skin.METAL, body,
                CarKit.LIME);
        // A lime stripe down the nose, just clear of it.
        kit.taper(new End(0.15, 0.7, 0.815, 1.24), new End(0.12, 0.4, 0.495, 1.76), Skin.METAL, Skin.METAL, CarKit.LIME,
                CarKit.LIME);
        lamps(0.4, 0.11, 0.24, 0.42, 1.72, 1.79, COOL);
    }

    /** Wheels on both rails at each of these places, with the axles between them. */
    private void rolling(double... places) {
        for (double at : places) {
            for (int side = -1; side <= 1; side += 2) {
                if (family == Family.MINE_TRAIN || family == Family.TIMBER) {
                    kit.strapWheels(side, at);
                } else {
                    kit.wheels(side, at, false);
                }
            }
            kit.box(-0.62, 0.62, 0.05, 0.155, at - 0.07, at + 0.07, Skin.METAL, CarKit.DARK);
        }
    }

    /** The plain front or back of a car, with its trim. */
    private void end(double back, double front, double top, int trim) {
        kit.plates(-EDGE, EDGE, 0.17, top, back, front, 2, 1, Skin.HULL, body);
        kit.box(-EDGE - 0.02, EDGE + 0.02, top, top + 0.07, back - 0.015, front + 0.015, Skin.METAL, trim);
    }

    private void lamps(double aside, double half, double low, double high, double back, double front, int colour) {
        kit.glow(aside - half, aside + half, low, high, back, front, Skin.LAMP, colour);
        kit.glow(-aside - half, half - aside, low, high, back, front, Skin.LAMP, colour);
    }

    /** All its seats: cushions on a shell, high enough for a head. */
    private void seats(int pad, int shell) {
        for (Seat seat : family.seats()) {
            seat(seat, 0.3, pad, shell);
        }
    }

    private void seat(Seat seat, double half, int pad, int shell) {
        boolean turned = seat.turn() != 0;
        // The kit turns places too, so a seat that looks back is given as if it looked ahead.
        double x = turned ? seat.aside() : -seat.aside();
        double z = turned ? -seat.ahead() : seat.ahead();
        double y = seat.up();
        kit.backwards(turned);
        kit.plates(x - half, x + half, y - 0.22, y - 0.06, z - 0.2, z + 0.32, 1, 1, Skin.PAD, pad);
        kit.plates(x - half, x + half, y - 0.06, y + 0.6, z - 0.28, z - 0.17, 1, 1, Skin.PAD, pad);
        kit.plates(x - 0.18, x + 0.18, y + 0.72, y + 1.02, z - 0.38, z - 0.28, 1, 1, Skin.PAD, pad);
        kit.plates(x - half - 0.02, x + half + 0.02, y - 0.3, y + 0.68, z - 0.35, z - 0.28, 1, 1, Skin.HULL, shell);
        kit.box(x - 0.2, x + 0.2, y + 0.68, y + 1.06, z - 0.43, z - 0.38, Skin.METAL, shell);
        kit.box(x - half - 0.02, x + half + 0.02, y - 0.3, y - 0.22, z - 0.28, z + 0.3, Skin.METAL, shell);
        kit.backwards(false);
    }

    // --- Mine Train ---

    private void mineTrain(boolean first) {
        seats(LEATHER, 0xFF5B3D27);
        if (first) {
            locomotive();
            return;
        }
        rolling(AXLE, -AXLE);
        kit.box(-0.86, 0.86, 0.15, 0.24, -1.34, 1.24, Skin.PLANK, CarKit.DARK);
        kit.sides(SIDE, EDGE, 0.2, 0.7, -1.3, 1.2, Skin.PLANK, body);
        for (int side = -1; side <= 1; side += 2) {
            double at = side < 0 ? -1.3 : 1.2;
            kit.box(-EDGE, EDGE, 0.2, 0.7, Math.min(at, at + side * 0.1), Math.max(at, at + side * 0.1), Skin.PLANK, body);
        }
        for (double at : new double[] {-1.3, -0.47, 0.37, 1.2}) {
            kit.plateSides(SIDE - 0.02, EDGE + 0.03, 0.16, 0.73, at - 0.05, at + 0.05, 1, Skin.BAND, CarKit.DARK);
        }
        for (int side = -1; side <= 1; side += 2) {
            kit.plates(side * 0.4 - 0.05, side * 0.4 + 0.05, 0.16, 0.73, 1.19, 1.33, 1, 1, Skin.BAND, CarKit.DARK);
            kit.plates(side * 0.4 - 0.05, side * 0.4 + 0.05, 0.16, 0.73, -1.43, -1.29, 1, 1, Skin.BAND, CarKit.DARK);
        }
    }

    private void locomotive() {
        rolling(1.2, -AXLE);
        kit.box(-0.86, 0.86, 0.15, 0.25, -1.34, 2.05, Skin.PANEL, CarKit.DARK);
        // The cab over the back row.
        int beam = SeatColour.blend(body, 0xFF000000, 0.35);
        kit.sides(0.95, 1.04, 0.15, 0.76, -1.36, -0.02, Skin.PLANK, body);
        kit.box(-0.95, 0.95, 0.25, 0.95, -1.36, -1.26, Skin.PLANK, body);
        for (double at : new double[] {-1.36, -0.12}) {
            kit.sides(0.95, 1.04, 0.76, 1.98, at, at + 0.1, Skin.PLANK, beam);
        }
        kit.sides(0.97, 1.02, 1.86, 1.98, -1.26, -0.12, Skin.PLANK, beam);
        kit.box(-0.95, 0.95, 1.7, 1.98, -1.35, -1.27, Skin.PLANK, beam);
        kit.glow(-0.95, 0.95, 0.95, 1.7, -1.34, -1.28, Skin.SHINE, WARM);
        kit.glowSides(0.97, 1.02, 0.76, 1.86, -1.26, -0.98, WARM);
        kit.plates(-1.18, 1.18, 1.98, 2.09, -1.52, 0.14, 2, 1, Skin.HULL, GOLD);
        kit.plates(-0.8, 0.8, 2.09, 2.17, -1.3, -0.08, 1, 1, Skin.HULL, GOLD);
        // The front row sits in the open body, behind the boiler.
        kit.sides(SIDE, EDGE, 0.2, 0.7, -0.02, 1.3, Skin.PLANK, body);
        kit.sides(SIDE - 0.01, EDGE + 0.02, 0.7, 0.75, 0, 1.3, Skin.METAL, GOLD);
        kit.box(-0.88, 0.88, 0.2, 1.02, 1.3, 2, Skin.PLANK, body);
        for (double at : new double[] {1.34, 1.9}) {
            kit.plateSides(0.87, 0.91, 0.2, 1.05, at - 0.05, at + 0.05, 1, Skin.BAND, CarKit.DARK);
            kit.box(-0.87, 0.87, 1.01, 1.05, at - 0.05, at + 0.05, Skin.METAL, CarKit.DARK);
        }
        kit.plates(-0.15, 0.15, 1.02, 1.17, 1.44, 1.7, 1, 1, Skin.HULL, GOLD);
        // The chimney, the lamp and the cowcatcher.
        kit.box(-0.13, 0.13, 1.02, 1.5, 1.72, 1.98, Skin.METAL, CarKit.DARK);
        kit.plates(-0.21, 0.21, 1.5, 1.61, 1.64, 2.06, 1, 1, Skin.HULL, GOLD);
        kit.box(-0.3, 0.3, 0.41, 0.97, 2, 2.04, Skin.METAL, GOLD);
        kit.glow(-0.24, 0.24, 0.45, 0.93, 2.02, 2.08, Skin.LAMP, WARM);
        kit.box(-0.88, 0.88, 0.2, 0.32, 2, 2.1, Skin.METAL, GOLD);
        for (int i = -2; i <= 2; i++) {
            double x = i * 0.37;
            Vec foot = CarKit.place(x * 0.75, -0.02, 2.42 - Math.abs(i) * 0.1);
            kit.mesh.bar(CarKit.place(x, 0.26, 2.06), foot, CarKit.RIGHT, 0.06, Skin.METAL, GOLD);
        }
        kit.box(-0.52, 0.52, -0.04, 0.03, 2.16, 2.24, Skin.METAL, GOLD);
    }

    // --- Timber ---

    private void timber(boolean first) {
        rolling(AXLE, -AXLE);
        kit.box(-0.88, 0.88, 0.15, 0.24, -1.3, 1.2, Skin.PLANK, CarKit.DARK);
        kit.plateSides(SIDE, EDGE, 0.17, 0.62, -1.28, 1.15, 3, Skin.HULL, body);
        kit.sides(SIDE - 0.02, EDGE + 0.03, 0.62, 0.68, -1.28, 1.15, Skin.METAL, GOLD);
        kit.sides(EDGE, EDGE + 0.015, 0.25, 0.28, -1.28, 1.15, Skin.METAL, GOLD);
        kit.plates(-EDGE, EDGE, 0.17, 0.86, -1.37, -1.28, 2, 1, Skin.HULL, body);
        kit.box(-EDGE - 0.03, EDGE + 0.03, 0.86, 0.92, -1.385, -1.265, Skin.METAL, GOLD);
        seats(0xFF6B2F2A, CarKit.DARK);
        if (!first) {
            end(1.15, 1.23, 0.62, GOLD);
            return;
        }
        // A tall bowed front with a great lamp.
        kit.plates(-EDGE, EDGE, 0.17, 0.94, 1.15, 1.25, 2, 1, Skin.HULL, body);
        kit.taper(new End(EDGE, 0.17, 0.94, 1.25), new End(0.7, 0.2, 0.88, 1.5), Skin.HULL, Skin.HULL, body, body);
        kit.box(-EDGE - 0.03, EDGE + 0.03, 0.94, 1, 1.14, 1.27, Skin.METAL, GOLD);
        for (int side = -1; side <= 1; side += 2) {
            kit.box(side * 0.67 - 0.04, side * 0.67 + 0.04, 0.18, 0.9, 1.46, 1.53, Skin.METAL, GOLD);
        }
        kit.box(-0.63, 0.63, 0.82, 0.9, 1.46, 1.53, Skin.METAL, GOLD);
        kit.box(-0.63, 0.63, 0.18, 0.26, 1.46, 1.53, Skin.METAL, GOLD);
        kit.box(-0.3, 0.3, 0.34, 0.76, 1.5, 1.55, Skin.METAL, GOLD);
        kit.glow(-0.24, 0.24, 0.38, 0.72, 1.53, 1.59, Skin.LAMP, WARM);
    }

    // --- Spinner ---

    private void chassis(boolean first) {
        rolling(AXLE, -AXLE);
        kit.sides(0.5, 0.7, 0.15, 0.25, -1.15, 1.15, Skin.METAL, CarKit.DARK);
        for (double at : new double[] {-1.05, 0, 1.05}) {
            kit.box(-0.5, 0.5, 0.15, 0.25, at - 0.12, at + 0.12, Skin.METAL, CarKit.DARK);
        }
        kit.disc(0.55, 0.23, 0.34, Skin.METAL, CarKit.STEEL);
        for (int end = first ? -1 : 0; end <= 0; end++) {
            double at = end < 0 ? 1.15 : -1.27;
            kit.box(-0.72, 0.72, 0.08, 0.27, at, at + 0.12, Skin.STRIPE, WHITE);
        }
        if (first) {
            lamps(0.45, 0.09, 0.1, 0.25, 1.25, 1.31, COOL);
        }
    }

    private void tub() {
        kit.disc(1.53, 0.34, 0.41, Skin.METAL, CarKit.DARK);
        for (int i = 0; i < 8; i++) {
            kit.wall(i, 1.53, 1.6, 0.35, 0.88, Skin.HULL, i % 2 == 0 ? body : YELLOW);
            kit.wall(i, 1.51, 1.62, 0.88, 0.94, Skin.METAL, CarKit.DARK);
        }
        seats(0xFF565D69, CarKit.DARK);
        // The post between the backs.
        kit.box(-0.1, 0.1, 0.41, 1.5, -0.1, 0.1, Skin.METAL, CarKit.STEEL);
        kit.plates(-0.17, 0.17, 1.5, 1.62, -0.17, 0.17, 1, 1, Skin.HULL, YELLOW);
    }

    // --- Inverted ---

    private void inverted(boolean first) {
        for (int end = -1; end <= 1; end += 2) {
            kit.wheels(-1, end * AXLE, true);
            kit.wheels(1, end * AXLE, true);
            kit.box(-0.66, 0.66, -0.28, -0.155, end * AXLE - 0.12, end * AXLE + 0.12, Skin.METAL, CarKit.DARK);
        }
        kit.box(-0.2, 0.2, -0.41, -0.2, -1.25, 1.25, Skin.METAL, CarKit.DARK);
        for (Seat seat : family.seats()) {
            hanging(seat);
        }
        for (int row = 0; row < family.seats().size(); row += 2) {
            double z = family.seats().get(row).ahead();
            kit.box(-0.16, 0.16, -0.47, -0.4, z - 0.24, z + 0.12, Skin.METAL, CarKit.STEEL);
            kit.plates(-1.02, 1.02, -0.56, -0.47, z - 0.44, z + 0.4, 4, 1, Skin.HULL, body);
        }
        if (first) {
            kit.taper(new End(0.34, -0.58, -0.22, 1.25), new End(0.26, -0.52, -0.28, 1.6), Skin.HULL, Skin.HULL, body, body);
            kit.box(-0.34, 0.34, -0.58, -0.22, 1.17, 1.25, Skin.METAL, CarKit.DARK);
            lamps(0.13, 0.08, -0.47, -0.33, 1.58, 1.63, COOL);
        }
    }

    /** A seat under the canopy: a tall shell and a cushion, nothing under the feet. */
    private void hanging(Seat seat) {
        double x = -seat.aside();
        double z = seat.ahead();
        double y = seat.up();
        double top = -0.56;
        kit.plates(x - 0.32, x + 0.32, y - 0.24, top, z - 0.4, z - 0.32, 1, 1, Skin.HULL, body);
        kit.plates(x - 0.29, x + 0.29, y - 0.05, y + 0.62, z - 0.32, z - 0.17, 1, 1, Skin.PAD, CarKit.DARK);
        kit.plates(x - 0.19, x + 0.19, y + 0.74, y + 1.04, z - 0.32, z - 0.27, 1, 1, Skin.PAD, CarKit.DARK);
        kit.plates(x - 0.29, x + 0.29, y - 0.18, y - 0.05, z - 0.32, z + 0.3, 1, 1, Skin.PAD, CarKit.DARK);
        kit.plates(x - 0.32, x + 0.32, y - 0.24, y - 0.18, z - 0.32, z + 0.33, 1, 1, Skin.HULL, body);
    }

    // --- Wing ---

    private void wing(boolean first) {
        rolling(AXLE, -AXLE);
        kit.box(-0.36, 0.36, 0.15, 0.22, -1.2, 1.2, Skin.METAL, CarKit.DARK);
        kit.plates(-0.4, 0.4, 0.22, 0.56, -1.2, 1.15, 1, 2, Skin.HULL, WHITE);
        kit.plates(-0.34, 0.34, 0.56, 0.66, -1.12, 1.05, 1, 2, Skin.HULL, body);
        double back = -0.36;
        for (int side = -1; side <= 1; side += 2) {
            // Broad at the body, then narrow behind the riders.
            kit.slab(CarKit.place(side * 0.4, 0.3, 0.6), CarKit.place(side * 0.86, 0.3, back + 0.05),
                    CarKit.place(side * 0.86, 0.3, back - 0.26), CarKit.place(side * 0.4, 0.3, -1.05), 0.1, Skin.HULL, body);
            kit.slab(CarKit.place(side * 0.86, 0.3, back), CarKit.place(side * 2.3, 0.3, back),
                    CarKit.place(side * 2.3, 0.3, back - 0.22), CarKit.place(side * 0.86, 0.3, back - 0.26), 0.1, Skin.HULL,
                    WHITE);
            double tip = side * 2.35;
            kit.slab(CarKit.place(tip - 0.05, 0.24, back + 0.3), CarKit.place(tip + 0.05, 0.24, back + 0.3),
                    CarKit.place(tip + 0.05, 0.24, back - 0.4), CarKit.place(tip - 0.05, 0.24, back - 0.4), 0.22, Skin.HULL,
                    body);
        }
        seats(0xFF4A515D, WHITE);
        if (first) {
            kit.taper(new End(0.4, 0.2, 0.62, 1.15), new End(0.3, 0.22, 0.5, 1.75), Skin.HULL, Skin.HULL, WHITE, WHITE);
            kit.taper(new End(0.3, 0.2, 0.54, 1.75), new End(0.16, 0.24, 0.4, 2.1), Skin.HULL, Skin.METAL, body, body);
            for (int side = -1; side <= 1; side += 2) {
                kit.slab(CarKit.place(side * 0.3, 0.32, 1.72), CarKit.place(side * 0.36, 0.32, 1.35),
                        CarKit.place(side * 2.1, 0.32, 1.12), CarKit.place(side * 2.1, 0.32, 1.27), 0.07, Skin.HULL, WHITE);
                double tip = side * 2.12;
                kit.box(tip - 0.05, tip + 0.05, 0.26, 0.52, 1.02, 1.3, Skin.METAL, body);
            }
            lamps(0.08, 0.06, 0.27, 0.37, 2.08, 2.13, COOL);
        } else {
            kit.taper(new End(0.4, 0.22, 0.56, 1.15), new End(0.3, 0.24, 0.46, 1.3), Skin.HULL, Skin.HULL, WHITE, WHITE);
        }
    }

    // --- Single Rail ---

    private void singleRail(boolean first) {
        for (double at : new double[] {0.8, -0.8}) {
            straddle(at);
        }
        kit.box(-0.24, 0.24, 0.12, 0.22, -1.25, 1.25, Skin.METAL, CarKit.DARK);
        kit.plates(-0.34, 0.34, 0.2, 0.3, -1.25, 1.25, 1, 3, Skin.HULL, body);
        for (Seat seat : family.seats()) {
            double z = seat.ahead();
            kit.plateSides(0.34, 0.42, 0.2, 0.48, z - 0.42, z + 0.6, 1, Skin.HULL, body);
            kit.sides(0.33, 0.43, 0.48, 0.52, z - 0.42, z + 0.6, Skin.METAL, ORANGE);
        }
        seats(0xFF4A515D, CarKit.DARK);
        if (first) {
            kit.taper(new End(0.42, 0.2, 0.52, 1.25), new End(0.26, 0.2, 0.44, 1.75), Skin.HULL, Skin.HULL, body, body);
            kit.taper(new End(0.24, 0.2, 0.42, 1.75), new End(0.13, 0.24, 0.36, 2), Skin.HULL, Skin.HULL, ORANGE, ORANGE);
            kit.box(-0.42, 0.42, 0.2, 0.52, 1.19, 1.25, Skin.METAL, CarKit.DARK);
            lamps(0.19, 0.05, 0.25, 0.35, 1.73, 1.79, COOL);
        }
    }

    /** A wheel on top of a single box rail and one on each side of it, clear of what holds it below. */
    private void straddle(double at) {
        kit.wheel(0, 0.09, at, 0.1, 0.16);
        kit.sides(0.31, 0.37, -0.34, 0.2, at - 0.16, at + 0.16, Skin.METAL, CarKit.DARK);
        kit.sides(0.19, 0.31, -0.28, -0.16, at - 0.1, at + 0.1, Skin.RUBBER, CarKit.GRAPHITE);
        kit.box(-0.31, 0.31, 0.11, 0.17, at - 0.07, at + 0.07, Skin.METAL, CarKit.DARK);
    }

    // --- Mag ---

    private void mag(boolean first) {
        // It floats: magnets instead of wheels.
        for (double at : new double[] {-AXLE, AXLE}) {
            kit.sides(0.5, 0.74, 0.08, 0.2, at - 0.3, at + 0.3, Skin.METAL, CarKit.DARK);
            kit.glowSides(0.52, 0.72, 0.05, 0.08, at - 0.28, at + 0.28, MINT);
        }
        kit.box(-0.88, 0.88, 0.19, 0.27, -1.36, 1.26, Skin.METAL, CarKit.DARK);
        kit.plateSides(SIDE, 0.95, 0.27, 0.66, -1.32, 1.18, 2, Skin.SLEEK, body);
        kit.glowSides(SIDE - 0.01, 0.97, 0.66, 0.7, -1.4, 1.18, MINT);
        kit.glowSides(0.95, 0.965, 0.29, 0.32, -1.32, 1.18, MINT);
        kit.plates(-0.95, 0.95, 0.27, 0.86, -1.42, -1.32, 1, 1, Skin.SLEEK, body);
        kit.glow(-0.95, 0.95, 0.86, 0.9, -1.42, -1.32, Skin.SHINE, MINT);
        seats(0xFF4A515D, body);
        if (!first) {
            kit.plates(-0.95, 0.95, 0.27, 0.66, 1.18, 1.28, 1, 1, Skin.SLEEK, body);
            kit.glow(-0.97, 0.97, 0.66, 0.7, 1.18, 1.3, Skin.SHINE, MINT);
            return;
        }
        // A long low nose in two steps with a line of light around it.
        kit.plates(-0.95, 0.95, 0.27, 0.9, 1.18, 1.28, 1, 1, Skin.SLEEK, body);
        kit.taper(new End(0.95, 0.5, 0.9, 1.28), new End(0.66, 0.42, 0.56, 2), Skin.SLEEK, Skin.SLEEK, body, body);
        kit.taper(new End(0.95, 0.27, 0.46, 1.28), new End(0.74, 0.27, 0.38, 2.12), Skin.SLEEK, Skin.SLEEK, body, body);
        // A dark visor, just clear of the shell.
        kit.taper(new End(0.6, 0.6, 0.875, 1.36), new End(0.46, 0.5, 0.71, 1.7), Skin.SLEEK, Skin.SLEEK, VISOR,
                VISOR);
        noseLine();
        lamps(0.42, 0.13, 0.45, 0.53, 1.97, 2.03, COOL);
    }

    private void noseLine() {
        // Between the two steps, a little wider than both.
        kit.mesh.slot(1);
        kit.taper(new End(0.97, 0.44, 0.52, 1.27), new End(0.76, 0.37, 0.43, 2.14), Skin.SHINE, Skin.SHINE, MINT, MINT);
        kit.mesh.slot(0);
    }
}
