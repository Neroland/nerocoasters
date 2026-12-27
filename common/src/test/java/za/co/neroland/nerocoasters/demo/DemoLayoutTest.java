package za.co.neroland.nerocoasters.demo;

import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

import za.co.neroland.nerocoasters.physics.RideForces;
import za.co.neroland.nerocoasters.ride.RideTrack;
import za.co.neroland.nerocoasters.track.TrackPath;
import za.co.neroland.nerocoasters.track.Vec;

class DemoLayoutTest {

    @Test
    void theRideComesBackAndStaysOnItsPlot() {
        RideTrack track = RideTrack.of(DemoLayout.ride(0, 0, 0), true, RideForces.steel(1, DemoLayout.CARS));
        assertNotNull(track);
        assertTrue(track.longest() >= DemoLayout.CARS, "the train fits the station");
        assertNotNull(track.test());
        assertTrue(track.test().finished(), track.test()::toString);
        assertTrue(track.test().mostSeat() < 5.5, track.test()::toString);
        assertTrue(track.test().leastSeat() > -1.5, track.test()::toString);
        TrackPath path = track.path();
        boolean over = false;
        for (double s = 0; s < path.length(); s += 0.5) {
            Vec at = path.position(s);
            assertTrue(at.x() > 1.5 && at.x() < DemoLayout.SIZE_X - 1.5 && at.y() > 1
                    && at.z() > 1.5 && at.z() < DemoLayout.SIZE_Z - 1.5, at::toString);
            boolean aisle = Math.abs(at.z() - DemoLayout.SIZE_Z / 2.0) < 2;
            assertTrue(!aisle || at.y() > 4.5, "visitors can walk under it at " + at);
            over |= aisle;
        }
        assertTrue(over);
    }
}
