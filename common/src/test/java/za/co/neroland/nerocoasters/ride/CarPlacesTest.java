package za.co.neroland.nerocoasters.ride;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;

import org.junit.jupiter.api.Test;

import za.co.neroland.nerocoasters.ride.Family.Seat;
import za.co.neroland.nerocoasters.track.TestTracks;
import za.co.neroland.nerocoasters.track.TrackPath;
import za.co.neroland.nerocoasters.track.Vec;

class CarPlacesTest {

    private static final TrackPath TRACK = TestTracks.path(TestTracks.familyRide());
    /** In the station, where the track runs towards +x. */
    private static final double STATION = 10;

    @Test
    void hipsAreWhereTheFamilySaysTheySit() {
        for (Family family : Family.values()) {
            CarPlaces places = CarPlaces.of(TRACK, family);
            Vec middle = TRACK.position(STATION);
            assertEquals(family.seats().size(), places.seats());
            for (int i = 0; i < places.seats(); i++) {
                Seat seat = family.seats().get(i);
                Vec hip = places.hip(STATION, i).minus(middle);
                assertEquals(seat.ahead(), hip.x(), 0.02, family + " " + i);
                assertEquals(seat.up(), hip.y(), 0.02, family + " " + i);
                // Left of somebody who looks towards +x is -z.
                assertEquals(-seat.aside(), hip.z(), 0.02, family + " " + i);
                assertEquals(seat.turn() == 0 ? 1 : -1, places.facing(STATION, i).x(), 0.01, family + " " + i);
            }
        }
    }

    @Test
    void theHeadingIsWhereTheSeatLooks() {
        for (Family family : Family.values()) {
            CarPlaces places = CarPlaces.of(TRACK, family);
            for (double s = 0; s < TRACK.length(); s += 5) {
                for (int i = 0; i < places.seats(); i++) {
                    Vec up = TRACK.up(s);
                    if (up.y() < 0.99) {
                        continue;
                    }
                    Vec facing = places.facing(s, i);
                    double yaw = Math.toDegrees(Math.atan2(-facing.x(), facing.z()));
                    assertEquals(0, Math.IEEEremainder(yaw - places.heading(s, i), 360), 3, family + " " + i + " at " + s);
                }
            }
        }
    }

    @Test
    void aTubTakesItsRidersRound() {
        CarPlaces places = CarPlaces.of(TRACK, Family.SPINNER);
        for (double s = 0; s < TRACK.length(); s += 2) {
            Vec middle = TRACK.position(s).plus(TRACK.up(s).times(0.62));
            assertEquals(0, places.hip(s, 0).plus(places.hip(s, 3)).times(0.5).minus(middle).length(), 0.01);
            // Whoever sits in the back looks away from whoever sits in front.
            assertEquals(-1, places.facing(s, 0).dot(places.facing(s, 2)), 1e-6);
            assertTrue(places.hip(s, 0).minus(middle).dot(places.facing(s, 0)) > 0.5);
        }
    }

    @Test
    void theBoxToClickHoldsEveryRider() {
        for (Family family : Family.values()) {
            CarPlaces places = CarPlaces.of(TRACK, family);
            for (double s = 0; s < TRACK.length(); s += 5) {
                Vec[] box = places.bounds(s);
                for (int i = 0; i < places.seats(); i++) {
                    Vec hip = places.hip(s, i);
                    assertTrue(box[0].x() < hip.x() && box[0].y() < hip.y() && box[0].z() < hip.z(), family + " at " + s);
                    assertTrue(box[1].x() > hip.x() && box[1].y() > hip.y() && box[1].z() > hip.z(), family + " at " + s);
                }
            }
            Vec[] box = places.bounds(STATION);
            double y = TRACK.position(STATION).y();
            // A player on a platform beside the train has it in front of them.
            assertTrue(box[1].y() - y > (family.hangs() ? -0.4 : 1.2), family.id());
            assertTrue(box[0].y() - y > (family.hangs() ? -2.6 : -0.5), family.id());
        }
    }

    @Test
    void ridersGetOffClearOfTheTrainOnTheirOwnSide() {
        for (Family family : Family.values()) {
            CarPlaces places = CarPlaces.of(TRACK, family);
            Vec middle = TRACK.position(STATION);
            for (int i = 0; i < places.seats(); i++) {
                List<Vec> exits = places.exits(STATION, i);
                Vec first = exits.get(0).minus(middle);
                double side = family.seats().get(i).aside() < 0 ? 1 : -1;
                assertTrue(first.z() * side > 0, family + " " + i + " gets off at " + first);
                for (Vec exit : exits) {
                    Vec at = exit.minus(middle);
                    boolean beside = Math.abs(at.z()) > Math.abs(family.seats().get(i).aside()) + 1.1;
                    assertTrue(beside || family.hangs(), family + " " + i + " gets off at " + at);
                }
                // The floor of a platform: beside the seats of a car on the track, under those of a hanging one.
                double floor = family.hangs() ? -2.9 : 0.5;
                assertTrue(exits.stream().limit(5).anyMatch(e -> Math.abs(e.minus(middle).y() - floor) <= 0.5), family.id());
            }
        }
    }
}
