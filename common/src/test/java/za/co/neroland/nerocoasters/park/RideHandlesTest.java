package za.co.neroland.nerocoasters.park;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class RideHandlesTest {

    @Test
    void aHandleFindsItsRideUntilTheServerStartsAgain() {
        RideView own = Rides.own();
        String handle = RideHandles.of(own);
        assertTrue(RideHandles.wellFormed(handle));
        assertEquals(own, RideHandles.find(Rides.all(), handle));
        RideHandles.rotate();
        assertNotEquals(handle, RideHandles.of(own));
        assertNull(RideHandles.find(Rides.all(), handle));
    }

    @Test
    void theSameNumberInAnotherWorldIsAnotherRide() {
        assertNotEquals(RideHandles.of(Rides.WORLD, 1), RideHandles.of("minecraft:the_nether", 1));
        assertNotEquals(RideHandles.of(Rides.WORLD, 1), RideHandles.of(Rides.WORLD, 2));
    }

    @Test
    void anythingElseIsNoHandle() {
        for (String bad : new String[] {null, "", "1", "ABCDEF012345", "../../../..", "0123456789abc"}) {
            assertFalse(RideHandles.wellFormed(bad));
            assertNull(RideHandles.find(Rides.all(), bad));
        }
    }
}
