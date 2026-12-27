package za.co.neroland.nerocoasters.ride;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Optional;
import java.util.UUID;

import org.junit.jupiter.api.Test;

class PhotoRollsTest {

    private static final UUID RIDER = new UUID(2, 1);

    private final PhotoRolls rolls = new PhotoRolls();

    private static Photo photo(int car) {
        return new Photo("", Livery.PLAIN, car, 0, 1, 0, 10, 1, 5, 0, 0, 1, false, Optional.empty());
    }

    @Test
    void theOldestMakesRoom() {
        for (int i = 0; i <= PhotoRolls.MOST; i++) {
            rolls.add(RIDER, photo(i), i);
        }
        assertEquals(PhotoRolls.MOST, rolls.of(RIDER, 10).size());
        assertEquals(1, rolls.of(RIDER, 10).get(0).car());
    }

    @Test
    void aPhotoIsTakenOnce() {
        rolls.add(RIDER, photo(0), 0);
        assertNull(rolls.take(RIDER, 1, 0));
        assertNull(rolls.take(RIDER, -1, 0));
        assertNull(rolls.take(new UUID(2, 2), 0, 0), "nobody gets the photo of another");
        assertEquals(0, rolls.take(RIDER, 0, 0).car());
        assertNull(rolls.take(RIDER, 0, 0));
        assertFalse(rolls.mentions(RIDER));
    }

    @Test
    void photosRunOut() {
        rolls.add(RIDER, photo(0), 0);
        rolls.add(RIDER, photo(1), 100);
        assertEquals(1, rolls.of(RIDER, PhotoRolls.KEPT + 1).size());
        assertTrue(rolls.mentions(RIDER));
        rolls.prune(PhotoRolls.KEPT + 101);
        assertFalse(rolls.mentions(RIDER));
    }
}
