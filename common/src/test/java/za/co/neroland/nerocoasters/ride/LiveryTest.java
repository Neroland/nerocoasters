package za.co.neroland.nerocoasters.ride;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class LiveryTest {

    @Test
    void comesBackFromItsNumber() {
        for (Family family : Family.values()) {
            Livery livery = new Livery(family, 3, 0, 16);
            assertEquals(livery, Livery.unpacked(livery.packed()));
        }
        assertEquals(Livery.PLAIN, Livery.unpacked(0));
        assertEquals(Livery.of(Family.STEEL), Livery.unpacked(0xFFFFFFFF), "a number from a newer version");
    }

    @Test
    void paintsOneCoatAtATime() {
        Livery red = Livery.PLAIN.painted(Livery.Coat.CARS, 15);
        assertEquals(new Livery(Family.STEEL, 0, 0, 15), red);
        assertEquals(15, red.with(Family.MAG).paint(Livery.Coat.CARS));
        assertEquals(0, red.painted(Livery.Coat.CARS, Livery.PAINTS).cars());
    }

    @Test
    void everyFamilyCanRun() {
        for (Family family : Family.values()) {
            assertEquals(family, Family.byNumber(family.ordinal()));
            assertTrue(family.seats().size() <= Family.MOST_SEATS && !family.seats().isEmpty(), family.id());
            assertTrue(family.mostCars() <= RideTrack.MOST_CARS, family.id());
            assertEquals(family.mostCars(), family.forces(1, 99).cars());
            assertEquals(family.material(), family.material().first().material());
        }
    }
}
