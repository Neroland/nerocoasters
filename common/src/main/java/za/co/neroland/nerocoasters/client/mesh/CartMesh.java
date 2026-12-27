package za.co.neroland.nerocoasters.client.mesh;

import za.co.neroland.nerocoasters.track.Vec;

/**
 * What the Builder Cart looks like, in the same frame as {@link CarMesh}: a low works cart with a cab, a rack of rails
 * and a crane that swings the next piece of track out ahead. The crane and its load are apart, because they turn, and
 * so is the beacon, because it blinks.
 */
public final class CartMesh {

    /** Where the crane turns: this high, and this far forward. */
    public static final double CRANE_UP = 0.36;
    public static final double CRANE_AHEAD = 0.75;
    /** The end of the crane's arm, from where it turns. */
    static final double REACH = 1.75;
    static final double HOOK = 1.05;

    private static final int AMBER = 0xFFFFA62B;
    private static final int AMBER_OFF = 0xFF8A5A20;
    private static final int GLASS = 0xFF8FB4C4;
    private static final int WHITE = 0xFFFFFFFF;

    private CartMesh() {
    }

    /** Everything that stays still. */
    public static Mesh body() {
        CarMesh cart = new CarMesh();
        cart.box(-0.74, 0.74, 0.16, 0.3, -1.35, 1.3, Skin.PANEL, CarMesh.DARK);
        for (int side = -1; side <= 1; side += 2) {
            cart.box(Math.min(side * 0.74, side * 0.8), Math.max(side * 0.74, side * 0.8), 0.14, 0.34, -1.36, 1.31,
                    Skin.METAL, CarMesh.LIME);
        }
        cart.box(-0.8, 0.8, 0.12, 0.34, 1.3, 1.38, Skin.STRIPE, WHITE);
        cart.box(-0.8, 0.8, 0.12, 0.34, -1.44, -1.36, Skin.STRIPE, WHITE);
        // The cab, at the back on the left.
        cart.box(-0.7, 0.02, 0.3, 0.72, -1.25, -0.35, Skin.PANEL, CarMesh.LIME);
        cart.box(-0.66, -0.02, 0.72, 1.2, -1.21, -0.39, Skin.PANEL, GLASS);
        for (int x = -1; x <= 1; x += 2) {
            for (int z = -1; z <= 1; z += 2) {
                double px = -0.34 + x * 0.33;
                double pz = -0.8 + z * 0.42;
                cart.box(px - 0.035, px + 0.035, 0.72, 1.2, pz - 0.035, pz + 0.035, Skin.METAL, CarMesh.DARK);
            }
        }
        cart.box(-0.74, 0.06, 1.2, 1.28, -1.29, -0.31, Skin.PANEL, CarMesh.GRAPHITE);
        // Rails on a rack beside it.
        cart.box(0.12, 0.7, 0.3, 0.36, -1.2, -1.12, Skin.METAL, CarMesh.DARK);
        cart.box(0.12, 0.7, 0.3, 0.36, 0.02, 0.1, Skin.METAL, CarMesh.DARK);
        for (int i = 0; i < 7; i++) {
            double x = i < 4 ? 0.19 + i * 0.145 : 0.262 + (i - 4) * 0.145;
            double y = i < 4 ? 0.36 : 0.47;
            cart.box(x - 0.05, x + 0.05, y, y + 0.1, -1.28, 0.2, Skin.RAIL, CarMesh.STEEL);
        }
        // What the crane stands on.
        cart.box(-0.34, 0.34, 0.3, CRANE_UP, CRANE_AHEAD - 0.34, CRANE_AHEAD + 0.34, Skin.METAL, CarMesh.GRAPHITE);
        for (int end = -1; end <= 1; end += 2) {
            cart.wheels(-1, end * 0.85);
            cart.wheels(1, end * 0.85);
            cart.box(-0.62, 0.62, 0.06, 0.16, end * 0.85 - 0.07, end * 0.85 + 0.07, Skin.METAL, CarMesh.DARK);
        }
        return cart.mesh.trim();
    }

    /** The crane around the point it turns about, pointing forwards. */
    public static Mesh crane() {
        CarMesh cart = new CarMesh();
        cart.box(-0.24, 0.24, 0, 0.1, -0.24, 0.24, Skin.METAL, CarMesh.DARK);
        cart.box(-0.13, 0.13, 0.1, 0.75, -0.15, 0.11, Skin.PANEL, CarMesh.LIME);
        cart.box(-0.17, 0.17, 0.2, 0.5, -0.42, -0.15, Skin.PANEL, CarMesh.GRAPHITE);
        Vec shoulder = new Vec(0, 0.7, 0);
        Vec end = new Vec(0, 1.3, -REACH);
        cart.mesh.bar(shoulder, end, Vec.UP, 0.075, Skin.PANEL, CarMesh.LIME);
        cart.mesh.bar(new Vec(0, 0.35, -0.1), new Vec(0, 0.93, -0.75), Vec.UP, 0.045, Skin.METAL, CarMesh.STEEL);
        cart.box(-0.1, 0.1, 1.2, 1.4, REACH - 0.08, REACH + 0.08, Skin.METAL, CarMesh.DARK);
        cart.box(-0.018, 0.018, HOOK - 0.32, 1.2, REACH - 0.018, REACH + 0.018, Skin.METAL, CarMesh.DARK);
        return cart.mesh.trim();
    }

    /** A block of track hanging from the crane, around the same point. */
    public static Mesh load() {
        CarMesh cart = new CarMesh();
        double top = HOOK - 0.32;
        double from = REACH - 0.5;
        double to = REACH + 0.5;
        cart.box(-TrackMesh.GAUGE, TrackMesh.GAUGE, top - 0.05, top, REACH - 0.04, REACH + 0.04, Skin.METAL,
                CarMesh.LIME);
        for (int side = -1; side <= 1; side += 2) {
            double x = side * TrackMesh.GAUGE;
            cart.box(x - 0.06, x + 0.06, top - 0.17, top - 0.05, from, to, Skin.RAIL, CarMesh.STEEL);
            for (int tie = -1; tie <= 1; tie += 2) {
                Vec at = new Vec(0, 0, -(REACH + tie * 0.25));
                cart.mesh.bar(at.plus(new Vec(x, top - 0.13, 0)), at.plus(new Vec(side * 0.06, top - 0.46, 0)), Vec.UP,
                        0.04, Skin.METAL, CarMesh.GRAPHITE);
            }
        }
        cart.box(-0.11, 0.11, top - 0.58, top - 0.38, from, to, Skin.METAL, CarMesh.GRAPHITE);
        return cart.mesh.trim();
    }

    /** The beacon on the cab's roof. */
    public static Mesh beacon(boolean lit) {
        CarMesh cart = new CarMesh();
        cart.box(-0.43, -0.25, 1.28, 1.32, -0.89, -0.71, Skin.METAL, CarMesh.DARK);
        cart.box(-0.41, -0.27, 1.32, 1.47, -0.87, -0.73, Skin.PANEL, lit ? AMBER : AMBER_OFF);
        return cart.mesh.trim();
    }
}
