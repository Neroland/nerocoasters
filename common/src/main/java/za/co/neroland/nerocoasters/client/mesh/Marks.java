package za.co.neroland.nerocoasters.client.mesh;

import java.util.Collection;

import za.co.neroland.nerocoasters.track.Cell;
import za.co.neroland.nerocoasters.track.Vec;

/** What points out trouble in a plan. */
public final class Marks {

    /** The most blocked blocks that are marked. */
    static final int MOST = 512;
    private static final int RED = 0xFFFF3B30;
    private static final Vec AHEAD = new Vec(0, 0, -1);

    private Marks() {
    }

    /** Red blocks, a little larger than what stands there, with places measured from {@code base}. */
    public static Mesh blocked(Collection<Cell> cells, Vec base) {
        Mesh mesh = new Mesh();
        int left = MOST;
        for (Cell cell : cells) {
            if (left-- == 0) {
                break;
            }
            mesh.box(new Vec(cell.x(), cell.y(), cell.z()).minus(base), CarMesh.RIGHT, Vec.UP, AHEAD,
                    new Vec(-0.02, -0.02, -1.02), new Vec(1.02, 1.02, 0.02), Skin.PANEL, RED);
        }
        return mesh.trim();
    }

    /** A red exclamation mark standing on its place. */
    public static Mesh warning() {
        Mesh mesh = new Mesh();
        mesh.box(Vec.ZERO, CarMesh.RIGHT, Vec.UP, AHEAD, new Vec(-0.14, 0, -0.14), new Vec(0.14, 0.28, 0.14),
                Skin.METAL, RED);
        mesh.box(Vec.ZERO, CarMesh.RIGHT, Vec.UP, AHEAD, new Vec(-0.14, 0.45, -0.14), new Vec(0.14, 1.4, 0.14),
                Skin.METAL, RED);
        return mesh.trim();
    }
}
