package za.co.neroland.nerocoasters.map;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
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

class TrackLineTest {

    /** How far {@code at} is from the line, seen from above. */
    private static double off(List<int[]> lines, Vec at) {
        double best = Double.MAX_VALUE;
        for (int[] l : lines) {
            for (int i = 0; i + 3 < l.length; i += 2) {
                double x = l[i + 2] - l[i];
                double z = l[i + 3] - l[i + 1];
                double t = ((at.x() - 0.5 - l[i]) * x + (at.z() - 0.5 - l[i + 1]) * z) / (x * x + z * z);
                t = Math.max(0, Math.min(1, t));
                best = Math.min(best, Math.hypot(at.x() - 0.5 - l[i] - t * x, at.z() - 0.5 - l[i + 1] - t * z));
            }
        }
        return best;
    }

    private static int points(List<int[]> lines) {
        return lines.stream().mapToInt(l -> l.length / 2).sum();
    }

    @Test
    void aRingIsFollowedWithFewPoints() {
        TrackPath path = TrackShape.of(TestTracks.familyRide(), true);
        List<int[]> lines = TrackLine.of(path);
        assertEquals(1, lines.size());
        int[] line = lines.get(0);
        assertEquals(line[0], line[line.length - 2], "it ends where it starts");
        assertEquals(line[1], line[line.length - 1]);
        assertTrue(points(lines) < path.length() / 2, points(lines) + " points for " + path.length() + " blocks");
        for (int i = 0; i < path.size(); i++) {
            Vec at = path.origin().plus(path.localOf(i));
            assertTrue(off(lines, at) < 2, "off by " + off(lines, at) + " at sample " + i);
        }
    }

    @Test
    void aGapIsNotBridged() {
        TrackPath path = TrackShape.of(TestTracks.turntableRide(), true);
        List<int[]> lines = TrackLine.of(path);
        assertEquals(1, path.seams().length);
        assertEquals(2, lines.size());
        Vec in = path.position(path.seams()[0] - 0.5);
        Vec out = path.position(path.seams()[0] + 0.5);
        assertTrue(off(lines, in) < 2 && off(lines, out) < 2);
        assertTrue(off(lines, new Vec((in.x() + out.x()) / 2, 0, (in.z() + out.z()) / 2)) > 3, "a line over the table");
    }

    @Test
    void aWildTrackKeepsToTheLimit() {
        List<TrackNode> nodes = new ArrayList<>();
        for (int i = 0; i < 2000; i++) {
            nodes.add(TrackNode.free(new Vec(i * 3, 70, i % 2 * 12), Section.TRACK));
        }
        List<int[]> lines = TrackLine.of(nodes, false);
        assertTrue(points(lines) <= TrackLine.MOST_POINTS && !lines.isEmpty());
    }

    @Test
    void nothingToDrawIsNoLine() {
        assertTrue(TrackLine.of(List.of(), true).isEmpty());
        assertTrue(TrackLine.of(TestTracks.familyRide().subList(0, 1), false).isEmpty());
    }

    @Test
    void piecesJoinUp() {
        int[] line = new int[2 * 10];
        for (int i = 0; i < line.length; i++) {
            line[i] = i;
        }
        List<int[]> pieces = TrackLine.pieces(line, 4);
        assertEquals(3, pieces.size());
        assertArrayEquals(new int[] {0, 1, 2, 3, 4, 5, 6, 7}, pieces.get(0));
        assertArrayEquals(new int[] {6, 7, 8, 9, 10, 11, 12, 13}, pieces.get(1));
        assertArrayEquals(new int[] {12, 13, 14, 15, 16, 17, 18, 19}, pieces.get(2));
    }
}
