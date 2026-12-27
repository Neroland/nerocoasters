package za.co.neroland.nerocoasters.command;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

import za.co.neroland.nerocoasters.ride.Family;
import za.co.neroland.nerocoasters.ride.RideTrack;
import za.co.neroland.nerocoasters.track.TrackNode;

class GalleryLayoutTest {

    @Test
    void theRideComesBackToItsStationAndIsGentle() {
        RideTrack track = RideTrack.of(GalleryLayout.ride(100, 64, -40), true, Family.STEEL.forces(1, GalleryLayout.CARS));
        assertNotNull(track);
        assertTrue(track.longest() >= GalleryLayout.CARS, "the train fits the station");
        assertNotNull(track.test());
        assertTrue(track.test().finished(), track.test()::toString);
        assertTrue(track.test().mostSeat() < 4.5, track.test()::toString);
        assertTrue(track.test().leastSeat() > -1, track.test()::toString);
    }

    @Test
    void thePlannedRideKeepsClearOfTheFinishedOne() {
        for (TrackNode node : GalleryLayout.site(0, 0, 0).nodes()) {
            assertTrue(node.pos().z() < GalleryLayout.siteDesigner(0, 0, 0).getZ() - 1, () -> node.pos().toString());
        }
    }

    @Test
    void theRowOfFamiliesKeepsClearOfTheBigRide() {
        double far = GalleryLayout.ride(0, 0, 0).stream().mapToDouble(node -> node.pos().z()).max().orElseThrow();
        for (Family family : Family.values()) {
            for (TrackNode node : GalleryLayout.family(family, 0, 0, 0)) {
                assertTrue(node.pos().z() > far + 5, () -> family + " " + node.pos());
            }
        }
    }

    @Test
    void theRideFollowsThePlayer() {
        assertEquals(10.0, GalleryLayout.ride(10, 0, 0).get(0).pos().x() - GalleryLayout.ride(0, 0, 0).get(0).pos().x());
    }
}
