package za.co.neroland.nerocoasters.track;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

import org.junit.jupiter.api.Test;

class TrackChainTest {

    @Test
    void turningATrackRoundTwiceChangesNothing() {
        List<TrackNode> nodes = TestTracks.familyRide();
        assertEquals(nodes, TrackChain.reversed(TrackChain.reversed(nodes, true), true));
        List<TrackNode> loop = TestTracks.loop();
        List<TrackNode> twice = TrackChain.reversed(TrackChain.reversed(loop, true), true);
        for (int i = 0; i < loop.size(); i++) {
            assertEquals(0, loop.get(i).direction().minus(twice.get(i).direction()).length(), 1e-5);
        }
    }

    @Test
    void takingANodeOutOfACircuitLeavesOneTrack() {
        List<TrackNode> nodes = TestTracks.familyRide();
        List<List<TrackNode>> left = TrackChain.without(nodes, true, 4);
        assertEquals(1, left.size());
        assertEquals(nodes.size() - 1, left.get(0).size());
        assertEquals(nodes.get(5), left.get(0).get(0));
    }

    @Test
    void takingANodeOutOfTheMiddleLeavesTwo() {
        List<TrackNode> nodes = TestTracks.familyRide();
        List<List<TrackNode>> left = TrackChain.without(nodes, false, 4);
        assertEquals(2, left.size());
        assertEquals(4, left.get(0).size());
        assertEquals(nodes.size() - 5, left.get(1).size());
    }

    @Test
    void degreesWrap() {
        assertEquals(-180, TrackChain.wrap(180));
        assertEquals(179, TrackChain.wrap(-181));
        assertEquals(10, TrackChain.wrap(370));
    }

    @Test
    void theTracksBlocksReachFromNodeToNodeWithoutTheNodes() {
        List<TrackNode> nodes = TestTracks.familyRide();
        Set<Cell> cells = TrackCells.of(TrackShape.of(nodes, true), nodes);
        Set<Cell> all = new HashSet<>(cells);
        for (TrackNode node : nodes) {
            Cell at = new Cell((int) Math.floor(node.pos().x()), (int) Math.floor(node.pos().y()),
                    (int) Math.floor(node.pos().z()));
            assertFalse(cells.contains(at));
            all.add(at);
        }
        for (Cell c : cells) {
            int beside = 0;
            for (int dx = -1; dx <= 1; dx++) {
                for (int dy = -1; dy <= 1; dy++) {
                    for (int dz = -1; dz <= 1; dz++) {
                        beside += all.contains(new Cell(c.x() + dx, c.y() + dy, c.z() + dz)) ? 1 : 0;
                    }
                }
            }
            assertTrue(beside >= 3, "a gap beside " + c);
        }
    }
}
