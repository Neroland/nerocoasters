package za.co.neroland.nerocoasters.client.mesh;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

import za.co.neroland.nerocoasters.track.Vec;

/** Which sides of a mesh are left out because nobody can see them. */
class TurnedAwayTest {

    private static final Vec NORTH = new Vec(0, 0, 1);
    private static final Vec EAST = new Vec(1, 0, 0);

    private static Mesh box() {
        Mesh mesh = new Mesh();
        mesh.box(Vec.ZERO, EAST, Vec.UP, NORTH, new Vec(-1, -1, -1), new Vec(1, 1, 1), Skin.METAL, 0xFFFFFF);
        return mesh;
    }

    private static int seen(Mesh mesh, float x, float y, float z) {
        int seen = 0;
        for (int i = 0; i < mesh.count(); i += 4) {
            seen += mesh.turnedAway(i, x, y, z) ? 0 : 1;
        }
        return seen;
    }

    @Test
    void aBoxShowsOnlyTheSidesTowardsTheEye() {
        assertEquals(24, box().count());
        assertEquals(1, seen(box(), 0, 0, 10));
        assertEquals(1, seen(box(), 0, -10, 0));
        assertEquals(2, seen(box(), 10, 10, 0));
        assertEquals(3, seen(box(), -10, 10, 10));
    }

    @Test
    void theSideThatIsSeenIsTheNearOne() {
        Mesh mesh = box();
        for (int i = 0; i < mesh.count(); i += 4) {
            float normal = mesh.floats()[i * Mesh.FLOATS + 5];
            assertEquals(normal < 0.5F, mesh.turnedAway(i, 10, 0, 0));
        }
    }

    @Test
    void aSideSeenAlmostFromItsEdgeStays() {
        assertEquals(2, seen(box(), 0.9F, 0, 10));
        assertEquals(1, seen(box(), 0.5F, 0, 10));
    }

    @Test
    void aTwistedSideStaysWhileOneHalfIsSeen() {
        Mesh mesh = new Mesh();
        mesh.quad(new Vec(0, 0, 0), new Vec(1, 0, 0), new Vec(1, 1, 2), new Vec(0, 1, 0), NORTH, 0, 0, 1, 1, 0xFFFFFF);
        assertFalse(mesh.turnedAway(0, 0, 0, 20));
        assertFalse(mesh.turnedAway(0, 0, 20, 0));
        assertTrue(mesh.turnedAway(0, 0, 0, -20));
    }
}
