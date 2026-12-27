package za.co.neroland.nerocoasters.client.mesh;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class ShowMeshTest {

    @Test
    void aBeamGetsPalerAndEndsWhereItShould() {
        Mesh beam = ShowMesh.beam(5, 8);
        assertTrue(beam.fades());
        int near = 0;
        int far = 255;
        for (int i = 0; i < beam.count(); i++) {
            float z = beam.floats()[i * Mesh.FLOATS + 2];
            assertTrue(z <= 0.03F && z >= -8.01F);
            int clear = beam.ints()[i * Mesh.INTS] >>> 24;
            near = z > -0.01F && z < 0.01F ? Math.max(near, clear) : near;
            far = z < -7.99F ? Math.min(far, clear) : far;
        }
        assertTrue(far < near, far + " " + near);
    }

    @Test
    void nothingIsLongerThanItsReach() {
        assertEquals(ShowMesh.beam(1, ShowMesh.REACH), ShowMesh.beam(1, 500));
        assertTrue(ShowMesh.beam(1, 500).reach() < ShowMesh.REACH + 4);
        assertTrue(ShowMesh.flash().count() % 4 == 0 && ShowMesh.flake(-1).count() == 8);
    }
}
