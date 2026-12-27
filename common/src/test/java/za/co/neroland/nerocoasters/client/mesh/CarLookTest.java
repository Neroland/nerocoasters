package za.co.neroland.nerocoasters.client.mesh;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.Test;

import za.co.neroland.nerocoasters.ride.Family;
import za.co.neroland.nerocoasters.ride.Livery;
import za.co.neroland.nerocoasters.track.Vec;

/** Checks the cars of every kind of coaster. */
class CarLookTest {

    private static final int MOST_QUADS = 700;

    private static List<Mesh> parts(CarLook look, boolean leads) {
        List<Mesh> out = new ArrayList<>(List.of(look.body(leads)));
        if (look.tub() != null) {
            out.add(look.tub());
        }
        look.bars().forEach(bars -> out.add(bars.mesh()));
        return out;
    }

    @Test
    void everyCarFacesOutwardsAndStaysCheap() {
        for (Family family : Family.values()) {
            CarLook look = CarLook.of(Livery.of(family));
            RideMeshTest.sound(look.coupler(), 1);
            for (boolean leads : new boolean[] {true, false}) {
                int quads = 0;
                for (Mesh mesh : parts(look, leads)) {
                    RideMeshTest.sound(mesh, CarKit.SLOTS);
                    quads += mesh.count() / 4;
                }
                assertTrue(quads > 100 && quads < MOST_QUADS, family + " has " + quads + " quads");
            }
        }
    }

    @Test
    void everyCarFitsItsRoom() {
        for (Family family : Family.values()) {
            CarLook look = CarLook.of(Livery.of(family));
            Family.Room room = family.room();
            for (Mesh mesh : new Mesh[] {look.body(true), look.body(false), look.tub()}) {
                for (int i = 0; mesh != null && i < mesh.count(); i++) {
                    Vec at = RideMeshTest.at(mesh, i, 0);
                    // Something that turns sweeps a circle.
                    double beside = mesh == look.tub() ? Math.hypot(at.x(), at.z()) : Math.abs(at.x());
                    assertTrue(beside <= room.beside() + 0.02 && at.y() <= room.above() && at.y() >= -room.below(),
                            family + " reaches " + at);
                }
            }
        }
    }

    @Test
    void everyRowHasItsBars() {
        for (Family family : Family.values()) {
            long rows = family.seats().stream().mapToDouble(Family.Seat::ahead).distinct().count();
            assertEquals(rows, CarLook.of(Livery.of(family)).bars().size(), family.id());
            assertEquals(family.spins(), CarLook.of(Livery.of(family)).tub() != null);
        }
    }

    @Test
    void paintChangesTheBodyAndNothingElse() {
        for (Family family : Family.values()) {
            Livery plain = Livery.of(family);
            CarLook own = CarLook.of(plain);
            CarLook pink = CarLook.of(plain.painted(Livery.Coat.CARS, 7));
            assertSame(own, CarLook.of(plain.painted(Livery.Coat.TRACK, 3)));
            int same = 0;
            int changed = 0;
            for (int part = 0; part < parts(own, true).size(); part++) {
                Mesh a = parts(own, true).get(part);
                Mesh b = parts(pink, true).get(part);
                assertEquals(a.count(), b.count());
                for (int i = 0; i < a.count(); i++) {
                    if (a.ints()[i * Mesh.INTS] == b.ints()[i * Mesh.INTS]) {
                        same++;
                    } else {
                        changed++;
                    }
                }
            }
            assertNotEquals(0, changed, family.id());
            assertTrue(same > changed / 2, family.id());
        }
    }
}
