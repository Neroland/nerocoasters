package za.co.neroland.nerocoasters.client;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

import za.co.neroland.nerocoasters.flat.Flat;
import za.co.neroland.nerocoasters.flat.FlatKind;
import za.co.neroland.nerocoasters.ride.TrainState;
import za.co.neroland.nerocoasters.track.Cell;
import za.co.neroland.nerocoasters.track.Vec;

class ClientFlatTest {

    private static final double TICK = 0.05;

    private static ClientFlat flat(FlatKind kind) {
        return new ClientFlat(new Flat(kind, 1, new Cell(0, 64, 0), 0), 1);
    }

    @Test
    void theClockEasesToTheServersAndNeverJumpsForALittle() {
        ClientFlat flat = flat(FlatKind.CAROUSEL);
        flat.take(0, true, true, TrainState.RUNNING, 10, 1);
        flat.tick();
        flat.take(0, true, true, TrainState.RUNNING, flat.now() + 0.5, 1);
        double last = flat.now();
        for (int i = 0; i < 40; i++) {
            flat.tick();
            assertTrue(flat.now() > last && flat.now() - last < 0.2, "tick " + i);
            assertEquals(last, flat.before(), 1.0E-9);
            last = flat.now();
        }
        assertEquals(10 + TICK + 0.5 + 40 * TICK, last, 0.02);
    }

    @Test
    void itJumpsWhenItIsFarOff() {
        ClientFlat flat = flat(FlatKind.DROP_TOWER);
        flat.take(0, true, true, TrainState.RUNNING, 12, 1);
        assertEquals(12, flat.now(), 1.0E-9);
        assertEquals(12, flat.before(), 1.0E-9);
    }

    @Test
    void theWheelGoesOnWhereItsProgramStartsOver() {
        ClientFlat flat = flat(FlatKind.SKY_WHEEL);
        double all = flat.program().seconds();
        flat.take(0, true, true, TrainState.RUNNING, all - 0.12, 1);
        Vec last = flat.places(0).position(flat.now());
        for (int i = 0; i < 10; i++) {
            flat.tick();
            assertTrue(flat.now() >= 0 && flat.now() < all);
            assertTrue(flat.time(0.5F) >= flat.before() && flat.time(0.5F) <= flat.now());
            Vec now = flat.places(0).position(flat.now());
            assertTrue(now.minus(last).length() < 0.3, "it jumped at tick " + i);
            last = now;
        }
    }

    @Test
    void theLampsChangeAtMostThreeTimesASecond() {
        for (int group = 0; group < 4; group++) {
            int changes = 0;
            for (int tick = 1; tick <= 200; tick++) {
                changes += FlatRenderer.on(group, tick, false) != FlatRenderer.on(group, tick - 1, false) ? 1 : 0;
                assertTrue(FlatRenderer.on(group, tick, true));
            }
            assertTrue(changes > 0 && changes <= 30, changes + " in ten seconds");
        }
    }

    @Test
    void theDoorsAreOpenOnlyAtTheBottom() {
        assertEquals(1, FlatRenderer.open(0, 10), 1.0E-9);
        assertEquals(1, FlatRenderer.open(360, 10), 1.0E-9);
        assertEquals(0, FlatRenderer.open(30, 10), 1.0E-9);
        assertEquals(0, FlatRenderer.open(180, 7), 1.0E-9);
    }

    @Test
    void theShineIsFaintInTheSunOnly() {
        assertEquals(1, FlatRenderer.shine(18000, 15), 1.0E-6);
        assertEquals(1, FlatRenderer.shine(6000, 0), 1.0E-6);
        assertEquals(0.35, FlatRenderer.shine(6000, 15), 1.0E-6);
        assertEquals(FlatRenderer.shine(23999, 15), FlatRenderer.shine(24000, 15), 0.01);
    }
}
