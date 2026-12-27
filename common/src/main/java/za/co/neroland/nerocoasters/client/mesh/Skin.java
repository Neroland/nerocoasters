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
    /** A steel rope running down the picture, its twist over again every {@link #LINK} pixels. */
    ROPE(224, 0, 16, 64),
    SEAT(0, 64, 32, 32),
    PANEL(64, 64, 64, 64),
    GRATE(128, 64, 64, 64),
    /** Wood with its grain running down the picture. */
    WOOD(0, 192, 64, 64),
    /** Short boards side by side down the picture, one every {@link #BOARD} pixels. */
    BOARDS(64, 192, 64, 64),
    STONE(128, 192, 64, 64),
    /** Lights that run like the chain does, one every {@link #LINK} pixels. */
    PULSE(192, 192, 16, 64),
    GLOW(208, 192, 48, 64),
    /** Planks lying along the picture. */
    PLANK(0, 128, 64, 64),
    /** One plate of a car with its rivets, drawn whole on each side it covers; so are those below. */
    HULL(64, 128, 64, 32),
    PAD(64, 160, 32, 32),
    SHINE(96, 160, 32, 32),
    LAMP(128, 128, 32, 32),
    SLEEK(160, 128, 64, 32),
    /** An iron band with rivets down its middle. */
    BAND(128, 160, 16, 32),
    MIRROR(144, 16, 48, 48),
    /** Stretched canvas with a seam at both sides, its folds running down the picture. */
    CLOTH(192, 64, 64, 64),
    /** A bright star on a darker plate. */
    STAR(32, 64, 32, 32),
    /** Carved and painted boards. */
    TRIM(0, 96, 64, 32);

    public static final int SIZE = 256;
    /** Pixels to a block. */
    public static final int SCALE = 32;
    public static final int LINK = 8;
    static final int BOARD = 8;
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

    /** Where a strip this wide starts: by {@code piece} somewhere else, so that boards do not all look the same. */
    double start(int piece, double across) {
        int room = Math.max(0, width - (int) Math.ceil(across));
        return room == 0 ? 0 : Math.floorMod(piece * 23, room + 1);
    }

    public float v(double pixels) {
        return (y + (float) Math.max(EDGE, Math.min(height - EDGE, pixels))) / SIZE;
    }
}
