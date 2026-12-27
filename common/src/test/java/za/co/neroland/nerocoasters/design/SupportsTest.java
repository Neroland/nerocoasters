package za.co.neroland.nerocoasters.design;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import org.junit.jupiter.api.Test;

import za.co.neroland.nerocoasters.ride.Family;
import za.co.neroland.nerocoasters.track.Cell;
import za.co.neroland.nerocoasters.track.Section;
import za.co.neroland.nerocoasters.track.Support;
import za.co.neroland.nerocoasters.track.TestTracks;
import za.co.neroland.nerocoasters.track.TrackCells;
import za.co.neroland.nerocoasters.track.TrackNode;
import za.co.neroland.nerocoasters.track.TrackPath;
import za.co.neroland.nerocoasters.track.Vec;

class SupportsTest {

    /** Flat land whose highest block is at {@code top}. */
    private record Flat(int top) implements Supports.Ground {

        @Override
        public boolean solid(Cell cell) {
            return cell.y() <= top;
        }

        @Override
        public boolean open(Cell cell) {
            return cell.y() > top;
        }

        @Override
        public int floor() {
            return -64;
        }
    }

    @Test
    void supportsStandOnTheGroundAndKeepClearOfTheTrack() {
        for (int index = 0; index < Presets.IDS.size(); index++) {
            RidePlan plan = Presets.of(index, new Vec(0.5, 65.5, 0.5), 0);
            TrackPath path = PlanReport.of(plan, 1).path();
            Set<Cell> track = new HashSet<>(TrackCells.of(path, List.of()));
            plan.nodes().forEach(n -> track.add(Cell.of(n.pos())));
            List<Support> supports = Supports.under(path, plan.livery().family(), track::contains, new Flat(63));
            assertTrue(supports.size() > path.length() / 20 && supports.size() < path.length() / 6,
                    Presets.IDS.get(index) + " has " + supports.size() + " for " + path.length());
            Set<Cell> used = new HashSet<>();
            for (Support support : supports) {
                assertEquals(64, support.bottom());
                assertFalse(support.cells().isEmpty());
                for (Cell cell : support.cells()) {
                    assertFalse(track.contains(cell), "a support goes through the track at " + cell);
                    assertTrue(used.add(cell), "two supports share " + cell);
                }
            }
        }
    }

    @Test
    void aFewAtATimeMakesTheSameSupports() {
        for (int index = 0; index < Presets.IDS.size(); index++) {
            RidePlan plan = Presets.of(index, new Vec(0.5, 65.5, 0.5), 0);
            Family family = plan.livery().family();
            TrackPath path = PlanReport.of(plan, 1).path();
            Set<Cell> track = new HashSet<>(TrackCells.of(path, List.of()));
            Supports.Placer placer = new Supports.Placer(path, family, Supports.trains(path, family), track::contains, new Flat(63));
            int ticks = 1;
            while (!placer.place(4)) {
                ticks++;
            }
            assertTrue(ticks > 3, "it was done in " + ticks);
            assertEquals(Supports.under(path, family, track::contains, new Flat(63)), placer.supports());
        }
    }

    @Test
    void aStationOnTheGroundNeedsNone() {
        TrackPath path = PlanReport.of(Elements.station(new Vec(0.5, 64.5, 0.5), 0, 18, 3), 1).path();
        assertTrue(Supports.under(path, Family.STEEL, c -> false, new Flat(63)).isEmpty());
        assertEquals(2, Supports.under(path, Family.STEEL, c -> false, new Flat(55)).size(), 1);
    }

    @Test
    void hangingTrackIsHeldFromBeside() {
        RidePlan plan = Presets.of(Presets.IDS.indexOf("night_talon"), new Vec(0.5, 68.5, 0.5), 0);
        TrackPath path = PlanReport.of(plan, 1).path();
        Set<Cell> room = new HashSet<>();
        Supports.room(path, Family.INVERTED).forEach(spot -> room.add(spot.cell()));
        assertTrue(room.size() > path.length(), "riders' legs need room");
        List<Support> supports = Supports.under(path, Family.INVERTED, c -> false, new Flat(63));
        assertTrue(supports.size() > path.length() / 20, supports.size() + " for " + path.length());
        for (Support support : supports) {
            assertTrue(support.reaches());
            double aside = Math.hypot(support.toX() - support.x(), support.toZ() - support.z());
            assertTrue(aside > 1.5 && aside <= Supports.REACH + 0.75, "reaches " + aside);
            support.cells().forEach(cell -> assertFalse(room.contains(cell), "a post stands in the riders' way at " + cell));
        }
        assertTrue(Supports.room(path, Family.STEEL).isEmpty());
    }

    @Test
    void supportsStepAsideAndNeverHang() {
        TrackPath path = PlanReport.of(Elements.station(new Vec(0.5, 80.5, 0.5), 0, 40, 3), 1).path();
        List<Support> free = Supports.under(path, Family.STEEL, c -> false, new Flat(63));
        int z = (int) Math.floor(free.get(1).z());
        List<Support> moved = Supports.under(path, Family.STEEL, c -> c.z() == z && c.y() == 70, new Flat(63));
        assertEquals(free.size(), moved.size(), 1);
        assertTrue(moved.stream().noneMatch(s -> Math.floor(s.z()) == z));
        assertTrue(Supports.under(path, Family.STEEL, c -> false, new Flat(-64)).isEmpty(), "too far down");
        assertTrue(Supports.under(path, Family.STEEL, c -> c.y() == 70, new Flat(63)).isEmpty(), "nothing clear");
    }

    @Test
    void supportsStandClearOfTrackThatMoves() {
        for (List<TrackNode> nodes : List.of(TestTracks.dropRide(), TestTracks.turntableRide(), TestTracks.transferRide())) {
            TrackPath path = TestTracks.path(nodes);
            Set<Cell> swept = TrackCells.swept(path);
            assertTrue(swept.size() > TrackCells.of(path, List.of()).size() / 20, "nothing moves");
            assertEquals(Set.of(), new HashSet<>(Supports.crossed(path)), "the track is in its own way");
            Set<Cell> track = new HashSet<>(TrackCells.of(path, List.of()));
            for (Family family : Family.values()) {
                List<Support> supports = Supports.under(path, family, track::contains, new Flat(-10));
                assertFalse(supports.isEmpty());
                for (Support support : supports) {
                    for (Cell cell : support.cells()) {
                        assertFalse(swept.contains(cell), family.id() + " has a support in the way at " + cell);
                    }
                }
            }
        }
    }

    @Test
    void aTurntableHitsTrackBesideIt() {
        List<TrackNode> nodes = new ArrayList<>(TestTracks.turntableRide());
        TrackPath path = TestTracks.path(nodes);
        Cell middle = Cell.of(path.origin().plus(path.localOf(path.index(path.movers().get(0).from()))));
        assertFalse(TrackCells.swept(path).isEmpty());
        // The way home comes back past the table, close to its middle line.
        nodes.add(6, TrackNode.free(new Vec(middle.x() + 8.5, middle.y() + 0.5, middle.z() + 4.5), Section.TRACK));
        assertFalse(Supports.crossed(TestTracks.path(nodes)).isEmpty());
    }
}
