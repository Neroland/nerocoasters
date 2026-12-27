package za.co.neroland.nerocoasters.menu;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.Test;

import za.co.neroland.nerocoasters.ride.Family;
import za.co.neroland.nerocoasters.ride.Livery;
import za.co.neroland.nerocoasters.ride.Photo;

class PhotoBoothMenuTest {

    private static final Photo A = photo(1);
    private static final Photo B = photo(2);
    private static final Photo C = photo(3);
    private static final Photo D = photo(4);
    private static final Photo E = photo(5);

    private static Photo photo(long day) {
        return new Photo("Comet", Livery.of(Family.TIMBER), 1, 0, 3, 1, 21.46F, -1.254F, 33.4F, 0, 0, day, false,
                Optional.empty());
    }

    @Test
    void aPhotoStaysInItsPlace() {
        Photo[] shown = PhotoBoothMenu.arranged(new Photo[PhotoBoothMenu.PHOTOS], List.of(A, B, C));
        assertArrayEquals(new Photo[] {A, B, C, null}, shown);
        shown = PhotoBoothMenu.arranged(shown, List.of(B, C));
        assertArrayEquals(new Photo[] {null, B, C, null}, shown);
        shown = PhotoBoothMenu.arranged(shown, List.of(B, C, D, E));
        assertArrayEquals(new Photo[] {D, B, C, E}, shown);
        assertArrayEquals(new Photo[PhotoBoothMenu.PHOTOS], PhotoBoothMenu.arranged(shown, List.of()));
    }

    @Test
    void onlySoManyAreShown() {
        assertArrayEquals(new Photo[] {A, B, C, D},
                PhotoBoothMenu.arranged(new Photo[PhotoBoothMenu.PHOTOS], List.of(A, B, C, D, E)));
    }

    @Test
    void theNumbersAreRounded() {
        int[] out = PhotoBoothMenu.read(new Photo[] {null, A, null, null});
        int at = PhotoBoothMenu.VALUES;
        assertEquals(0, out[PhotoBoothMenu.THERE]);
        assertEquals(1, out[at + PhotoBoothMenu.THERE]);
        assertEquals(Family.TIMBER.ordinal(), out[at + PhotoBoothMenu.FAMILY]);
        assertEquals(215, out[at + PhotoBoothMenu.SPEED]);
        assertEquals(-125, out[at + PhotoBoothMenu.FORCE]);
        assertEquals(33, out[at + PhotoBoothMenu.HEIGHT]);
        assertEquals(0, out[2 * at + PhotoBoothMenu.THERE]);
    }
}
