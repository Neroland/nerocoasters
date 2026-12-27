package za.co.neroland.nerocoasters.client.mesh;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.BitSet;
import java.util.List;

import org.junit.jupiter.api.Test;

import za.co.neroland.nerocoasters.client.mesh.TrackMesh.Built;
import za.co.neroland.nerocoasters.client.mesh.TrackMesh.Detail;
import za.co.neroland.nerocoasters.track.Cell;
import za.co.neroland.nerocoasters.track.TestTracks;
import za.co.neroland.nerocoasters.track.TrackPath;
import za.co.neroland.nerocoasters.track.Vec;

/** Checks the prepared pictures of a ride: every side faces outwards, stays in bounds and stays cheap. */
class RideMeshTest {

    private static Vec at(Mesh mesh, int vertex, int offset) {
        float[] f = mesh.floats();
        int i = vertex * Mesh.FLOATS + offset;
        return new Vec(f[i], f[i + 1], f[i + 2]);
    }

    private static void sound(Mesh mesh, int slots) {
        assertEquals(0, mesh.count() % 4);
        for (int q = 0; q < mesh.count(); q += 4) {
            Vec turn = at(mesh, q + 2, 0).minus(at(mesh, q, 0)).cross(at(mesh, q + 3, 0).minus(at(mesh, q + 1, 0)));
            assertTrue(turn.length() > 1.0E-7, "quad " + q / 4 + " is flat");
            for (int v = q; v < q + 4; v++) {
                Vec normal = at(mesh, v, 5);
                assertEquals(1, normal.length(), 1.0E-3);
                assertTrue(turn.unit().dot(normal) > 0.3, "quad " + q / 4 + " faces inwards");
                float u = mesh.floats()[v * Mesh.FLOATS + 3];
                float w = mesh.floats()[v * Mesh.FLOATS + 4];
                assertTrue(u >= 0 && u <= 1 && w >= 0 && w <= 1);
                int slot = mesh.ints()[v * Mesh.INTS + 1];
                assertTrue(slot >= 0 && slot < slots, "light sample " + slot + " of " + slots);
            }
        }
    }

    @Test
    void everyStretchFacesOutwardsAndStaysInBounds() {
        for (TrackPath path : List.of(TestTracks.path(TestTracks.familyRide()), TestTracks.path(TestTracks.loop()))) {
            BitSet whole = new BitSet();
            int[] count = new int[Detail.values().length];
            for (TrackModel.Stretch stretch : TrackModel.build(path, whole, null, Vec.ZERO).stretches()) {
                for (Detail detail : Detail.values()) {
                    Built built = stretch.build(detail);
                    sound(built.track(), stretch.samples());
                    sound(built.chain(), stretch.samples());
                    count[detail.ordinal()] += built.track().count();
                    for (int v = 0; v < built.track().count(); v++) {
                        assertTrue(at(built.track(), v, 0).length() <= stretch.radius());
                    }
                }
            }
            double length = path.length();
            assertTrue(count[Detail.FAR.ordinal()] < length * 60, "far: " + count[2] / length);
            assertTrue(count[Detail.MIDDLE.ordinal()] < length * 150, "middle: " + count[1] / length);
            assertTrue(count[Detail.NEAR.ordinal()] < length * 420, "near: " + count[0] / length);
        }
    }

    @Test
    void theChainNeverLeavesItsPartOfTheTexture() {
        TrackPath path = TestTracks.path(TestTracks.familyRide());
        double[] at = TrackMesh.stretches(path);
        int chain = 0;
        float most = (Skin.CHAIN.y + Skin.CHAIN.height - Skin.LINK) / (float) Skin.SIZE;
        for (int i = 0; i + 1 < at.length; i++) {
            Mesh mesh = TrackMesh.build(path, new BitSet(), at[i], at[i + 1], Detail.FAR, Vec.ZERO).chain();
            chain += mesh.count();
            for (int v = 0; v < mesh.count(); v++) {
                assertTrue(mesh.floats()[v * Mesh.FLOATS + 4] <= most);
            }
        }
        assertTrue(chain > 0);
    }

    @Test
    void nothingIsDrawnWhereATrackIsBroken() {
        TrackPath path = TestTracks.path(TestTracks.familyRide());
        double[] at = TrackMesh.stretches(path);
        double s = (at[1] + at[2]) / 2;
        Vec hole = path.position(s);
        BitSet gone = TrackMesh.gone(path, List.of(Cell.of(hole)));
        assertTrue(gone.get(path.index(s)));
        assertTrue(gone.cardinality() * path.step() < 4);
        Mesh whole = TrackMesh.build(path, new BitSet(), at[1], at[2], Detail.NEAR, path.local(s)).track();
        Mesh torn = TrackMesh.build(path, gone, at[1], at[2], Detail.NEAR, path.local(s)).track();
        sound(torn, TrackMesh.slots(at[1], at[2]));
        assertTrue(nearest(whole) < 0.6);
        assertTrue(nearest(torn) > 0.4);

        TrackModel before = TrackModel.build(path, new BitSet(), null, Vec.ZERO);
        TrackModel after = TrackModel.build(path, gone, before, Vec.ZERO);
        assertSame(before.stretches()[4], after.stretches()[4]);
        assertFalse(before.stretches()[1] == after.stretches()[1]);
    }

    private static double nearest(Mesh mesh) {
        double best = 1000;
        for (int v = 0; v < mesh.count(); v++) {
            best = Math.min(best, at(mesh, v, 0).length());
        }
        return best;
    }

    @Test
    void theCarFacesOutwards() {
        for (Mesh mesh : List.of(CarMesh.body(true), CarMesh.body(false), CarMesh.bar(), CarMesh.coupler())) {
            sound(mesh, 1);
            assertTrue(mesh.count() > 0 && mesh.count() < 2000, "vertices: " + mesh.count());
        }
    }

    @Test
    void aViewConeSeesWhatIsInThePicture() {
        ViewCone cone = ViewCone.of(0, 0, -1, 70, 16 / 9.0, 100);
        assertTrue(cone.sees(0, 0, -50, 1));
        assertTrue(cone.sees(0, 0, 3, 4));
        assertFalse(cone.sees(0, 0, 50, 8));
        assertFalse(cone.sees(0, 0, -200, 8));
        // The corner of the picture.
        double up = Math.tan(Math.toRadians(35));
        assertTrue(cone.sees(up * 16 / 9 * 20, up * 20, -20, 0.1));
        assertFalse(cone.sees(60, 0, -20, 1));
    }
}
