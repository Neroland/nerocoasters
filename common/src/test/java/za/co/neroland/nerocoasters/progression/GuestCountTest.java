package za.co.neroland.nerocoasters.progression;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.List;

import org.junit.jupiter.api.Test;

class GuestCountTest {

    @Test
    void everyThresholdIsCrossedOnce() {
        assertEquals(List.of(1L), GuestCount.crossed(0, 1));
        assertEquals(List.of(), GuestCount.crossed(1, 9));
        assertEquals(List.of(10L), GuestCount.crossed(9, 12));
        assertEquals(List.of(50L, 100L), GuestCount.crossed(49, 100));
    }

    @Test
    void aTotalThatDoesNotRiseCrossesNothing() {
        assertEquals(List.of(), GuestCount.crossed(10, 10));
        assertEquals(List.of(), GuestCount.crossed(100, 5));
    }
}
