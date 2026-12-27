package za.co.neroland.nerocoasters.physics;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Arrays;
import java.util.List;

import org.junit.jupiter.api.Test;

import za.co.neroland.nerocoasters.ride.Family;
import za.co.neroland.nerocoasters.track.Section;
import za.co.neroland.nerocoasters.track.TestTracks;
import za.co.neroland.nerocoasters.track.TrackNode;
import za.co.neroland.nerocoasters.track.TrackPath;
import za.co.neroland.nerocoasters.track.TrackShape;

class RatingTest {

    private static final RideForces HOME = Family.STEEL.forces(1, 4);
    private final TrackPath flat = TestTracks.path(TestTracks.familyRide());
    private final TrackPath track = flat.leaned(TestRun.lean(flat, HOME, 14, null));

    @Test
    void aRideIsRatedFromItsRun() {
        TestRun run = TestRun.of(track, HOME, 14);
        Rating rating = Rating.of(track, run, 5);
        assertTrue(rating.excitement() > 2 && rating.excitement() < 9, rating.toString());
        assertTrue(rating.intensity() > 1 && rating.intensity() < 10, rating.toString());
        assertTrue(rating.nausea() >= 0 && rating.nausea() < 5, rating.toString());
        assertEquals(5 * 0.16, rating.excitement() - Rating.of(track, run, 0).excitement(), 1.0E-6);
        // Without the lean riders are thrown about.
        assertTrue(Rating.of(flat, TestRun.of(flat, HOME, 14), 5).excitement() < rating.excitement());
    }

    @Test
    void aRideWithoutARunHasNoRating() {
        TestRun stalled = new TestRun(false, 40, 9, 5, 2, 0, 1, 0, new float[0]);
        assertEquals(Rating.NONE, Rating.of(track, stalled, 5));
    }

    @Test
    void launchesDropsAndGoingBackwardsMakeItMoreExciting() {
        TestRun same = new TestRun(true, Double.NaN, 60, 20, 3, 0, 1, 2, new float[0]);
        for (List<TrackNode> nodes : List.of(TestTracks.spurRide(), TestTracks.dropRide())) {
            List<TrackNode> plain = nodes.stream()
                    .map(node -> node.section() == Section.LAUNCH || node.section() == Section.DROP
                            ? node.withSection(Section.TRACK) : node)
                    .toList();
            assertTrue(excitement(nodes, same) > excitement(plain, same) + 0.2);
        }
    }

    private static double excitement(List<TrackNode> nodes, TestRun run) {
        TrackPath path = TestTracks.path(nodes);
        float[] speeds = new float[path.size()];
        Arrays.fill(speeds, 10);
        return Rating.of(path, new TestRun(true, Double.NaN, run.seconds(), run.topSpeed(), run.mostSeat(), run.leastSeat(),
                run.mostSide(), run.airtime(), speeds), 5).excitement();
    }

    @Test
    void anOpenTrackIsRunToItsEnd() {
        List<TrackNode> nodes = TestTracks.familyRide();
        TrackPath open = TrackShape.of(nodes.subList(0, nodes.size() - 3), false);
        TestRun run = TestRun.of(open, HOME, 14);
        assertTrue(run.finished());
        float[] speeds = TestRun.reached(open, HOME, 14);
        assertEquals(open.size(), speeds.length);
        assertEquals(0, speeds[0]);
        assertTrue(speeds[speeds.length - 1] > 1);
        float[] lean = TestRun.lean(open, HOME, speeds, null);
        assertEquals((int) Math.ceil(open.length()), lean.length);
    }
}
