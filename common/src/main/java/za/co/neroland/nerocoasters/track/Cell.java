package za.co.neroland.nerocoasters.track;

/** One block position, in plain Java. */
public record Cell(int x, int y, int z) {

    /** The block {@code at} is in. */
    public static Cell of(Vec at) {
        return new Cell((int) Math.floor(at.x()), (int) Math.floor(at.y()), (int) Math.floor(at.z()));
    }

    /** The middle of this block. */
    public Vec middle() {
        return new Vec(x + 0.5, y + 0.5, z + 0.5);
    }
}
