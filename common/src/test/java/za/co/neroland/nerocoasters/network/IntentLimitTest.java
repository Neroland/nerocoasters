package za.co.neroland.nerocoasters.network;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class IntentLimitTest {

    private static final long SECOND = 1_000_000_000L;

    @Test
    void letsSoManyPassAndNoMore() {
        IntentLimit<Object> limit = new IntentLimit<>(10);
        Object sender = new Object();
        int passed = 0;
        for (int i = 0; i < 1000; i++) {
            passed += limit.allows(sender, i * SECOND / 100) ? 1 : 0;
        }
        // Ten at once and ten for each of the ten seconds.
        assertEquals(110, passed, 2);
    }

    @Test
    void oneSenderDoesNotUseUpTheOther() {
        IntentLimit<Object> limit = new IntentLimit<>(1);
        Object first = new Object();
        Object second = new Object();
        assertTrue(limit.allows(first, 0));
        assertTrue(!limit.allows(first, 0));
        assertTrue(limit.allows(second, 0));
        assertTrue(limit.allows(first, SECOND));
    }
}
