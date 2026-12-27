package za.co.neroland.nerocoasters.client.mesh;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotSame;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.BitSet;
import java.util.List;

import org.junit.jupiter.api.Test;

import za.co.neroland.nerocoasters.client.mesh.TrackMesh.Built;
import za.co.neroland.nerocoasters.client.mesh.TrackMesh.Detail;
import za.co.neroland.nerocoasters.ride.Family;
import za.co.neroland.nerocoasters.ride.Livery;
import za.co.neroland.nerocoasters.track.Cell;
import za.co.neroland.nerocoasters.track.TestTracks;
import za.co.neroland.nerocoasters.track.TrackPath;
import za.co.neroland.nerocoasters.track.Vec;

/** Checks the prepared pictures of a ride: every side faces outwards, stays in bounds and stays cheap. */
class RideMeshTest {

    static Vec at(Mesh mesh, int vertex, int offset) {
        float[] f = mesh.floats();
        int i = vertex * Mesh.FLOATS + offset;
        return new Vec(f[i], f[i + 1], f[i + 2]);
    }

    static void sound(Mesh mesh, int slots) {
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

    /** The tracks a kind of coaster may have. */
    private static List<TrackPath> paths(Family family) {
        List<TrackPath> out = new ArrayList<>(List.of(TestTracks.path(TestTracks.familyRide())));
        if (family != Family.MINE_TRAIN && family != Family.TIMBER) {
            out.add(TestTracks.path(TestTracks.loop()));
        }
        return out;
    }

    @Test
    void everyStretchOfEveryKindFacesOutwardsAndStaysInBounds() {
        for (Family family : Family.values()) {
            TrackMesh.Style style = TrackMesh.Style.standing(Livery.of(family));
            for (TrackPath path : paths(family)) {
                int[] count = new int[Detail.values().length];
                int glow = 0;
                for (TrackModel.Stretch stretch : TrackModel.build(path, new BitSet(), null, Vec.ZERO, style).stretches()) {
                    for (Detail detail : Detail.values()) {
                        Built built = stretch.build(detail);
                        glow += built.glow().count();
                        for (Mesh mesh : List.of(built.track(), built.glow(), built.chain())) {
                            sound(mesh, stretch.samples());
                            count[detail.ordinal()] += mesh.count();
                            for (int v = 0; v < mesh.count(); v++) {
                                assertTrue(at(mesh, v, 0).length() <= stretch.radius(), family + " sticks out");
                            }
                        }
                    }
                }
                double length = path.length();
                assertTrue(count[Detail.FAR.ordinal()] < length * 60, family + " far: " + count[2] / length);
                assertTrue(count[Detail.MIDDLE.ordinal()] < length * 150, family + " middle: " + count[1] / length);
                assertTrue(count[Detail.NEAR.ordinal()] < length * 420, family + " near: " + count[0] / length);
                assertEquals(family == Family.MAG, glow > 0, family + " shines");
            }
        }
    }

    @Test
    void paintChangesTheTrackButNotItsShape() {
        TrackPath path = TestTracks.path(TestTracks.familyRide());
        double[] at = TrackMesh.stretches(path);
        for (Family family : Family.values()) {
            Livery plain = Livery.of(family);
            Mesh own = track(path, at, plain);
            Mesh red = track(path, at, plain.painted(Livery.Coat.TRACK, 15));
            assertArrayEquals(own.floats(), red.floats());
            assertFalse(Arrays.equals(own.ints(), red.ints()), family + " takes no paint");
            assertArrayEquals(own.ints(), track(path, at, plain.painted(Livery.Coat.CARS, 15)).ints());
        }
        TrackModel steel = TrackModel.build(path, new BitSet(), null, Vec.ZERO);
        TrackModel wood = TrackModel.build(path, new BitSet(), steel, Vec.ZERO,
                TrackMesh.Style.standing(Livery.of(Family.TIMBER)));
        assertNotSame(steel.stretches()[0], wood.stretches()[0]);
    }

    private static Mesh track(TrackPath path, double[] at, Livery livery) {
        return TrackMesh.build(path, new BitSet(), at[1], at[2], Detail.NEAR, Vec.ZERO, TrackMesh.Style.standing(livery)).track();
    }

    @Test
    void trainsHangUnderAnInvertedTrack() {
        TrackPath path = TestTracks.path(TestTracks.familyRide());
        double s = 2;
        for (Family family : Family.values()) {
            Mesh mesh = TrackMesh.build(path, new BitSet(), s, s + 1, Detail.FAR, path.local(s),
                    TrackMesh.Style.standing(Livery.of(family))).track();
            double most = 0;
            for (int v = 0; v < mesh.count(); v++) {
                Vec at = at(mesh, v, 0);
                if (Math.abs(at.dot(path.direction(s).cross(path.up(s)))) < 0.3) {
                    most = Math.max(most, at.dot(path.up(s)));
                }
            }
            assertEquals(family == Family.INVERTED, most > 0.4, family + " reaches up to " + most);
        }
    }

    @Test
    void theChainNeverLeavesItsPartOfTheTexture() {
        TrackPath path = TestTracks.path(TestTracks.familyRide());
        double[] at = TrackMesh.stretches(path);
        for (Family family : Family.values()) {
            Skin skin = family == Family.MAG ? Skin.PULSE : Skin.CHAIN;
            float most = (skin.y + skin.height - Skin.LINK) / (float) Skin.SIZE;
            int chain = 0;
            for (int i = 0; i + 1 < at.length; i++) {
                Built built = TrackMesh.build(path, new BitSet(), at[i], at[i + 1], Detail.FAR, Vec.ZERO,
                        TrackMesh.Style.standing(Livery.of(family)));
                assertEquals(family == Family.MAG, built.chainShines());
                Mesh mesh = built.chain();
                chain += mesh.count();
                for (int v = 0; v < mesh.count(); v++) {
                    assertTrue(mesh.floats()[v * Mesh.FLOATS + 4] <= most);
                }
            }
            assertTrue(chain > 0, family + " has no chain");
        }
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
        for (Family family : Family.values()) {
            TrackMesh.Style style = TrackMesh.Style.standing(Livery.of(family));
            Mesh whole = TrackMesh.build(path, new BitSet(), at[1], at[2], Detail.NEAR, path.local(s), style).track();
            Mesh torn = TrackMesh.build(path, gone, at[1], at[2], Detail.NEAR, path.local(s), style).track();
            sound(torn, TrackMesh.slots(at[1], at[2]));
            assertTrue(nearest(whole) < 0.6, family + " whole");
            assertTrue(nearest(torn) > 0.4, family + " torn: " + nearest(torn));
        }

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
