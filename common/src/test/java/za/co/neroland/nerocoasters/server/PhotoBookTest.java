package za.co.neroland.nerocoasters.server;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

import za.co.neroland.nerocoasters.track.Vec;

class PhotoBookTest {

    private static final Vec EAST = new Vec(1, 0, 0);

    @Test
    void aLiftIsSteepAndADropIsNegative() {
        assertEquals(0, PhotoBook.pitch(EAST), 0.01);
        assertEquals(45, PhotoBook.pitch(new Vec(1, 1, 0).unit()), 0.01);
        assertEquals(-90, PhotoBook.pitch(new Vec(0, -1, 0)), 0.01);
    }

    @Test
    void aRiderLeansToTheirRight() {
        assertEquals(0, PhotoBook.roll(EAST, Vec.UP), 0.01);
        // South is to the right of a rider who looks east.
        assertEquals(90, PhotoBook.roll(EAST, new Vec(0, 0, 1)), 0.01);
        assertEquals(-45, PhotoBook.roll(EAST, new Vec(0, 1, -1).unit()), 0.01);
        assertEquals(180, Math.abs(PhotoBook.roll(EAST, new Vec(0, -1, 0))), 0.01);
        assertEquals(0, PhotoBook.roll(new Vec(0, 1, 0), EAST), 0.01);
        assertEquals(0, PhotoBook.roll(new Vec(1, 1, 0).unit(), new Vec(-1, 1, 0).unit()), 0.01);
    }
}
