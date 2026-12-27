package za.co.neroland.nerocoasters.client.mesh;

/**
 * A part of the ride texture, in pixels of {@code textures/entity/ride.png}. The picture is drawn by
 * {@code tools/gen_ride_texture.py}, which uses the same numbers.
 */
public enum Skin {

    METAL(0, 0, 64, 64),
    RAIL(64, 0, 64, 64),
    /** A chain running down the picture: one link every {@link #LINK} pixels. */
    CHAIN(128, 0, 16, 64),
    STRIPE(144, 0, 48, 16),
    RUBBER(192, 0, 32, 32),
    SEAT(0, 64, 32, 32),
    PANEL(64, 64, 64, 64),
    GRATE(128, 64, 64, 64);

    public static final int SIZE = 256;
    /** Pixels to a block. */
    public static final int SCALE = 32;
    public static final int LINK = 8;
    private static final float EDGE = 0.05F;

    final int x;
    final int y;
    final int width;
    final int height;

    Skin(int x, int y, int width, int height) {
        this.x = x;
        this.y = y;
        this.width = width;
        this.height = height;
    }

    /** The texture coordinate of a pixel across this part, kept inside it. */
    public float u(double pixels) {
        return (x + (float) Math.max(EDGE, Math.min(width - EDGE, pixels))) / SIZE;
    }

    public float v(double pixels) {
        return (y + (float) Math.max(EDGE, Math.min(height - EDGE, pixels))) / SIZE;
    }
}
