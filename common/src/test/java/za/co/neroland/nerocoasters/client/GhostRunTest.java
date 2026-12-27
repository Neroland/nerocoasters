package za.co.neroland.nerocoasters.client;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;

import org.junit.jupiter.api.Test;

import za.co.neroland.nerocoasters.physics.RideForces;
import za.co.neroland.nerocoasters.ride.Family;
import za.co.neroland.nerocoasters.track.TestTracks;
import za.co.neroland.nerocoasters.track.TrackNode;
import za.co.neroland.nerocoasters.track.TrackPath;
import za.co.neroland.nerocoasters.track.Vec;

/** The ghost train goes all the way round without a jump, whatever is on the track. */
class GhostRunTest {

    private static final RideForces FORCES = Family.STEEL.forces(1, 4);

    /** Sends one round and gives the furthest any piece of moving track went. */
    private static double round(List<TrackNode> nodes) {
        TrackPath path = TestTracks.path(nodes);
        GhostRun run = new GhostRun(path, FORCES);
        double start = run.distance();
        double moved = 0;
        while (!run.over()) {
            run.tick();
            for (int i = 0; i < path.movers().size(); i++) {
                moved = Math.max(moved, run.phase(i, 1));
            }
            for (int car = 0; car < run.cars(); car++) {
                Vec from = run.position(run.car(car, 0), 0);
                Vec to = run.position(run.car(car, 1), 1);
                assertTrue(from.minus(to).length() < 2.5, "car " + car + " jumps from " + from + " to " + to);
            }
        }
        assertTrue(run.distance() >= start + path.length(), "stopped at " + run.distance() + " of " + path.length());
        return moved;
    }

    @Test
    void aPlainRideIsRiddenOnce() {
        assertEquals(0, round(TestTracks.familyRide()));
    }

    @Test
    void piecesThatMoveTakeItAlong() {
        assertEquals(1, round(TestTracks.dropRide()), 1.0E-6);
        assertEquals(1, round(TestTracks.turntableRide()), 1.0E-6);
    }

    @Test
    void itTurnsBackInASpur() {
        round(TestTracks.spurRide());
    }

    @Test
    void aTransferTrackLetsItPass() {
        assertEquals(0, round(TestTracks.transferRide()));
    }
}
