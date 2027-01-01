package za.co.neroland.nerocoasters.client.screen;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.Test;

import za.co.neroland.nerocoasters.client.screen.DesignerLayout.Box;
import za.co.neroland.nerocoasters.menu.DeskMenu;
import za.co.neroland.nerocoasters.menu.PhotoBoothMenu;
import za.co.neroland.nerocoasters.music.Music;

/** The Park page of a Control Desk and the rows of a Photo Booth keep to their own places. */
class DeskLayoutTest {

    @Test
    void theParkPageIsApartAndOnThePanel() {
        List<Box> all = new ArrayList<>(List.of(new Box(DeskLayout.X, 7, 90, 9), DeskLayout.RIGHTS, DeskLayout.tab(0),
                DeskLayout.tab(1), DeskLayout.tab(2), DeskLayout.NAME, DeskLayout.RENAME, DeskLayout.CHEAPER, DeskLayout.PRICE,
                DeskLayout.DEARER, DeskLayout.SOONER, DeskLayout.EVERY, DeskLayout.LATER, DeskLayout.MOBS, DeskLayout.RUNS,
                DeskLayout.GUESTS, DeskLayout.TAKINGS, DeskLayout.PHOTO_CHEAPER, DeskLayout.PHOTO_PRICE,
                DeskLayout.PHOTO_DEARER, DeskLayout.caption(DeskLayout.PHOTO_PRICE),
                DeskLayout.caption(DeskLayout.NAME), DeskLayout.caption(DeskLayout.PRICE),
                DeskLayout.caption(DeskLayout.EVERY)));
        for (int list = 0; list < 2; list++) {
            all.add(DeskLayout.heading(list));
            all.add(DeskLayout.next(list));
            for (int row = 0; row < DeskLayout.ROWS; row++) {
                all.add(DeskLayout.person(list, row));
                all.add(DeskLayout.act(list, row));
            }
        }
        apart(all);
    }

    @Test
    void theMusicPageIsApartAndOnThePanel() {
        List<Box> all = new ArrayList<>(List.of(new Box(DeskLayout.X, 7, 90, 9), DeskLayout.RIGHTS, DeskLayout.tab(0),
                DeskLayout.tab(1), DeskLayout.tab(2), DeskLayout.caption(DeskLayout.music(Music.TUNE)), DeskLayout.DISK,
                DeskLayout.COPY, DeskLayout.KEPT, DeskLayout.SAID, new Box(DeskMenu.DISK_X - 1, DeskMenu.DISK_Y - 1, 18, 18)));
        for (int choice = 0; choice < Music.CHOICES; choice++) {
            all.add(DeskLayout.music(choice));
        }
        // The player's own slots: three rows and the one in the hands.
        all.add(new Box(DeskMenu.INVENTORY_X - 1, DeskMenu.INVENTORY_Y - 1, 9 * 18, 3 * 18));
        all.add(new Box(DeskMenu.INVENTORY_X - 1, DeskMenu.HOTBAR_Y - 1, 9 * 18, 18));
        apart(all);
    }

    private static void apart(List<Box> all) {
        for (int i = 0; i < all.size(); i++) {
            Box box = all.get(i);
            assertTrue(box.w() > 0 && box.h() > 0 && box.x() >= DeskLayout.X && box.y() >= 3
                    && box.x() + box.w() <= DeskLayout.WIDTH - DeskLayout.X && box.y() + box.h() <= DeskLayout.HEIGHT - 5,
                    box + " leaves the panel");
            for (int j = i + 1; j < all.size(); j++) {
                assertFalse(box.touches(all.get(j)), box + " lies on " + all.get(j));
            }
        }
    }

    @Test
    void whoIsPaidTakesTheListsLastRow() {
        assertEquals(DeskLayout.ROWS, DeskLayout.rows(false));
        List<Box> all = new ArrayList<>(List.of(DeskLayout.PAYEE));
        for (int list = 0; list < 2; list++) {
            all.add(DeskLayout.heading(list));
            all.add(DeskLayout.next(list));
            for (int row = 0; row < DeskLayout.rows(true); row++) {
                all.add(DeskLayout.person(list, row));
                all.add(DeskLayout.act(list, row));
            }
        }
        apart(all);
    }

    @Test
    void behindTheLastNamesComeTheFirst() {
        int rows = DeskLayout.ROWS;
        assertEquals(0, DeskLayout.first(0, 0, rows));
        assertEquals(0, DeskLayout.first(3, rows, rows));
        assertEquals(rows, DeskLayout.first(1, rows + 1, rows));
        assertEquals(0, DeskLayout.first(2, rows + 1, rows));
        assertEquals(rows, DeskLayout.first(3, 2 * rows, rows));
    }

    @Test
    void everyPhotoHasItsRow() {
        for (int i = 1; i < PhotoBoothMenu.PHOTOS; i++) {
            assertTrue(PhotoBoothScreen.rowY(i) >= PhotoBoothScreen.rowY(i - 1) + 32);
        }
        assertTrue(PhotoBoothScreen.rowY(PhotoBoothMenu.PHOTOS - 1) + 32 <= PhotoBoothScreen.HEIGHT - 5);
    }
}
