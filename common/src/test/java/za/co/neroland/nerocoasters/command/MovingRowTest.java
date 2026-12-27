package za.co.neroland.nerocoasters.command;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.EnumSet;
import java.util.List;
import java.util.Set;

import org.junit.jupiter.api.Test;

import net.minecraft.core.BlockPos;

import za.co.neroland.nerocoasters.ride.Family;
import za.co.neroland.nerocoasters.ride.RideTrack;
import za.co.neroland.nerocoasters.ride.Traffic;
import za.co.neroland.nerocoasters.track.Mover;
import za.co.neroland.nerocoasters.track.Section;
import za.co.neroland.nerocoasters.track.TrackNode;
import za.co.neroland.nerocoasters.track.TrackPath;
import za.co.neroland.nerocoasters.track.Vec;

class MovingRowTest {

    @Test
    void theyShowEveryPieceThatMovesATrain() {
        Set<Section> shown = EnumSet.noneOf(Section.class);
        for (MovingRow row : MovingRow.values()) {
            row.ride(0, 0, 0).forEach(node -> shown.add(node.section()));
        }
        assertTrue(shown.containsAll(EnumSet.range(Section.CABLE, Section.SPUR)), shown::toString);
    }

    @Test
    void everyTrainGoesRoundAgainAndAgain() {
        for (MovingRow row : MovingRow.values()) {
            RideTrack ride = track(row);
            assertTrue(ride.longest() >= row.cars() && ride.mostTrains() >= row.trains(), row + " has too much on it");
            assertTrue(ride.weak().isEmpty(), row + " " + ride.weak());
            assertNotNull(ride.test(), row.id());
            assertTrue(ride.test().finished(), row + " " + ride.test());
            Family.Limits limits = row.family().limits();
            assertTrue(ride.test().mostSeat() < limits.mostSeat(), row + " " + ride.test().mostSeat());
            assertTrue(ride.test().leastSeat() > limits.leastSeat(), row + " " + ride.test().leastSeat());
            Traffic traffic = new Traffic(ride, row.trains(), 0);
            List<Double> from = traffic.trains().stream().map(train -> train.motion().distance).toList();
            assertEquals(row.trains(), from.size());
            for (int t = 0; t < 6000; t++) {
                traffic.tick(true, train -> false, train -> false);
                traffic.trains().stream().filter(train -> train.waited() > 40).toList().forEach(traffic::send);
            }
            for (int i = 0; i < from.size(); i++) {
                Traffic.Train train = traffic.trains().get(i);
                assertTrue(train.motion().distance - from.get(i) > 5 * ride.path().length(),
                        row + ": train " + i + " is " + train.state());
            }
        }
    }

    @Test
    void theyKeepToTheirGroundAndClearOfEachOther() {
        double last = 0;
        for (MovingRow row : MovingRow.values()) {
            Family.Room room = row.family().room();
            double most = 0;
            for (Vec at : everywhere(track(row).path())) {
                assertTrue(at.x() - room.beside() > last, row + " is too close at " + at);
                assertTrue(at.z() - room.beside() > -0.5 && at.z() + room.beside() < MovingRow.LONG, row + " leaves at " + at);
                assertTrue(at.y() - room.below() > 0, row + " touches the floor at " + at);
                most = Math.max(most, at.x() + room.beside());
            }
            last = most;
        }
        assertTrue(last < MovingRow.WIDE, "the row ends at " + last);
    }

    @Test
    void aMovingPieceHitsNoOtherTrack() {
        for (MovingRow row : MovingRow.values()) {
            TrackPath path = track(row).path();
            for (Mover mover : path.movers()) {
                for (double s = 0; s < path.length(); s += 0.25) {
                    double ahead = Math.min(path.onTrack(s - mover.to()), path.onTrack(mover.from() - s));
                    if (mover.holds(s) || ahead < 4) {
                        continue;
                    }
                    Vec other = path.position(s);
                    for (Vec at : swept(path, mover)) {
                        assertTrue(at.minus(other).length() > 2, row + ": " + mover.kind() + " hits the track at " + other);
                    }
                }
            }
        }
    }

    @Test
    void aRideIsKnownWhereverItStands() {
        for (MovingRow row : MovingRow.values()) {
            List<TrackNode> nodes = row.ride(-45, 70, 31);
            assertEquals(row, MovingRow.of(nodes));
            assertEquals(new BlockPos(-45, 70, 31), row.corner(nodes));
        }
        assertNull(MovingRow.of(GalleryLayout.ride(0, 0, 0)));
        assertNull(MovingRow.of(GalleryLayout.family(Family.STEEL, 0, 0, 0)));
    }

    private static RideTrack track(MovingRow row) {
        RideTrack ride = RideTrack.of(row.ride(0, 0, 0), true, row.family().forces(1, row.cars()));
        assertNotNull(ride, row.id());
        return ride;
    }

    /** Points all along the track, and wherever its moving pieces come. */
    private static List<Vec> everywhere(TrackPath path) {
        List<Vec> out = new ArrayList<>();
        for (double s = 0; s < path.length(); s += 0.25) {
            out.add(path.position(s));
        }
        path.movers().forEach(mover -> out.addAll(swept(path, mover)));
        return out;
    }

    private static List<Vec> swept(TrackPath path, Mover mover) {
        List<Vec> out = new ArrayList<>();
        for (double s = mover.from() + 0.1; s < mover.to(); s += 0.25) {
            for (double phase = mover.kind() == Section.TRANSFER ? -1 : 0; phase <= 1; phase += 0.125) {
                out.add(path.origin().plus(mover.place(path.position(s).minus(path.origin()), phase)));
            }
        }
        return out;
    }
}
