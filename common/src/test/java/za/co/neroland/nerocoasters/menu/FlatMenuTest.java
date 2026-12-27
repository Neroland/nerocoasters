package za.co.neroland.nerocoasters.menu;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

import za.co.neroland.nerocoasters.flat.FlatKind;
import za.co.neroland.nerocoasters.ride.Livery;

class FlatMenuTest {

    private static final int OWNER = FlatMenu.FLAG_RIDE | FlatMenu.FLAG_EDITABLE | FlatMenu.FLAG_RUNNABLE;

    @Test
    void theButtonsDoNotOverlapAndFitAByte() {
        assertEquals(FlatKind.SIZES, FlatMenu.BUTTON_BUILD);
        assertTrue(FlatMenu.BUTTON_TAKE_CART < FlatMenu.BUTTON_PAINT);
        assertTrue(FlatMenu.BUTTON_PAINT + Livery.Coat.values().length * Livery.PAINTS <= 256);
    }

    @Test
    void onlyPostsAndCarsArePainted() {
        for (Livery.Coat coat : Livery.Coat.values()) {
            int first = FlatMenu.BUTTON_PAINT + coat.ordinal() * Livery.PAINTS;
            for (int button : new int[] {first, first + Livery.PAINTS - 1}) {
                assertEquals(coat != Livery.Coat.TRACK, FlatMenu.coat(button));
                assertEquals(coat != Livery.Coat.TRACK, FlatMenu.active(button, OWNER, 0, 0));
            }
        }
        assertFalse(FlatMenu.coat(255));
    }

    @Test
    void withoutARideNothingWorks() {
        for (int button = 0; button < 256; button++) {
            assertFalse(FlatMenu.active(button, OWNER & ~FlatMenu.FLAG_RIDE, 1, 5));
        }
    }

    @Test
    void operatorsMayBuildAndRepairButNotChangeIt() {
        int operator = FlatMenu.FLAG_RIDE | FlatMenu.FLAG_RUNNABLE | FlatMenu.FLAG_HAS_CART | FlatMenu.FLAG_BUILDING;
        assertTrue(FlatMenu.active(FlatMenu.BUTTON_BUILD, operator, 0, 5));
        assertTrue(FlatMenu.active(FlatMenu.BUTTON_REPAIRS, operator, 0, 5));
        for (int button : new int[] {FlatMenu.BUTTON_SIZE + 1, FlatMenu.BUTTON_STOP, FlatMenu.BUTTON_TAKE_CART,
                FlatMenu.BUTTON_PAINT + Livery.PAINTS}) {
            assertFalse(FlatMenu.active(button, operator, 0, 5));
            assertTrue(FlatMenu.active(button, operator | FlatMenu.FLAG_EDITABLE, 0, 5));
        }
    }

    @Test
    void aButtonOnlyWorksWhenItHasSomethingToDo() {
        assertFalse(FlatMenu.active(FlatMenu.BUTTON_BUILD, OWNER, 0, 0));
        assertFalse(FlatMenu.active(FlatMenu.BUTTON_STOP, OWNER, 0, 5));
        assertFalse(FlatMenu.active(FlatMenu.BUTTON_REPAIRS, OWNER, 0, 5));
        assertFalse(FlatMenu.active(FlatMenu.BUTTON_FINISH_NOW, OWNER, 0, 5));
        assertTrue(FlatMenu.active(FlatMenu.BUTTON_FINISH_NOW, OWNER | FlatMenu.FLAG_CREATIVE, 0, 5));
        for (int size = 0; size < FlatKind.SIZES; size++) {
            for (int button = 0; button < FlatKind.SIZES; button++) {
                assertEquals(size != button, FlatMenu.active(FlatMenu.BUTTON_SIZE + button, OWNER, size, 5));
            }
        }
    }
}
