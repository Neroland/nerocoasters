package za.co.neroland.nerocoasters.client;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.concurrent.CountDownLatch;

import org.junit.jupiter.api.Test;

import za.co.neroland.nerocoasters.ride.Family;
import za.co.neroland.nerocoasters.track.TestTracks;
import za.co.neroland.nerocoasters.track.TrackPath;

/** The parts of a plan's show that need no game: the ghost train, the crane, the fireworks and the background work. */
class PlanShowTest {

    @Test
    void theGhostTrainGoesRoundOnce() {
        TrackPath path = TestTracks.path(TestTracks.familyRide());
        GhostRun run = new GhostRun(path, Family.STEEL.forces(1, 4));
        double start = run.distance();
        double last = start;
        int ticks = 0;
        while (!run.over() && ticks++ < 20000) {
            run.tick();
            assertTrue(Math.abs(run.distance() - last) < 5);
            last = run.distance();
        }
        assertTrue(run.over());
        assertTrue(ticks < 20 * 180, "took " + ticks);
        assertTrue(run.distance() >= start + path.length() - 1, "stopped after " + (run.distance() - start));
        assertEquals(4, run.cars());
        assertTrue(run.car(1, 1) < run.car(0, 1));
    }

    @Test
    void theCraneSwingsThereAndBack() {
        assertEquals(165, ClientCart.turned(0), 0.01);
        assertEquals(0, ClientCart.turned(ClientCart.SWING / 2.0), 0.01);
        assertEquals(165, ClientCart.turned(ClientCart.SWING), 0.01);
        for (int i = 1; i <= ClientCart.SWING; i++) {
            assertTrue(Math.abs(ClientCart.turned(i) - ClientCart.turned(i - 1)) < 25);
        }
    }

    @Test
    void longerRidesGetMoreFireworksUpToALimit() {
        assertTrue(Fireworks.bursts(0) > 0);
        assertTrue(Fireworks.bursts(800) > Fireworks.bursts(100));
        assertEquals(Fireworks.bursts(4000), Fireworks.bursts(100000));
        int all = Fireworks.bursts(500);
        int before = 0;
        for (int tick = 0; tick < 200; tick++) {
            int lit = Fireworks.lit(all, tick);
            assertTrue(lit >= before && lit <= all && lit - before <= 4);
            before = lit;
        }
        assertEquals(all, before);
    }

    @Test
    void onlyTheNewestWorkIsKept() throws InterruptedException {
        CountDownLatch go = new CountDownLatch(1);
        Newest<Integer, String> work = new Newest<>("", (in, before) -> {
            try {
                go.await();
            } catch (InterruptedException e) {
                throw new IllegalStateException(e);
            }
            if (in == 4) {
                throw new IllegalStateException("no such luck");
            }
            return before + in;
        });
        assertNull(work.poll());
        work.ask(1);
        work.ask(2);
        work.ask(3);
        assertNull(work.poll());
        go.countDown();
        assertEquals("1", wait(work));
        assertEquals("13", wait(work));
        assertNull(work.poll());
        work.ask(4);
        for (int i = 0; i < 50; i++) {
            Thread.sleep(2);
            assertNull(work.poll());
        }
        work.ask(5);
        assertEquals("135", wait(work));
    }

    private static String wait(Newest<Integer, String> work) throws InterruptedException {
        for (int i = 0; i < 1000; i++) {
            String out = work.poll();
            if (out != null) {
                return out;
            }
            Thread.sleep(5);
        }
        throw new AssertionError("never done");
    }
}
