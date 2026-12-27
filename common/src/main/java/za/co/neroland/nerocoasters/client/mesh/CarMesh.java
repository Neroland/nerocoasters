package za.co.neroland.nerocoasters.client.mesh;

import za.co.neroland.nerocoasters.track.Vec;

/**
 * What one coaster car looks like, around the point of the track it stands on: x to the right, y up, and forwards along
 * minus z. Two rows of two seats; the lap bars and the coupler are apart, because they move.
 */
public final class CarMesh {

    /** Where a lap bar turns: this high, and this far forward of its row's hips. */
    public static final double PIVOT_UP = 0.35;
    public static final double PIVOT_AHEAD = 0.55;
    /** How far a raised lap bar is turned forward, in degrees. */
    public static final double BAR_OPEN = 45;
    /** Both ends of a coupler: its height, and how far from a car's middle it starts. */
    public static final double COUPLER_UP = 0.1;
    public static final double COUPLER_END = 1.2;

    private static final int GRAPHITE = 0xFF545B67;
    private static final int DARK = 0xFF3A3F48;
    private static final int LIME = 0xFFC8F02E;
    private static final int SEAT = 0xFFB4343C;
    private static final int STEEL = 0xFFC3CAD2;

    private static final Vec RIGHT = new Vec(1, 0, 0);
    private static final Vec AHEAD = new Vec(0, 0, -1);

    private final Mesh mesh = new Mesh();

    private CarMesh() {
    }

    /** The first car has a nose and a dash, the others a plain front. */
    public static Mesh body(boolean first) {
        CarMesh car = new CarMesh();
        car.shell();
        car.seats(0.24);
        car.seats(-0.96);
        if (first) {
            car.nose();
        } else {
            car.box(-0.82, 0.82, 0.16, 0.62, 1.15, 1.25, Skin.PANEL, GRAPHITE);
            car.box(-0.83, 0.83, 0.62, 0.68, 1.13, 1.27, Skin.METAL, LIME);
        }
        for (int end = -1; end <= 1; end += 2) {
            car.wheels(-1, end * 0.85);
            car.wheels(1, end * 0.85);
            car.box(-0.62, 0.62, 0.06, 0.16, end * 0.85 - 0.07, end * 0.85 + 0.07, Skin.METAL, DARK);
        }
        return car.mesh.trim();
    }

    /** One row's lap bar in its closed place, around the point it turns about. */
    public static Mesh bar() {
        CarMesh car = new CarMesh();
        double back = -0.3;
        double top = 0.53;
        for (int side = -1; side <= 1; side += 2) {
            car.mesh.bar(new Vec(side * 0.7, 0, 0), new Vec(side * 0.7, top, -back), RIGHT, 0.025, Skin.METAL, STEEL);
        }
        car.box(-0.73, 0.73, top - 0.045, top + 0.045, back - 0.045, back + 0.045, Skin.RUBBER, DARK);
        car.box(-0.2, 0.2, top - 0.055, top + 0.055, back - 0.055, back + 0.055, Skin.METAL, LIME);
        return car.mesh.trim();
    }

    /** One block of coupler, forwards from where it starts. */
    public static Mesh coupler() {
        CarMesh car = new CarMesh();
        car.box(-0.05, 0.05, -0.05, 0.05, 0, 1, Skin.METAL, DARK);
        return car.mesh.trim();
    }

    private void shell() {
        box(-0.78, 0.78, 0.16, 0.24, -1.3, 1.25, Skin.PANEL, DARK);
        for (int side = -1; side <= 1; side += 2) {
            double in = side * 0.74;
            double out = side * 0.82;
            box(Math.min(in, out), Math.max(in, out), 0.16, 0.6, -1.3, 1.15, Skin.PANEL, GRAPHITE);
            box(Math.min(in, side * 0.835), Math.max(in, side * 0.835), 0.6, 0.67, -1.31, 1.15, Skin.METAL, LIME);
        }
        box(-0.82, 0.82, 0.16, 0.6, -1.36, -1.28, Skin.PANEL, GRAPHITE);
        box(-0.83, 0.83, 0.6, 0.67, -1.375, -1.27, Skin.METAL, LIME);
    }

    /** A row of two seats whose backs start at {@code back}. */
    private void seats(double back) {
        for (int side = -1; side <= 1; side += 2) {
            double left = side * 0.42 - 0.3;
            double right = side * 0.42 + 0.3;
            box(left, right, 0.24, 0.54, back, back + 0.52, Skin.SEAT, SEAT);
            box(left, right, 0.24, 1.22, back - 0.12, back, Skin.SEAT, SEAT);
            box(left + 0.12, right - 0.12, 1.24, 1.5, back - 0.12, back - 0.02, Skin.SEAT, SEAT);
            box(left - 0.02, right + 0.02, 0.24, 1.24, back - 0.17, back - 0.12, Skin.PANEL, DARK);
        }
    }

    private void nose() {
        box(-0.82, 0.82, 0.16, 0.82, 1.15, 1.25, Skin.PANEL, GRAPHITE);
        box(-0.5, 0.5, 0.82, 0.86, 1.13, 1.24, Skin.METAL, LIME);
        Vec middle = place(0, 0.45, 1.4);
        Vec[] back = {place(-0.82, 0.16, 1.25), place(0.82, 0.16, 1.25), place(0.82, 0.82, 1.25), place(-0.82, 0.82, 1.25)};
        Vec[] front = {place(-0.5, 0.2, 1.78), place(0.5, 0.2, 1.78), place(0.46, 0.44, 1.78), place(-0.46, 0.44, 1.78)};
        for (int i = 0; i < 4; i++) {
            int j = (i + 1) % 4;
            flat(back[i], back[j], front[j], front[i], middle, i == 2 ? Skin.PANEL : Skin.METAL, GRAPHITE);
        }
        flat(front[0], front[1], front[2], front[3], middle, Skin.METAL, LIME);
        // A lime stripe over the nose, just clear of it.
        Vec lift = new Vec(0, 0.012, -0.006);
        flat(place(-0.14, 0.82, 1.25).plus(lift), place(0.14, 0.82, 1.25).plus(lift),
                place(0.1, 0.44, 1.78).plus(lift), place(-0.1, 0.44, 1.78).plus(lift), middle, Skin.METAL, LIME);
    }

    /** Three wheels around the rail on one side, on their carrier. */
    private void wheels(int side, double ahead) {
        double out = side * 0.62;
        double edge = side * 0.67;
        box(Math.min(out, edge), Math.max(out, edge), -0.32, 0.17, ahead - 0.24, ahead + 0.24, Skin.METAL, GRAPHITE);
        for (int end = -1; end <= 1; end += 2) {
            wheel(side * TrackMesh.GAUGE, 0.09, ahead + end * 0.13, 0.1, 0.05);
            box(Math.min(side * 0.525, out), Math.max(side * 0.525, out), -0.13, -0.03, ahead + end * 0.13 - 0.08,
                    ahead + end * 0.13 + 0.08, Skin.RUBBER, DARK);
        }
        wheel(side * TrackMesh.GAUGE, -0.24, ahead, 0.085, 0.05);
        box(Math.min(side * 0.45, out), Math.max(side * 0.45, out), -0.26, -0.22, ahead - 0.03, ahead + 0.03, Skin.METAL,
                STEEL);
    }

    private void wheel(double x, double y, double ahead, double radius, double half) {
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

    private static Vec place(double x, double y, double ahead) {
        return new Vec(x, y, -ahead);
    }

    private void box(double x0, double x1, double y0, double y1, double back, double front, Skin skin, int colour) {
        mesh.box(Vec.ZERO, RIGHT, Vec.UP, AHEAD, new Vec(x0, y0, back), new Vec(x1, y1, front), skin, colour);
    }

    /** A flat quad seen from the side away from {@code inside}. */
    private void flat(Vec a, Vec b, Vec c, Vec d, Vec inside, Skin skin, int colour) {
        Vec normal = c.minus(a).cross(d.minus(b)).unit();
        if (normal.dot(a.plus(c).times(0.5).minus(inside)) < 0) {
            normal = normal.times(-1);
        }
        mesh.face(a, b, c, d, normal, skin, b.minus(a).length() * Skin.SCALE, d.minus(a).length() * Skin.SCALE, colour);
    }
}
