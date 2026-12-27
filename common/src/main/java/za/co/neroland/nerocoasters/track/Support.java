package za.co.neroland.nerocoasters.track;

import java.util.ArrayList;
import java.util.List;

/**
 * One support: a straight post under the track. It takes up a column of blocks, from the ground to just below the track.
 *
 * @param x      where the track runs over it
 * @param z      where the track runs over it
 * @param bottom the lowest block it takes up
 * @param top    the height of the track's centre line above it
 */
public record Support(double x, double z, int bottom, double top) {

    /** The blocks it takes up, from the ground up; the track's own block is not one of them. */
    public List<Cell> cells() {
        List<Cell> out = new ArrayList<>();
        int cx = (int) Math.floor(x);
        int cz = (int) Math.floor(z);
        for (int y = bottom; y < (int) Math.floor(top); y++) {
            out.add(new Cell(cx, y, cz));
        }
        return out;
    }
}
