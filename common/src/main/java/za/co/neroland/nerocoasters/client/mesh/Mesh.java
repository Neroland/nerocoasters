package za.co.neroland.nerocoasters.client.mesh;

import java.util.Arrays;

import za.co.neroland.nerocoasters.track.Vec;

/**
 * Quads in plain arrays, four vertices each. A vertex has a place, a texture coordinate, a normal, a colour and the
 * number of the light sample it takes. Plain Java, so a mesh can be built on any thread and tested without a game.
 */
public final class Mesh {

    /** Place, texture coordinate, normal. */
    public static final int FLOATS = 8;
    /** Colour, light sample. */
    public static final int INTS = 2;
    /** How far, in blocks, the view may sway from where the camera is said to be. */
    private static final float SWAY = 0.25F;

    private float[] floats = new float[4 * FLOATS * 64];
    private int[] ints = new int[4 * INTS * 64];
    private int count;
    private int slot;
    private boolean fades;

    /** From here on the colours say how clear each vertex is; otherwise a mesh is as clear as it is drawn. */
    Mesh fading() {
        fades = true;
        return this;
    }

    public boolean fades() {
        return fades;
    }

    public float[] floats() {
        return floats;
    }

    public int[] ints() {
        return ints;
    }

    /** How many vertices there are. */
    public int count() {
        return count;
    }

    /** The light sample every following vertex takes. */
    public void slot(int number) {
        slot = number;
    }

    /** Drops the spare room, once nothing more is added. */
    public Mesh trim() {
        floats = Arrays.copyOf(floats, count * FLOATS);
        ints = Arrays.copyOf(ints, count * INTS);
        return this;
    }

    /** Everything in {@code other} as well, in its own light samples. */
    void add(Mesh other) {
        while ((count + other.count) * FLOATS > floats.length) {
            floats = Arrays.copyOf(floats, floats.length * 2);
            ints = Arrays.copyOf(ints, ints.length * 2);
        }
        System.arraycopy(other.floats, 0, floats, count * FLOATS, other.count * FLOATS);
        System.arraycopy(other.ints, 0, ints, count * INTS, other.count * INTS);
        count += other.count;
    }

    /** The same, moved. */
    void add(Mesh other, Vec by) {
        int from = count * FLOATS;
        add(other);
        for (int i = from; i < count * FLOATS; i += FLOATS) {
            floats[i] += (float) by.x();
            floats[i + 1] += (float) by.y();
            floats[i + 2] += (float) by.z();
        }
    }

    /** Every vertex from number {@code from} on is lit as if it faced {@code normal}. */
    void facing(int from, Vec normal) {
        for (int i = from * FLOATS; i < count * FLOATS; i += FLOATS) {
            floats[i + 5] = (float) normal.x();
            floats[i + 6] = (float) normal.y();
            floats[i + 7] = (float) normal.z();
        }
    }

    /** How far its furthest vertex is from the place it is measured from. */
    double reach() {
        double most = 0;
        for (int i = 0; i < count * FLOATS; i += FLOATS) {
            most = Math.max(most, floats[i] * floats[i] + floats[i + 1] * floats[i + 1] + floats[i + 2] * floats[i + 2]);
        }
        return Math.sqrt(most) + 0.01;
    }

    void vertex(Vec at, float u, float v, Vec normal, int colour) {
        if ((count + 1) * FLOATS > floats.length) {
            floats = Arrays.copyOf(floats, floats.length * 2);
            ints = Arrays.copyOf(ints, ints.length * 2);
        }
        int f = count * FLOATS;
        floats[f] = (float) at.x();
        floats[f + 1] = (float) at.y();
        floats[f + 2] = (float) at.z();
        floats[f + 3] = u;
        floats[f + 4] = v;
        floats[f + 5] = (float) normal.x();
        floats[f + 6] = (float) normal.y();
        floats[f + 7] = (float) normal.z();
        ints[count * INTS] = colour;
        ints[count * INTS + 1] = slot;
        count++;
    }

    /**
     * A flat quad seen from the side {@code normal} points to, whichever way round its corners are given. The texture
     * runs from {@code a} (u0, v0) to {@code b} (u1, v0) and from {@code b} to {@code c} (u1, v1).
     */
    void quad(Vec a, Vec b, Vec c, Vec d, Vec normal, float u0, float v0, float u1, float v1, int colour) {
        if (turnsTo(a, b, c, d, normal)) {
            vertex(a, u0, v0, normal, colour);
            vertex(b, u1, v0, normal, colour);
            vertex(c, u1, v1, normal, colour);
            vertex(d, u0, v1, normal, colour);
        } else {
            vertex(d, u0, v1, normal, colour);
            vertex(c, u1, v1, normal, colour);
            vertex(b, u1, v0, normal, colour);
            vertex(a, u0, v0, normal, colour);
        }
    }

    /**
     * A strip along a bent thing: {@code a} and {@code b} at its near end, {@code c} and {@code d} at its far end, each
     * end with its own normal, colour and light sample. The texture is laid as in {@link #quad}.
     */
    void ribbon(Vec a, Vec b, Vec c, Vec d, Vec near, Vec far, float u0, float v0, float u1, float v1, int colour,
            int colourFar, int slotNear, int slotFar) {
        boolean turns = turnsTo(a, b, c, d, near.plus(far));
        slot(slotNear);
        vertex(turns ? a : b, turns ? u0 : u1, v0, near, colour);
        if (turns) {
            vertex(b, u1, v0, near, colour);
            slot(slotFar);
            vertex(c, u1, v1, far, colourFar);
            vertex(d, u0, v1, far, colourFar);
        } else {
            vertex(a, u0, v0, near, colour);
            slot(slotFar);
            vertex(d, u0, v1, far, colourFar);
            vertex(c, u1, v1, far, colourFar);
        }
        slot(slotNear);
    }

    /**
     * Whether nobody at this place, in the mesh's own measure, sees the front of the quad that starts at vertex
     * {@code first}. Close to its edge it counts as seen, for the view sways a little around that place.
     */
    public boolean turnedAway(int first, float x, float y, float z) {
        int a = first * FLOATS;
        return behind(a, a + FLOATS, a + 2 * FLOATS, x, y, z) && behind(a + 2 * FLOATS, a + 3 * FLOATS, a, x, y, z);
    }

    private boolean behind(int a, int b, int c, float x, float y, float z) {
        float ax = floats[a];
        float ay = floats[a + 1];
        float az = floats[a + 2];
        float bx = floats[b] - ax;
        float by = floats[b + 1] - ay;
        float bz = floats[b + 2] - az;
        float cx = floats[c] - ax;
        float cy = floats[c + 1] - ay;
        float cz = floats[c + 2] - az;
        float nx = by * cz - bz * cy;
        float ny = bz * cx - bx * cz;
        float nz = bx * cy - by * cx;
        float before = nx * (x - ax) + ny * (y - ay) + nz * (z - az);
        return before <= 0 && before * before >= SWAY * SWAY * (nx * nx + ny * ny + nz * nz);
    }

    /** Whether these corners run anticlockwise for somebody {@code normal} points at. */
    static boolean turnsTo(Vec a, Vec b, Vec c, Vec d, Vec normal) {
        return c.minus(a).cross(d.minus(b)).dot(normal) >= 0;
    }

    /**
     * A box from {@code low} to {@code high} in the frame of {@code at}: x to the right, y up and z forward along the
     * unit vectors given.
     */
    void box(Vec at, Vec right, Vec up, Vec along, Vec low, Vec high, Skin skin, int colour) {
        Vec[] c = new Vec[8];
        for (int i = 0; i < 8; i++) {
            c[i] = at.plus(right.times((i & 1) == 0 ? low.x() : high.x()))
                    .plus(up.times((i & 2) == 0 ? low.y() : high.y()))
                    .plus(along.times((i & 4) == 0 ? low.z() : high.z()));
        }
        double w = (high.x() - low.x()) * Skin.SCALE;
        double h = (high.y() - low.y()) * Skin.SCALE;
        double l = (high.z() - low.z()) * Skin.SCALE;
        face(c[0], c[4], c[6], c[2], right.times(-1), skin, l, h, colour);
        face(c[1], c[5], c[7], c[3], right, skin, l, h, colour);
        face(c[0], c[1], c[5], c[4], up.times(-1), skin, w, l, colour);
        face(c[2], c[3], c[7], c[6], up, skin, w, l, colour);
        face(c[0], c[1], c[3], c[2], along.times(-1), skin, w, h, colour);
        face(c[4], c[5], c[7], c[6], along, skin, w, h, colour);
    }

    void face(Vec a, Vec b, Vec c, Vec d, Vec normal, Skin skin, double across, double down, int colour) {
        // A face longer than its part of the texture shows it squeezed rather than running into the next one.
        quad(a, b, c, d, normal, skin.u(0), skin.v(0), skin.u(across), skin.v(down), colour);
    }

    /** A straight bar of square section between two points, without its ends. */
    void bar(Vec from, Vec to, Vec up, double half, Skin skin, int colour) {
        Vec along = to.minus(from).unit();
        Vec u = up.without(along).unit();
        Vec r = along.cross(u);
        double l = to.minus(from).length() * Skin.SCALE;
        double w = half * 2 * Skin.SCALE;
        Vec[] corner = {r.times(half).plus(u.times(half)), u.times(half).minus(r.times(half)),
                r.times(-half).minus(u.times(half)), r.times(half).minus(u.times(half))};
        Vec[] out = {u, r.times(-1), u.times(-1), r};
        for (int i = 0; i < 4; i++) {
            Vec a = corner[i];
            Vec b = corner[(i + 1) % 4];
            face(from.plus(a), from.plus(b), to.plus(b), to.plus(a), out[i], skin, w, l, colour);
        }
    }

    /**
     * A straight beam between two points, its texture running along it on every side.
     *
     * @param up    any direction the beam does not run along
     * @param wide  half its width, across {@code up}
     * @param high  half its height
     * @param piece any number: beams with other numbers show another part of the texture
     * @param ends  whether its ends are seen
     */
    void beam(Vec from, Vec to, Vec up, double wide, double high, Skin skin, int colour, int piece, boolean ends) {
        Vec along = to.minus(from).unit();
        Vec u = up.without(along).unit();
        Vec r = along.cross(u);
        double length = to.minus(from).length() * Skin.SCALE;
        Vec[] corner = {r.times(wide).plus(u.times(high)), u.times(high).minus(r.times(wide)),
                r.times(-wide).minus(u.times(high)), r.times(wide).minus(u.times(high))};
        Vec[] out = {u, r.times(-1), u.times(-1), r};
        for (int i = 0; i < 4; i++) {
            Vec a = corner[i];
            Vec b = corner[(i + 1) % 4];
            double across = (i % 2 == 0 ? wide : high) * 2 * Skin.SCALE;
            double start = skin.start(piece + i, across);
            quad(from.plus(a), from.plus(b), to.plus(b), to.plus(a), out[i], skin.u(start), skin.v(0),
                    skin.u(start + across), skin.v(length), colour);
        }
        for (int end = 0; ends && end < 2; end++) {
            Vec at = end == 0 ? from : to;
            face(at.plus(corner[0]), at.plus(corner[1]), at.plus(corner[2]), at.plus(corner[3]),
                    along.times(end == 0 ? -1 : 1), skin, wide * 2 * Skin.SCALE, high * 2 * Skin.SCALE, colour);
        }
    }

    /**
     * A round bar of flat sides between two points, without its ends; each end takes its own light sample. {@code up}
     * is any direction the bar does not run along.
     */
    void tube(Vec from, Vec to, Vec up, double radius, int sides, int slotFrom, int slotTo, Skin skin, int colour) {
        Vec along = to.minus(from).unit();
        Vec u = up.without(along).unit();
        Vec r = along.cross(u);
        double length = to.minus(from).length() * Skin.SCALE;
        for (int k = 0; k < sides; k++) {
            double t0 = 2 * Math.PI * k / sides + Math.PI / 2;
            double t1 = 2 * Math.PI * (k + 1) / sides + Math.PI / 2;
            Vec n0 = r.times(Math.cos(t0)).plus(u.times(Math.sin(t0)));
            Vec n1 = r.times(Math.cos(t1)).plus(u.times(Math.sin(t1)));
            float u0 = skin.u((double) skin.width * k / sides);
            float u1 = skin.u((double) skin.width * (k + 1) / sides);
            slot(slotFrom);
            vertex(from.plus(n0.times(radius)), u0, skin.v(0), n0, colour);
            slot(slotTo);
            vertex(to.plus(n0.times(radius)), u0, skin.v(length), n0, colour);
            vertex(to.plus(n1.times(radius)), u1, skin.v(length), n1, colour);
            slot(slotFrom);
            vertex(from.plus(n1.times(radius)), u1, skin.v(0), n1, colour);
        }
    }
}
