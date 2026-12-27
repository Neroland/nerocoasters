package za.co.neroland.nerocoasters.demo;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

import org.junit.jupiter.api.Test;

import za.co.neroland.nerocoasters.command.FamilyRow;
import za.co.neroland.nerocoasters.command.MovingRow;
import za.co.neroland.nerocoasters.design.Supports;
import za.co.neroland.nerocoasters.flat.Flat;
import za.co.neroland.nerocoasters.ride.Family;
import za.co.neroland.nerocoasters.ride.RideTrack;
import za.co.neroland.nerocoasters.track.Cell;
import za.co.neroland.nerocoasters.track.TrackNode;
import za.co.neroland.nerocoasters.track.TrackPath;
import za.co.neroland.nerocoasters.track.Vec;

class DemoLayoutTest {

    /** The flat ground of the plot. */
    private record Lawn() implements Supports.Ground {

        @Override
        public boolean solid(Cell cell) {
            return cell.y() < 1;
        }

        @Override
        public boolean open(Cell cell) {
            return cell.y() >= 1;
        }

        @Override
        public int floor() {
            return -64;
        }
    }

    /** Visitors walk along the middle of the plot. */
    private static final double PATH_ENDS = DemoLayout.SIZE_Z / 2.0 + 2;

    @Test
    void theRideComesBackAndStaysOnItsPlot() {
        RideTrack track = RideTrack.of(DemoLayout.ride(0, 0, 0), true, Family.STEEL.forces(1, DemoLayout.CARS));
        assertNotNull(track);
        assertTrue(track.longest() >= DemoLayout.CARS, "the train fits the station");
        assertNotNull(track.test());
        assertTrue(track.test().finished(), track.test()::toString);
        assertTrue(track.test().mostSeat() < 5.5, track.test()::toString);
        assertTrue(track.test().leastSeat() > -1.5, track.test()::toString);
        TrackPath path = track.path();
        for (double s = 0; s < path.length(); s += 0.5) {
            Vec at = path.position(s);
            assertTrue(at.x() > 1.5 && at.x() < DemoLayout.SIZE_X - 1.5 && at.y() > 1
                    && at.z() > 1.5 && at.z() < DemoLayout.SIZE_Z - 1.5, at::toString);
            assertTrue(at.z() - 1.6 > PATH_ENDS, "the path is free at " + at);
        }
    }

    @Test
    void theRowOfFamiliesStaysNorthOfThePath() {
        assertTrue(Family.values().length * FamilyRow.LANE <= DemoLayout.SIZE_X);
        for (Family family : Family.values()) {
            for (TrackNode node : DemoLayout.family(family, 0, 0, 0)) {
                assertTrue(node.pos().z() + family.room().beside() < DemoLayout.SIZE_Z / 2.0 - 2, () -> family + " " + node.pos());
                assertTrue(node.pos().x() > 1.5 && node.pos().x() < DemoLayout.SIZE_X - 1.5, () -> family + " " + node.pos());
            }
        }
    }

    @Test
    void theRidesWithMovingTrackStaySouthOfTheBigOne() {
        assertTrue(MovingRow.WIDE <= DemoLayout.SIZE_X && DemoLayout.MOVING_Z + MovingRow.LONG <= DemoLayout.SIZE_Z);
        TrackPath big = path(DemoLayout.ride(0, 0, 0), Family.STEEL, DemoLayout.CARS);
        for (MovingRow row : MovingRow.values()) {
            TrackPath path = path(DemoLayout.moving(row, 0, 0, 0), row.family(), row.cars());
            for (double s = 0; s < path.length(); s += 0.5) {
                Vec at = path.position(s);
                assertTrue(at.y() - row.family().room().below() > 1, () -> row + " " + at);
                for (double t = 0; t < big.length(); t += 0.5) {
                    Vec other = big.position(t);
                    assertTrue(at.minus(other).length() > 3.5, () -> row + " is too close to the big ride at " + at);
                }
            }
        }
    }

    @Test
    void theFlatRidesStandInTheBendOfTheBigOne() {
        TrackPath big = path(DemoLayout.ride(0, 0, 0), Family.STEEL, DemoLayout.CARS);
        Set<Cell> supports = new HashSet<>();
        Supports.under(big, Family.STEEL, cell -> false, new Lawn()).forEach(post -> supports.addAll(post.cells()));
        assertFalse(supports.isEmpty());
        Set<Cell> taken = new HashSet<>();
        for (Flat flat : DemoLayout.flats(0, 0, 0)) {
            Set<Cell> cells = new HashSet<>(flat.swept());
            cells.addAll(flat.frame());
            for (Cell cell : cells) {
                assertTrue(taken.add(cell), () -> flat.kind() + " shares " + cell);
                assertFalse(supports.contains(cell), () -> flat.kind() + " stands in a support at " + cell);
                assertTrue(cell.z() > PATH_ENDS && cell.z() < DemoLayout.MOVING_Z, () -> flat.kind() + " " + cell);
                for (double s = 0; s < big.length(); s += 0.5) {
                    Vec at = big.position(s);
                    assertTrue(at.minus(cell.middle()).length() > 3, () -> flat.kind() + " is too close to the track at " + at);
                }
            }
        }
    }

    private static TrackPath path(List<TrackNode> nodes, Family family, int cars) {
        RideTrack track = RideTrack.of(nodes, true, family.forces(1, cars));
        assertNotNull(track);
        return track.path();
    }
}
