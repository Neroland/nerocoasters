package za.co.neroland.nerocoasters.client.mesh;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Arrays;
import java.util.Optional;

import org.junit.jupiter.api.Test;

import za.co.neroland.nerocoasters.ride.Family;
import za.co.neroland.nerocoasters.ride.Livery;
import za.co.neroland.nerocoasters.ride.Photo;

class PhotoPictureTest {

    private static final int WIDE = 160;
    private static final int HIGH = 100;

    private static Photo photo(Family family, int seat, int taken, int arms, float pitch, float roll, boolean night) {
        return new Photo("Test", Livery.of(family), 0, seat, taken, arms, 20, 3, 12, pitch, roll, 4, night,
                Optional.empty());
    }

    private static int like(PhotoPicture.Picture picture, int colour) {
        int count = 0;
        for (int argb : picture.pixels()) {
            int off = 0;
            for (int shift = 0; shift <= 16; shift += 8) {
                off += Math.abs((argb >> shift & 0xFF) - (colour >> shift & 0xFF));
            }
            count += off < 90 ? 1 : 0;
        }
        return count;
    }

    private static PhotoPicture.Picture draw(Photo photo) {
        return PhotoPicture.draw(photo, WIDE, HIGH, null);
    }

    @Test
    void everyFamilyShowsItsRiderAndTheOthers() {
        for (Family family : Family.values()) {
            PhotoPicture.Picture alone = draw(photo(family, 0, 1, 0, -20, 0, false));
            PhotoPicture.Picture full = draw(photo(family, 0, 15, 0, -20, 0, false));
            assertEquals(WIDE * HIGH, alone.pixels().length);
            assertNotNull(alone.face(), family.id());
            assertTrue(like(alone, PhotoPicture.LIME) > 60, family.id());
            assertFalse(Arrays.equals(alone.pixels(), full.pixels()), family.id());
        }
    }

    @Test
    void theFaceIsWhereTheRiderIs() {
        for (float[] pose : new float[][] {{0, 0}, {-60, 0}, {60, 0}, {0, 70}, {0, -70}, {0, 180}, {-90, 0}, {90, 0}}) {
            PhotoPicture.Face face = draw(photo(Family.STEEL, 0, 1, 0, pose[0], pose[1], false)).face();
            assertNotNull(face, Arrays.toString(pose));
            double x = face.x() + (face.acrossX() + face.downX()) / 2;
            double y = face.y() + (face.acrossY() + face.downY()) / 2;
            assertTrue(x > 0.1 && x < 0.9 && y > 0.05 && y < 0.95, Arrays.toString(pose) + " " + face);
            if (pose[0] == 0 && pose[1] == 180) {
                assertTrue(face.downY() < 0, "upside down");
            }
        }
    }

    @Test
    void nightIsDarker() {
        assertTrue(bright(draw(photo(Family.STEEL, 0, 1, 0, 0, 0, true)))
                < bright(draw(photo(Family.STEEL, 0, 1, 0, 0, 0, false))) / 2);
    }

    @Test
    void raisedArmsAreSeen() {
        assertFalse(Arrays.equals(draw(photo(Family.STEEL, 0, 3, 0, 0, 0, false)).pixels(),
                draw(photo(Family.STEEL, 0, 3, 3, 0, 0, false)).pixels()));
    }

    @Test
    void nonsenseIsStillAPicture() {
        assertEquals(WIDE * HIGH, draw(photo(Family.WING, 99, -1, -1, Float.NaN, Float.POSITIVE_INFINITY, true)).pixels().length);
        assertEquals(WIDE * HIGH, draw(photo(Family.WING, -4, 0, 0, 1.0E9F, -7, false)).pixels().length);
    }

    private static long bright(PhotoPicture.Picture picture) {
        long sum = 0;
        for (int argb : picture.pixels()) {
            sum += (argb >> 16 & 0xFF) + (argb >> 8 & 0xFF) + (argb & 0xFF);
        }
        return sum;
    }
}
