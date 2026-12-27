package za.co.neroland.nerocoasters.client.mesh;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

import za.co.neroland.nerocoasters.track.Vec;

/** What the show effects are drawn with: beams of light, the flash of a camera and paper flakes. */
public final class ShowMesh {

    /** The furthest a beam is seen, in blocks. */
    public static final int REACH = 20;
    /** The colours of paper flakes. */
    private static final int[] PAPER = {0xFFC8F02E, 0xFFFFFFFF, 0xFFFF4D6D, 0xFF35C8F5, 0xFFFFD23F, 0xFFB56CFF, 0xFFFF8A2A,
            0xFF3BE08A};
    private static final int SIDES = 10;
    private static final double START = 0.16;
    private static final double WIDENS = 0.11;
    private static final double FLAKE = 0.055;

    private static final Map<Integer, Mesh> BEAMS = new ConcurrentHashMap<>();
    private static final Mesh[] FLAKES = new Mesh[PAPER.length];
    private static final Mesh FLASH = star();

    static {
        for (int i = 0; i < PAPER.length; i++) {
            FLAKES[i] = paper(PAPER[i]);
        }
    }

    private ShowMesh() {
    }

    /**
     * Light that shines ahead, minus z, from a lamp at its place, paler the further it goes.
     *
     * @param paint  the number of a paint, 1 to 16
     * @param length blocks to what it shines on
     */
    public static Mesh beam(int paint, int length) {
        int blocks = Math.max(1, Math.min(REACH, length));
        return BEAMS.computeIfAbsent(paint * 100 + blocks, key -> build(Paint.of(paint, 0xFFFFFFFF), blocks));
    }

    /** A star of light in front of a lens. */
    public static Mesh flash() {
        return FLASH;
    }

    public static Mesh flake(int colour) {
        return FLAKES[Math.floorMod(colour, FLAKES.length)];
    }

    private static Mesh build(int colour, int length) {
        Mesh mesh = new Mesh().fading();
        disc(mesh, -0.02, START, Paint.shade(colour, 1.4), 255, 200);
        for (int layer = 0; layer < 2; layer++) {
            double share = layer == 0 ? 1 : 0.45;
            for (int i = 0; i < length; i++) {
                for (int side = 0; side < SIDES; side++) {
                    Vec a = around(side, share * wide(i), i);
                    Vec b = around(side + 1, share * wide(i), i);
                    Vec c = around(side + 1, share * wide(i + 1), i + 1);
                    Vec d = around(side, share * wide(i + 1), i + 1);
                    corners(mesh, a, b, c, d, colour, clear(i), clear(i + 1));
                }
            }
        }
        if (length < REACH) {
            // The spot on what it shines on.
            disc(mesh, -length + 0.03, wide(length), colour, clear(length) + 60, clear(length) / 2);
        }
        return mesh.trim();
    }

    private static double wide(double z) {
        return START + WIDENS * z;
    }

    private static int clear(double z) {
        double share = 1 - z / REACH;
        return (int) Math.round(58 * share * share + 2 * share);
    }

    private static Vec around(int side, double radius, double z) {
        double angle = 2 * Math.PI * side / SIDES;
        return new Vec(radius * Math.cos(angle), radius * Math.sin(angle), -z);
    }

    private static void disc(Mesh mesh, double z, double radius, int colour, int middle, int edge) {
        Vec centre = new Vec(0, 0, z);
        for (int side = 0; side < SIDES; side += 2) {
            Vec a = around(side, radius, -z);
            Vec b = around(side + 1, radius, -z);
            Vec c = around(side + 2, radius, -z);
            vertex(mesh, centre, colour, middle);
            vertex(mesh, a, colour, edge);
            vertex(mesh, b, colour, edge);
            vertex(mesh, c, colour, edge);
        }
    }

    private static void corners(Mesh mesh, Vec a, Vec b, Vec c, Vec d, int colour, int near, int far) {
        vertex(mesh, a, colour, near);
        vertex(mesh, b, colour, near);
        vertex(mesh, c, colour, far);
        vertex(mesh, d, colour, far);
    }

    private static void vertex(Mesh mesh, Vec at, int colour, int clear) {
        mesh.vertex(at, Skin.SHINE.u(16), Skin.SHINE.v(16), Vec.UP, colour & 0xFFFFFF | Math.min(255, clear) << 24);
    }

    private static Mesh star() {
        Mesh mesh = new Mesh().fading();
        disc(mesh, -0.03, 0.22, 0xFFFFFFFF, 255, 230);
        disc(mesh, -0.04, 0.9, 0xFFFFFFFF, 190, 0);
        for (int ray = 0; ray < 4; ray++) {
            double angle = Math.PI * ray / 4;
            double length = ray % 2 == 0 ? 1.5 : 0.9;
            Vec along = new Vec(Math.cos(angle), Math.sin(angle), 0);
            Vec aside = new Vec(-Math.sin(angle), Math.cos(angle), 0).times(0.05);
            Vec middle = new Vec(0, 0, -0.05);
            corners(mesh, middle.plus(aside), middle.minus(aside), middle.plus(along.times(length)), middle.plus(along.times(length)),
                    0xFFFFFFFF, 210, 0);
            corners(mesh, middle.plus(aside), middle.minus(aside), middle.minus(along.times(length)),
                    middle.minus(along.times(length)), 0xFFFFFFFF, 210, 0);
        }
        return mesh.trim();
    }

    private static Mesh paper(int colour) {
        Mesh mesh = new Mesh();
        Vec a = new Vec(-FLAKE, 0, -FLAKE * 1.4);
        Vec b = new Vec(FLAKE, 0, -FLAKE * 1.4);
        Vec c = new Vec(FLAKE, 0, FLAKE * 1.4);
        Vec d = new Vec(-FLAKE, 0, FLAKE * 1.4);
        mesh.face(a, b, c, d, Vec.UP, Skin.SHINE, 4, 4, colour);
        mesh.face(a, b, c, d, Vec.UP.times(-1), Skin.SHINE, 4, 4, Paint.shade(colour, 0.8));
        return mesh.trim();
    }
}
