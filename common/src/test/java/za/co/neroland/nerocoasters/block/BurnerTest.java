package za.co.neroland.nerocoasters.block;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class BurnerTest {

    @Test
    void aPieceOfCoalMakesItsEnergyAndGoesOut() {
        Burner burner = new Burner();
        burner.light(1600);
        int made = 0;
        while (burner.burning()) {
            made += burner.burn();
        }
        assertEquals(1600 * Burner.MAKES, made);
        assertEquals(0, burner.burn());
    }

    @Test
    void fuelIsOnlyTakenWhenTheFireIsOutAndThereIsRoom() {
        Burner burner = new Burner();
        assertTrue(burner.hungry(0, 1000));
        assertTrue(burner.hungry(1000 - Burner.MAKES, 1000));
        assertFalse(burner.hungry(1001 - Burner.MAKES, 1000));
        burner.light(2);
        assertFalse(burner.hungry(0, 1000));
    }

    @Test
    void theFlameShrinksAndASavedFireComesBack() {
        Burner burner = new Burner();
        assertEquals(0, burner.share());
        burner.restore(50, 200);
        assertEquals(250, burner.share());
        burner.restore(50, 0);
        assertEquals(1000, burner.share());
        burner.restore(-5, -5);
        assertFalse(burner.burning());
    }

    @Test
    void comparatorsReadZeroOnlyWhenEmptyAndFifteenOnlyWhenFull() {
        assertEquals(0, Burner.signal(0, 40_000));
        assertEquals(1, Burner.signal(1, 40_000));
        assertEquals(14, Burner.signal(39_999, 40_000));
        assertEquals(15, Burner.signal(40_000, 40_000));
    }
}
