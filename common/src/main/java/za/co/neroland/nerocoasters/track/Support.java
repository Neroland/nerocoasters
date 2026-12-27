package za.co.neroland.nerocoasters.track;

import java.util.ArrayList;
import java.util.List;

/**
 * One support: a straight post. Most stand under the track and take up a column of blocks from the ground to just below
 * it. A post beside a track that trains hang from goes higher and reaches over to it.
 *
 * @param x      the middle of the post
 * @param z      the middle of the post
 * @param bottom the lowest block it takes up
 * @param top    the height of the track's centre line where it is held
 * @param toX    where the track it holds runs; the same as {@code x} for a post under the track
 * @param toZ    where the track it holds runs
 */
public record Support(double x, double z, int bottom, double top, double toX, double toZ) {

    /** How many blocks a post beside the track goes on above the track's own block. */
    public static final int RISE = 2;

    /** A post under the track. */
    public Support(double x, double z, int bottom, double top) {
        this(x, z, bottom, top, x, z);
    }

    /** Whether it stands beside the track and reaches over to it. */
    public boolean reaches() {
        return x != toX || z != toZ;
    }

    /** The blocks it takes up, from the ground up; for a post under the track, the track's own block is not one of them. */
    public List<Cell> cells() {
        List<Cell> out = new ArrayList<>();
        int cx = (int) Math.floor(x);
        int cz = (int) Math.floor(z);
        int end = (int) Math.floor(top) + (reaches() ? RISE + 1 : 0);
        for (int y = bottom; y < end; y++) {
            out.add(new Cell(cx, y, cz));
        }
        return out;
    }
}
