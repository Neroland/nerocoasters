package za.co.neroland.nerocoasters.command;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

import net.minecraft.core.BlockPos;

import org.junit.jupiter.api.Test;

import za.co.neroland.nerocoasters.flat.Flat;
import za.co.neroland.nerocoasters.flat.FlatKind;
import za.co.neroland.nerocoasters.ride.Ride;
import za.co.neroland.nerocoasters.track.Cell;

class FlatRowTest {

    @Test
    void theRidesFitSideBySide() {
        Set<Cell> taken = new HashSet<>();
        for (FlatKind kind : FlatKind.values()) {
            Flat flat = FlatRow.ride(kind, 0, 0, 0);
            Set<Cell> cells = new HashSet<>(flat.swept());
            cells.addAll(flat.frame());
            cells.add(flat.base());
            for (Cell cell : cells) {
                assertTrue(taken.add(cell), () -> kind + " shares " + cell);
                assertTrue(cell.x() >= 0 && cell.x() < FlatRow.WIDE && cell.z() >= 0 && cell.z() < FlatRow.LONG,
                        () -> kind + " leaves the row at " + cell);
            }
        }
    }

    @Test
    void theDeskAndTheSignStandFreeBesideTheirOwnRide() {
        for (FlatKind kind : FlatKind.values()) {
            Flat flat = FlatRow.ride(kind, 0, 0, 0);
            for (BlockPos pos : List.of(FlatRow.desk(flat), FlatRow.sign(flat))) {
                double own = pos.distSqr(Ride.pos(flat.base()));
                for (FlatKind other : FlatKind.values()) {
                    Flat near = FlatRow.ride(other, 0, 0, 0);
                    assertFalse(near.swept().contains(Ride.cell(pos)) || near.frame().contains(Ride.cell(pos)),
                            () -> other + " covers " + pos);
                    assertTrue(other == kind || pos.distSqr(Ride.pos(near.base())) > own, () -> pos + " is nearer to " + other);
                }
            }
        }
    }

    @Test
    void theRowStandsSouthOfTheMovingTrack() {
        assertTrue(GalleryLayout.flats(0, 0, 0).getZ() >= GalleryLayout.moving(0, 0, 0).getZ() + MovingRow.LONG);
    }
}
