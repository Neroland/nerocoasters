package za.co.neroland.nerocoasters.track;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;

import org.junit.jupiter.api.Test;

class TrackShapeTest {

    @Test
    void needsTwoNodesAndThreeForACircuit() {
        TrackNode a = TrackNode.free(Vec.ZERO, Section.TRACK);
        TrackNode b = TrackNode.free(new Vec(9, 0, 0), Section.TRACK);
        assertNull(TrackShape.of(List.of(a), false));
        assertNull(TrackShape.of(List.of(a, b), true));
        assertEquals(9, TrackShape.of(List.of(a, b), false).length(), 1.0E-6);
    }

    @Test
    void passesCloseToEveryNodeWithEvenSamples() {
        for (List<TrackNode> nodes : List.of(TestTracks.familyRide(), TestTracks.loop())) {
            TrackPath path = TestTracks.path(nodes);
            for (int i = 0; i < nodes.size(); i++) {
                double off = path.position(path.nodeAt(i)).minus(nodes.get(i).pos()).length();
                assertTrue(off < 0.6, "node " + i + " is " + off + " blocks off the track");
            }
            for (int i = 1; i < path.size(); i++) {
                double gap = path.localOf(i).minus(path.localOf(i - 1)).length();
                assertTrue(gap > 0.8 * path.step() && gap < 1.02 * path.step(), "gap " + gap + " at sample " + i);
            }
        }
    }

    @Test
    void framesAreSquareAndNeverJump() {
        for (List<TrackNode> nodes : List.of(TestTracks.familyRide(), TestTracks.loop())) {
            TrackPath path = TestTracks.path(nodes);
            for (int i = 0; i < path.size(); i++) {
                int j = (i + 1) % path.size();
                assertEquals(1, path.directionOf(i).length(), 1.0E-4);
                assertEquals(1, path.upOf(i).length(), 1.0E-4);
                assertEquals(0, path.directionOf(i).dot(path.upOf(i)), 1.0E-4);
                assertTrue(path.directionOf(i).dot(path.directionOf(j)) > 0.99, "direction jumps at " + i);
                assertTrue(path.upOf(i).dot(path.upOf(j)) > 0.99, "lean jumps at " + i);
            }
        }
    }

    @Test
    void aLoopGoesUpsideDownWithoutTurningTheRider() {
        TrackPath path = TestTracks.path(TestTracks.loop());
        assertTrue(path.up(path.nodeAt(2)).y() < -0.95, "the top of the loop is upside down");
        assertTrue(path.up(path.nodeAt(4)).y() > 0.95);
        for (double s = path.nodeAt(0); s < path.nodeAt(4); s += 1) {
            assertEquals(-90, path.heading(s), 25, "heading at " + s);
        }
    }

    @Test
    void theHeadingCountsOnOverEveryLap() {
        TrackPath path = TestTracks.path(TestTracks.familyRide());
        double l = path.length();
        assertEquals(360, Math.abs(path.heading(l + 5) - path.heading(5)), 0.01);
        for (double s = 0; s < 2 * l; s += 0.25) {
            assertTrue(Math.abs(path.heading(s + 0.25) - path.heading(s)) < 8, "heading jumps at " + s);
        }
    }

    @Test
    void stationsAndLiftsAreStraight() {
        List<TrackNode> nodes = TestTracks.familyRide();
        TrackPath path = TestTracks.path(nodes);
        for (int i : new int[] {0, 2}) {
            Vec along = nodes.get(i + 1).pos().minus(nodes.get(i).pos()).unit();
            double from = path.nodeAt(i) + 5;
            double to = path.nodeAt(i + 1) - 5;
            for (double s = from; s < to; s += 1) {
                assertTrue(path.direction(s).dot(along) > 0.9995, "bent at " + s);
            }
        }
    }

    @Test
    void aChangeStaysNearItsNode() {
        List<TrackNode> nodes = TestTracks.familyRide();
        TrackPath before = TestTracks.path(nodes);
        nodes.set(8, TrackNode.free(nodes.get(8).pos().plus(new Vec(0, 3, 0)), Section.TRACK));
        TrackPath after = TestTracks.path(nodes);
        for (double s = 0; s < before.nodeAt(6) - 4; s += 1) {
            assertTrue(before.position(s).minus(after.position(s)).length() < 0.05, "moved at " + s);
        }
    }

    @Test
    void keepsItsPrecisionFarOut() {
        List<TrackNode> nodes = TestTracks.familyRide();
        Vec far = new Vec(29_000_000, 0, -29_000_000);
        TrackPath home = TestTracks.path(nodes);
        TrackPath out = TestTracks.path(nodes.stream()
                .map(n -> TrackNode.free(n.pos().plus(far), n.section())).toList());
        for (double s = 0; s < home.length(); s += 7) {
            assertTrue(home.position(s).plus(far).minus(out.position(s)).length() < 1.0E-3);
        }
    }

    @Test
    void leaningTurnsTheUpDirectionToTheRight() {
        TrackPath path = TestTracks.path(TestTracks.familyRide());
        float[] lean = new float[(int) Math.ceil(path.length())];
        java.util.Arrays.fill(lean, 30);
        TrackPath leaned = path.leaned(lean);
        Vec right = path.direction(8).cross(path.up(8));
        assertEquals(0.5, leaned.up(8).dot(right), 0.01);
    }
}
