package za.co.neroland.nerocoasters.client;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

import za.co.neroland.nerocoasters.flat.Flat;
import za.co.neroland.nerocoasters.flat.FlatKind;
import za.co.neroland.nerocoasters.flat.FlatPlaces;
import za.co.neroland.nerocoasters.flat.FlatProgram;
import za.co.neroland.nerocoasters.physics.RideForces;
import za.co.neroland.nerocoasters.track.Cell;
import za.co.neroland.nerocoasters.track.Vec;

/** What a rider sees of a ride without a track: from outside, and on the panel. */
class FlatViewTest {

    private static FlatPlaces places(FlatKind kind, int size, int cabin) {
        return new FlatPlaces(new FlatProgram(new Flat(kind, size, new Cell(0, 64, 0), 0), 1, 0), cabin);
    }

    private static Vec camera(FlatPlaces places, double t, int seat) {
        FlatKind kind = places.program().flat().kind();
        ChaseCamera.Round round = ChaseCamera.round(kind);
        Vec eyes = places.hip(t, seat).plus(Vec.UP);
        return ChaseCamera.outside(eyes, places.heading(t, seat) + round.turn(), round.above(), round.away());
    }

    @Test
    void theViewFromOutsideIsAboveAndNeverInAMast() {
        for (FlatKind kind : FlatKind.values()) {
            for (int size = 0; size < FlatKind.SIZES; size++) {
                FlatPlaces places = places(kind, size, 0);
                Vec middle = places.program().flat().middle();
                for (double t = 0; t < places.program().seconds(); t += 0.7) {
                    for (int seat = 0; seat < places.seats(); seat++) {
                        Vec at = camera(places, t, seat);
                        Vec eyes = places.hip(t, seat).plus(Vec.UP);
                        assertEquals(ChaseCamera.round(kind).away(), at.minus(eyes).length(), 1.0E-6);
                        assertTrue(at.y() > eyes.y());
                        if (kind == FlatKind.DROP_TOWER || kind == FlatKind.STAR_FLYER) {
                            assertTrue(Math.hypot(at.x() - middle.x(), at.z() - middle.z()) > 2.5, kind + " at " + t);
                        }
                    }
                }
            }
        }
    }

    @Test
    void aRideThatStandsShowsOnesOwnWeight() {
        for (FlatKind kind : FlatKind.values()) {
            RideNumbers numbers = new RideNumbers();
            numbers.tick(places(kind, 0, 0), 5, 0, 0, RideForces.EARTH);
            assertEquals(1, numbers.force(), 0.02, kind + "");
            assertEquals(0, numbers.speed(), 1.0E-9);
        }
    }

    @Test
    void theFireworksStandClearOfTheRide() {
        Flat flat = new Flat(FlatKind.DROP_TOWER, 1, new Cell(0, 64, 0), 0);
        for (int i = 0; i < 20; i++) {
            Vec at = Fireworks.around(flat, i, 0.5).minus(flat.middle());
            assertTrue(at.y() >= flat.height() * 0.3 && at.y() < flat.height() + 8);
            assertTrue(i % 3 == 0 ? at.y() >= flat.height() : Math.hypot(at.x(), at.z()) > flat.reach() + 2);
        }
    }
}
