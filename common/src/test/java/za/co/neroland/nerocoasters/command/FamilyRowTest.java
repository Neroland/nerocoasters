package za.co.neroland.nerocoasters.command;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

import za.co.neroland.nerocoasters.ride.Family;
import za.co.neroland.nerocoasters.ride.RideTrack;
import za.co.neroland.nerocoasters.track.Vec;

class FamilyRowTest {

    @Test
    void everyFamilyComesRoundWithinItsLimits() {
        for (Family family : Family.values()) {
            RideTrack track = RideTrack.of(FamilyRow.ride(family, 0, 0, 0), true, family.forces(1, FamilyRow.CARS));
            assertNotNull(track, family.id());
            assertTrue(track.longest() >= FamilyRow.CARS, family + ": the train fits the station");
            assertNotNull(track.test(), family.id());
            assertTrue(track.test().finished(), family + " " + track.test());
            assertTrue(track.test().mostSeat() < family.limits().mostSeat(), family + " " + track.test().mostSeat());
            assertTrue(track.test().leastSeat() > family.limits().leastSeat(), family + " " + track.test().leastSeat());
        }
    }

    @Test
    void everyRideKeepsClearOfTheNextAndOfTheFloor() {
        double wide = Family.values().length * FamilyRow.LANE;
        double last = -1;
        for (Family family : Family.values()) {
            RideTrack track = RideTrack.of(FamilyRow.ride(family, 0, 0, 0), true, family.forces(1, FamilyRow.CARS));
            assertNotNull(track, family.id());
            Family.Room room = family.room();
            double most = 0;
            for (double s = 0; s < track.path().length(); s += 0.25) {
                Vec at = track.path().position(s);
                assertTrue(at.x() - room.beside() > Math.max(last, -1), family + " is too close at " + at);
                assertTrue(at.z() > 1.5 && at.z() < FamilyRow.LONG - 1.5, family + " leaves its lane at " + at);
                assertTrue(at.y() - room.below() > 0, family + " touches the floor at " + at);
                most = Math.max(most, at.x() + room.beside());
            }
            last = most;
        }
        assertTrue(last < wide, "the row ends at " + last);
    }

    @Test
    void aRowRideIsKnownWhereverItStands() {
        for (Family family : Family.values()) {
            assertTrue(FamilyRow.holds(family, FamilyRow.ride(family, -45, 70, 31)), family.id());
            assertFalse(FamilyRow.holds(family, GalleryLayout.ride(0, 0, 0)), family.id());
        }
    }
}
