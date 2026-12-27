package za.co.neroland.nerocoasters.client;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;

import org.junit.jupiter.api.Test;

class OrganTest {

    @Test
    void everyBarHasABassAndNoPipeIsOutOfReach() {
        for (int step = 0; step < Organ.STEPS; step++) {
            List<Organ.Pipe> pipes = Organ.at(step);
            for (Organ.Pipe pipe : pipes) {
                assertTrue(pipe.key() >= 0 && pipe.key() <= 24, "step " + step);
                assertTrue(pipe.pitch() >= 0.499 && pipe.pitch() <= 2.001, "step " + step);
            }
            assertEquals(step % 6 == 0 ? 1 : 0, pipes.stream().filter(Organ.Pipe::bass).count(), "step " + step);
        }
    }

    @Test
    void theTuneStartsOver() {
        assertEquals(Organ.at(0), Organ.at(Organ.STEPS));
        assertEquals(6, Organ.step(6.01 / Organ.PACE));
        assertEquals(-1, Organ.step(-0.01));
    }
}
