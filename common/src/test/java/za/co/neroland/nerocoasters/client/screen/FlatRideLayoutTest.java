package za.co.neroland.nerocoasters.client.screen;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.Test;

import za.co.neroland.nerocoasters.client.screen.DesignerLayout.Box;
import za.co.neroland.nerocoasters.flat.FlatKind;
import za.co.neroland.nerocoasters.menu.FlatMenu;
import za.co.neroland.nerocoasters.ride.Livery;

/** Everything on the screen of a flat ride's base has its own place, and what is written there fits. */
class FlatRideLayoutTest {

    /** The widest a common letter is, with its gap. */
    private static final int LETTER = 6;

    private static void apart(List<Box> boxes, int width, int height) {
        for (int i = 0; i < boxes.size(); i++) {
            Box box = boxes.get(i);
            assertTrue(box.w() > 0 && box.h() > 0 && box.x() >= 8 && box.y() >= 3 && box.x() + box.w() <= width - 8
                    && box.y() + box.h() <= height - 5, box + " leaves the panel");
            for (int j = i + 1; j < boxes.size(); j++) {
                assertFalse(box.touches(boxes.get(j)), box + " lies on " + boxes.get(j));
            }
        }
    }

    private static void fits(String text, int room) {
        assertTrue(text.length() * LETTER * TextFit.SMALLEST <= room, text + " needs more than " + room);
    }

    @Test
    void theBaseScreenIsApart() {
        List<Box> all = new ArrayList<>(List.of(FlatRideLayout.STATUS, FlatRideLayout.PICTURE, FlatRideLayout.SIZE,
                FlatRideLayout.SUPPORTS, FlatRideLayout.PROGRESS, FlatRideLayout.BUILD, FlatRideLayout.TAKE_CART,
                FlatRideLayout.REPAIRS, FlatRideLayout.FINISH_NOW, FlatRideLayout.STOCK));
        for (int i = 0; i < FlatRideLayout.FACTS; i++) {
            all.add(FlatRideLayout.fact(i));
        }
        for (int i = 0; i < FlatKind.SIZES; i++) {
            all.add(FlatRideLayout.size(i));
        }
        for (int i = 0; i < FlatRideLayout.RATINGS; i++) {
            all.add(FlatRideLayout.rating(i));
        }
        for (int row = 0; row < 2; row++) {
            all.add(FlatRideLayout.coat(row));
            for (int paint = 0; paint < Livery.PAINTS; paint++) {
                all.add(FlatRideLayout.paint(row, paint));
            }
        }
        // The slots with their edges, and the title.
        all.add(new Box(FlatMenu.STOCK_X, FlatMenu.STOCK_Y - 1, 162, 37));
        all.add(new Box(FlatMenu.STOCK_X, FlatMenu.INVENTORY_Y - 1, 162, 77));
        all.add(new Box(PanelScreen.PAD, 8, FlatRideLayout.WIDTH / 2, 9));
        apart(all, FlatRideLayout.WIDTH, FlatRideLayout.HEIGHT);
    }

    @Test
    void theWordsFit() {
        for (FlatKind kind : FlatKind.values()) {
            for (int size = 0; size < FlatKind.SIZES; size++) {
                int[] room = FlatPicture.room(kind, size);
                fits(room[0] + " x " + room[1] + " x " + room[2], FlatRideLayout.fact(1).w() - 8);
            }
        }
        fits("48 of 48", FlatRideLayout.fact(0).w() - 8);
        fits("Excitement", FlatRideLayout.rating(0).w() - 8);
        fits("Medium", FlatRideLayout.size(1).w() - 6);
        fits("Take cart", FlatRideLayout.TAKE_CART.w() - 6);
        fits("Posts", FlatRideLayout.coat(0).w() + 1);
        fits("The frame stands", FlatRideLayout.SUPPORTS.w() / 2 - 5);
        fits("Supports in the base", FlatRideLayout.STOCK.w());
        fits("240 of 240 blocks, 10:00 left", FlatRideLayout.PROGRESS.w() - 6);
    }

    @Test
    void everyRideFitsItsPicture() {
        for (Box at : List.of(FlatRideLayout.PICTURE, DeskLayout.PICTURE)) {
            for (FlatKind kind : FlatKind.values()) {
                double scale = FlatPicture.scale(kind, at);
                for (int size = 0; size < FlatKind.SIZES; size++) {
                    int[] room = FlatPicture.room(kind, size);
                    assertTrue(room[0] * scale < at.w() && room[2] * scale < at.h(), kind + " " + size);
                    assertTrue(room[0] * scale > 4 && room[2] * scale > 10, kind + " " + size + " is hardly there");
                }
            }
        }
    }

    @Test
    void theDesksPictureIsBetweenThePowerAndTheFacts() {
        apart(List.of(new Box(DeskLayout.X, 91, DeskLayout.INNER, 8), DeskLayout.PICTURE, DeskLayout.KIND,
                new Box(DeskLayout.X, 144, DeskLayout.INNER, 20)), DeskLayout.WIDTH, DeskLayout.HEIGHT);
        fits("Its size is changed at its base.", DeskLayout.KIND.w());
    }
}
