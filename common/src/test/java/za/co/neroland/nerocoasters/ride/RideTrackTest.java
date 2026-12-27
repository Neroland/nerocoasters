package za.co.neroland.nerocoasters.ride;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;

import org.junit.jupiter.api.Test;

import za.co.neroland.nerocoasters.physics.RideForces;
import za.co.neroland.nerocoasters.track.Section;
import za.co.neroland.nerocoasters.track.TestTracks;
import za.co.neroland.nerocoasters.track.TrackNode;
import za.co.neroland.nerocoasters.track.TrackShape;

class RideTrackTest {

    private static final RideForces TRAIN = Family.STEEL.forces(1, 3);

    @Test
    void aTrainStopsInTheMiddleOfItsStation() {
        RideTrack track = RideTrack.of(TestTracks.familyRide(), true, TRAIN);
        assertEquals(1, track.stops().length);
        double middle = track.stops()[0] - TRAIN.reach() / 2;
        assertEquals(10, middle, 1, "the station runs from node 0 for 20 blocks");
        assertEquals(Section.STATION, track.path().sectionAt(track.stops()[0]));
    }

    @Test
    void theNextStopIsAlwaysAheadAndCountsLaps() {
        RideTrack track = RideTrack.of(TestTracks.familyRide(), true, TRAIN);
        double stop = track.stops()[0];
        double lap = track.path().length();
        assertEquals(stop, track.nextStop(0), 1e-6);
        assertEquals(stop + lap, track.nextStop(stop), 1e-6, "a train that stands in the station goes all the way round");
        assertEquals(stop + 3 * lap, track.nextStop(stop + 2 * lap + 5), 1e-6);
    }

    @Test
    void anOpenTrackHasNoStopAndNoTestRun() {
        RideTrack track = RideTrack.of(TestTracks.familyRide(), false, TRAIN);
        assertEquals(0, track.stops().length);
        assertNull(track.test());
        assertNull(RideTrack.of(TestTracks.familyRide().subList(0, 1), false, TRAIN));
    }

    @Test
    void aNodeKeepsTheLeanItWasGiven() {
        List<TrackNode> nodes = new java.util.ArrayList<>(TestTracks.familyRide());
        nodes.set(8, nodes.get(8).withLean(true, 30));
        RideTrack track = RideTrack.of(nodes, true, TRAIN);
        double at = track.path().nodeAt(8);
        double up = track.path().up(at).y();
        assertEquals(Math.cos(Math.toRadians(30)), up, 0.03);
    }

    @Test
    void whatIsSentGivesTheClientTheSameTrack() {
        RideTrack track = RideTrack.of(TestTracks.familyRide(), true, TRAIN);
        var again = TrackShape.of(TestTracks.familyRide(), true).leaned(RideTrack.degrees(track.lean()));
        for (double s = 0; s < track.path().length(); s += 7) {
            assertTrue(Math.abs(again.up(s).y() - track.path().up(s).y()) < 1e-9);
        }
    }
}
