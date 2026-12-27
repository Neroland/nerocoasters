package za.co.neroland.nerocoasters.demo;

import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

import za.co.neroland.nerocoasters.command.FamilyRow;
import za.co.neroland.nerocoasters.ride.Family;
import za.co.neroland.nerocoasters.ride.RideTrack;
import za.co.neroland.nerocoasters.track.TrackNode;
import za.co.neroland.nerocoasters.track.TrackPath;
import za.co.neroland.nerocoasters.track.Vec;

class DemoLayoutTest {

    /** Visitors walk along the middle of the plot. */
    private static final double PATH_ENDS = DemoLayout.SIZE_Z / 2.0 + 2;

    @Test
    void theRideComesBackAndStaysOnItsPlot() {
        RideTrack track = RideTrack.of(DemoLayout.ride(0, 0, 0), true, Family.STEEL.forces(1, DemoLayout.CARS));
        assertNotNull(track);
        assertTrue(track.longest() >= DemoLayout.CARS, "the train fits the station");
        assertNotNull(track.test());
        assertTrue(track.test().finished(), track.test()::toString);
        assertTrue(track.test().mostSeat() < 5.5, track.test()::toString);
        assertTrue(track.test().leastSeat() > -1.5, track.test()::toString);
        TrackPath path = track.path();
        for (double s = 0; s < path.length(); s += 0.5) {
            Vec at = path.position(s);
            assertTrue(at.x() > 1.5 && at.x() < DemoLayout.SIZE_X - 1.5 && at.y() > 1
                    && at.z() > 1.5 && at.z() < DemoLayout.SIZE_Z - 1.5, at::toString);
            assertTrue(at.z() - 1.6 > PATH_ENDS, "the path is free at " + at);
        }
    }

    @Test
    void theRowOfFamiliesStaysNorthOfThePath() {
        assertTrue(Family.values().length * FamilyRow.LANE <= DemoLayout.SIZE_X);
        for (Family family : Family.values()) {
            for (TrackNode node : DemoLayout.family(family, 0, 0, 0)) {
                assertTrue(node.pos().z() + family.room().beside() < DemoLayout.SIZE_Z / 2.0 - 2, () -> family + " " + node.pos());
                assertTrue(node.pos().x() > 1.5 && node.pos().x() < DemoLayout.SIZE_X - 1.5, () -> family + " " + node.pos());
            }
        }
    }
}
