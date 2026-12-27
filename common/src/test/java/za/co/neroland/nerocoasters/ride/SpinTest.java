package za.co.neroland.nerocoasters.ride;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.Test;

import za.co.neroland.nerocoasters.track.Section;
import za.co.neroland.nerocoasters.track.TestTracks;
import za.co.neroland.nerocoasters.track.TrackNode;
import za.co.neroland.nerocoasters.track.TrackPath;
import za.co.neroland.nerocoasters.track.TrackShape;
import za.co.neroland.nerocoasters.track.Vec;

class SpinTest {

    /** A flat round circuit without a station; the first node is in the middle of the turn. */
    private static TrackPath ring(double radius) {
        List<TrackNode> nodes = new ArrayList<>();
        for (int i = 0; i < 8; i++) {
            double a = i * Math.PI / 4;
            nodes.add(TrackNode.free(new Vec(radius * Math.cos(a), 0, radius * Math.sin(a)), Section.TRACK));
        }
        return TrackShape.of(nodes, true);
    }

    private static double steepest(Spin spin, TrackPath track) {
        double most = 0;
        for (double s = 0; s < track.length(); s += 0.25) {
            most = Math.max(most, Math.abs(spin.at(s + 0.25) - spin.at(s)) * 4);
        }
        return most;
    }

    @Test
    void onlyASpinnerTurns() {
        TrackPath track = TestTracks.path(TestTracks.familyRide());
        for (Family family : Family.values()) {
            if (!family.spins()) {
                assertSame(Spin.NONE, Spin.of(track, family));
            }
        }
        assertEquals(0, Spin.NONE.at(12));
    }

    @Test
    void aTubStandsStraightInTheStationAndTurnsOnTheWay() {
        TrackPath track = TestTracks.path(TestTracks.familyRide());
        Spin spin = Spin.of(track, Family.SPINNER);
        double most = 0;
        for (int i = 0; i < track.size(); i++) {
            double at = spin.at(i * track.step());
            if (track.sectionOf(i) == Section.STATION) {
                assertEquals(0, at, "in the station at " + i);
            }
            most = Math.max(most, Math.abs(at));
        }
        assertTrue(most > 60 && most <= Spin.MOST, "turned at most " + most);
        assertTrue(Math.abs(spin.at(track.length() - 0.5)) < 3, "straight before it comes in");
        assertTrue(steepest(spin, track) < 30, "degrees a block: " + steepest(spin, track));
    }

    @Test
    void everyLapIsTheSame() {
        TrackPath track = TestTracks.path(TestTracks.familyRide());
        Spin spin = Spin.of(track, Family.SPINNER);
        for (double s = 0; s < track.length(); s += 3.3) {
            assertEquals(spin.at(s), spin.at(s + 2 * track.length()), 1e-3);
            assertEquals(spin.at(s), Spin.of(track, Family.SPINNER).at(s));
        }
    }

    @Test
    void theSeamOfACircuitDoesNotShow() {
        for (double radius : new double[] {4, 8, 30}) {
            TrackPath track = ring(radius);
            Spin spin = Spin.of(track, Family.SPINNER);
            assertEquals(spin.at(track.length() - 1e-3), spin.at(1e-3), 0.1);
            assertTrue(Math.abs(spin.at(0)) > 20 && Math.abs(spin.at(0)) < Spin.MOST, "radius " + radius + ": " + spin.at(0));
            assertTrue(steepest(spin, track) < 6);
        }
    }

    @Test
    void aTubLagsBehindTheTrack() {
        TrackPath track = ring(10);
        // Clockwise from above, so to the right: the tub is left behind on the left.
        double right = track.heading(10) - track.heading(0);
        assertEquals(Math.signum(right), Math.signum(Spin.of(track, Family.SPINNER).at(5)));
    }
}
