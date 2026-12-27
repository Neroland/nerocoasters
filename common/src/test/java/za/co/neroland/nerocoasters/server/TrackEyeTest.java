package za.co.neroland.nerocoasters.server;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

class TrackEyeTest {

    @Test
    void aComparatorReadsTheSpeed() {
        assertEquals(1, TrackEye.strength(0));
        assertEquals(8, TrackEye.strength(22.5));
        assertEquals(15, TrackEye.strength(45));
        assertEquals(15, TrackEye.strength(80));
    }
}
