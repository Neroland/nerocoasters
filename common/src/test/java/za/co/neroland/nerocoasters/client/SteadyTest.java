package za.co.neroland.nerocoasters.client;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class SteadyTest {

    /** The most changes in any second while the block flickers as fast as redstone can. */
    private static int changes(boolean reduced, int every) {
        Steady light = new Steady();
        boolean[] changed = new boolean[400];
        for (int tick = 0; tick < changed.length; tick++) {
            boolean before = light.on();
            light.tick(tick / every % 2 == 0, reduced);
            changed[tick] = light.on() != before;
        }
        int most = 0;
        for (int from = 0; from + 20 <= changed.length; from++) {
            int count = 0;
            for (int i = from; i < from + 20; i++) {
                count += changed[i] ? 1 : 0;
            }
            most = Math.max(most, count);
        }
        return most;
    }

    @Test
    void neverChangesMoreThanThreeTimesASecond() {
        for (int every = 1; every < 20; every++) {
            assertTrue(changes(false, every) <= 3, "every " + every);
            assertTrue(changes(true, every) <= 1, "reduced, every " + every);
        }
    }

    @Test
    void comesOnAtOnceAndGetsBright() {
        Steady light = new Steady();
        light.tick(true, false);
        light.tick(true, false);
        light.tick(true, false);
        assertEquals(1, light.level(1), 1.0E-6);
        for (int i = 0; i < 10; i++) {
            light.tick(false, false);
        }
        assertEquals(0, light.level(1), 1.0E-6);
    }

    @Test
    void staysDimWithReducedEffects() {
        Steady light = new Steady();
        float before = 0;
        for (int i = 0; i < 100; i++) {
            light.tick(true, true);
            assertTrue(light.level(1) <= Steady.DIM + 1.0E-6 && light.level(1) - before < 0.05F);
            before = light.level(1);
        }
        assertEquals(Steady.DIM, before, 1.0E-6);
    }
}
