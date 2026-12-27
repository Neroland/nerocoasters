package za.co.neroland.nerocoasters.client;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

import za.co.neroland.nerocoasters.track.Vec;

/** Paper flakes and tunes. */
class ShowPartsTest {

    @Test
    void flakesFlyFallLieAndGo() {
        Confetti confetti = new Confetti(7);
        confetti.burst(new Vec(0, 1, 0), Vec.UP, Confetti.BURST);
        assertEquals(Confetti.BURST, confetti.flakes().size());
        double highest = 0;
        int lying = 0;
        for (int i = 0; i < 160; i++) {
            confetti.tick((x, y, z) -> y < 0);
            for (Confetti.Flake flake : confetti.flakes()) {
                assertTrue(flake.at(1).y() >= 0);
                highest = Math.max(highest, flake.at(1).y());
            }
            lying = Math.max(lying, (int) confetti.flakes().stream().filter(Confetti.Flake::lies).count());
        }
        assertTrue(highest > 3, "highest " + highest);
        assertTrue(lying > Confetti.BURST / 4, "lying " + lying);
        assertEquals(0, confetti.flakes().size());
    }

    @Test
    void thereAreNeverTooManyFlakes() {
        Confetti confetti = new Confetti(1);
        for (int i = 0; i < 30; i++) {
            confetti.burst(Vec.ZERO, Vec.UP, Confetti.BURST);
        }
        assertEquals(Confetti.MOST, confetti.flakes().size());
    }

    @Test
    void everyTuneIsShortAndFitsANoteBlock() {
        for (int i = 0; i < Tunes.COUNT; i++) {
            assertTrue(Tunes.length(i) >= Tunes.TASTE && Tunes.length(i) <= 120, "tune " + i);
            for (Tunes.Note note : Tunes.of(i)) {
                assertTrue(note.key() >= 0 && note.key() <= 24 && note.pitch() >= 0.5F && note.pitch() <= 2.0F);
            }
            assertNotEquals(Tunes.of(i), Tunes.of(i + 1));
        }
        assertEquals(Tunes.of(0), Tunes.of(Tunes.COUNT));
    }

    @Test
    void aTunePlayedOverAndOverLeavesNothingOut() {
        for (int i = 0; i < Tunes.COUNT; i++) {
            int period = 1;
            while (period < 400 && !(Tunes.at(i, period).equals(Tunes.at(i, 0)) && period > Tunes.length(i))) {
                period++;
            }
            assertTrue(period < 400, "tune " + i + " never starts again");
            int notes = 0;
            for (int tick = period; tick < 2 * period; tick++) {
                notes += Tunes.at(i, tick).size();
            }
            assertEquals(Tunes.of(i).size(), notes);
        }
    }
}
