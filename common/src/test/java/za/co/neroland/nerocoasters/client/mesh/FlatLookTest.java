package za.co.neroland.nerocoasters.client.mesh;

import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

import za.co.neroland.nerocoasters.flat.Flat;
import za.co.neroland.nerocoasters.flat.FlatKind;
import za.co.neroland.nerocoasters.ride.Livery;
import za.co.neroland.nerocoasters.track.Cell;

class FlatLookTest {

    private static final int MOST = 60_000;

    private static void sound(Mesh mesh, double reach, String what) {
        assertTrue(mesh.count() > 0 && mesh.count() % 4 == 0, what + " has " + mesh.count() + " vertices");
        assertTrue(mesh.reach() <= reach, what + " reaches " + mesh.reach() + ", not " + reach);
        for (int i = 0; i < mesh.count() * Mesh.FLOATS; i++) {
            assertTrue(Float.isFinite(mesh.floats()[i]), what);
        }
    }

    @Test
    void everyRideInEverySizeHasAWholeModel() {
        for (FlatKind kind : FlatKind.values()) {
            for (int size = 0; size < FlatKind.SIZES; size++) {
                Flat flat = new Flat(kind, size, new Cell(0, 64, 0), 0);
                FlatLook look = FlatLook.of(flat, Livery.of(Flat.FAMILY));
                assertSame(look, FlatLook.of(flat, Livery.of(Flat.FAMILY)));
                double most = flat.reach() + flat.height() + 8;
                for (boolean fine : new boolean[] {true, false}) {
                    String what = kind + " " + size + (fine ? " near" : " far");
                    sound(look.fixed().look(fine), most, what + " fixed");
                    sound(look.moving().look(fine), flat.reach() + 8, what + " moving");
                    assertTrue(look.moving().look(fine).count() < MOST, what);
                    for (int i = 0; i < FlatLook.GROUPS; i++) {
                        sound(look.bulbs(i).look(fine), most, what + " bulbs");
                    }
                    if (kind == FlatKind.CAROUSEL) {
                        for (int i = 0; i < flat.cabins(); i++) {
                            sound(look.mount(i, 0).look(fine), 4.5, what + " mount");
                            sound(look.mount(i, 1).look(fine), 4.5, what + " mount");
                        }
                    } else {
                        sound(look.cabin(0).look(fine), 9, what + " cabin");
                    }
                }
                assertTrue(look.moving().look(false).count() < look.moving().look(true).count(), kind + " is no cheaper far away");
            }
        }
    }

    @Test
    void onlyTheWheelHasDoors() {
        for (FlatKind kind : FlatKind.values()) {
            FlatLook look = FlatLook.of(new Flat(kind, 0, new Cell(0, 64, 0), 0), Livery.of(Flat.FAMILY));
            assertTrue(kind != FlatKind.SKY_WHEEL || look.door(0) != null);
            assertTrue(kind != FlatKind.DROP_TOWER || look.bars() != null);
            assertNotNull(look.halo(0));
        }
    }
}
