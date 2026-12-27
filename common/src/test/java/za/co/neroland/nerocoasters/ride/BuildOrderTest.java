package za.co.neroland.nerocoasters.ride;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import org.junit.jupiter.api.Test;

import za.co.neroland.nerocoasters.ride.BuildOrder.Step;
import za.co.neroland.nerocoasters.track.Cell;
import za.co.neroland.nerocoasters.track.Section;
import za.co.neroland.nerocoasters.track.Support;
import za.co.neroland.nerocoasters.track.TrackNode;
import za.co.neroland.nerocoasters.track.Vec;

class BuildOrderTest {

    /** A round whose station is its third node; one node is off the middle of its block. */
    private static final List<TrackNode> ROUND = List.of(
            node(14, 12, 12, Section.TRACK), node(0, 12, 12, Section.TRACK), node(0, 10, 0, Section.STATION),
            node(14, 10, 0, Section.TRACK), node(20.3, 10.4, 6, Section.TRACK));

    private static TrackNode node(double x, double y, double z, Section section) {
        return TrackNode.free(new Vec(x + 0.5, y + 0.5, z + 0.5), section);
    }

    @Test
    void everyBlockOnceAndFromTheStation() {
        BuildOrder order = BuildOrder.of(ROUND, true, List.of());
        List<Cell> cells = order.steps().stream().map(Step::cell).toList();
        Set<Cell> wanted = new HashSet<>();
        RideStore.piecesOf(ROUND, true).forEach(pos -> wanted.add(Ride.cell(pos)));
        ROUND.forEach(n -> wanted.add(Cell.of(n.pos())));
        assertEquals(wanted, new HashSet<>(cells));
        assertEquals(wanted.size(), cells.size());
        assertEquals(new Cell(0, 10, 0), cells.get(0));
        assertTrue(order.closed());
        double last = 0;
        for (Step step : order.steps()) {
            assertTrue(step.at() >= last && step.at() <= order.length());
            last = step.at();
        }
    }

    @Test
    void aSupportComesBeforeItsTrack() {
        Support post = new Support(8.5, 0.5, 4, 10.5);
        List<Cell> cells = BuildOrder.of(ROUND, true, List.of(post)).steps().stream().map(Step::cell).toList();
        int track = cells.indexOf(new Cell(8, 10, 0));
        assertTrue(track > 0);
        for (int y = 4; y < 10; y++) {
            int at = cells.indexOf(new Cell(8, y, 0));
            assertTrue(at > cells.indexOf(new Cell(5, 10, 0)) && at < track, "support at " + y);
        }
    }

    @Test
    void trackWinsOverASupportInItsBlock() {
        Support post = new Support(8.5, 0.5, 9, 14);
        List<Cell> cells = new ArrayList<>(BuildOrder.of(ROUND, true, List.of(post)).steps().stream()
                .map(Step::cell).toList());
        assertEquals(cells.size(), new HashSet<>(cells).size());
    }

    @Test
    void aBlockThatHasToWaitIsLeftOut() {
        BuildOrder order = BuildOrder.of(ROUND, true, List.of());
        Cell first = order.steps().get(0).cell();
        assertEquals(order.steps().get(0), order.next(0, cell -> true));
        assertEquals(order.steps().get(1), order.next(0, cell -> !cell.equals(first)));
        assertEquals(null, order.next(1, first::equals));
    }

    @Test
    void aSingleNodeIsOneStep() {
        assertEquals(1, BuildOrder.of(List.of(ROUND.get(0)), false, List.of()).steps().size());
    }
}
