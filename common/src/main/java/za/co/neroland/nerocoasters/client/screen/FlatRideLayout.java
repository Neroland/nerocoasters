package za.co.neroland.nerocoasters.client.screen;

import za.co.neroland.nerocoasters.client.screen.DesignerLayout.Box;
import za.co.neroland.nerocoasters.flat.FlatKind;
import za.co.neroland.nerocoasters.menu.FlatMenu;
import za.co.neroland.nerocoasters.ride.Livery;

/** Where everything on the screen of a flat ride's base is, from the panel's corner. Plain Java. */
final class FlatRideLayout {

    static final int WIDTH = 384;
    static final int HEIGHT = 236;
    private static final int X = PanelScreen.PAD;
    private static final int LEFT_W = 196;
    private static final int RIGHT_X = FlatMenu.STOCK_X;
    private static final int RIGHT_W = 9 * 18;
    private static final int GAP = 4;

    static final Box STATUS = new Box(X, 20, LEFT_W, 36);
    static final Box PICTURE = new Box(X, 60, 118, 103);
    /** Guests, room, energy and time. */
    static final int FACTS = 4;
    private static final int FACT_X = X + 122;
    private static final int FACT_H = 23;

    static final Box SIZE = new Box(X, 166, LEFT_W, 7);
    private static final int SIZE_W = (LEFT_W - (FlatKind.SIZES - 1) * GAP) / FlatKind.SIZES;
    static final int RATINGS = 3;
    private static final int COATS_Y = 213;
    private static final int COAT_H = 9;
    private static final int SWATCH = 10;
    private static final int SWATCH_X = X + LEFT_W - Livery.PAINTS * SWATCH;

    static final Box SUPPORTS = new Box(RIGHT_X, 20, RIGHT_W, 20);
    static final Box PROGRESS = new Box(RIGHT_X, 43, RIGHT_W, 11);
    private static final int HALF = (RIGHT_W - GAP) / 2;
    static final Box BUILD = new Box(RIGHT_X, 58, HALF, 18);
    static final Box TAKE_CART = new Box(RIGHT_X + HALF + GAP, 58, HALF, 18);
    static final Box REPAIRS = new Box(RIGHT_X, 80, HALF, 16);
    static final Box FINISH_NOW = new Box(RIGHT_X + HALF + GAP, 80, HALF, 16);
    static final Box STOCK = new Box(RIGHT_X, 101, RIGHT_W, 8);

    private FlatRideLayout() {
    }

    static Box fact(int i) {
        return new Box(FACT_X, PICTURE.y() + i * (FACT_H + GAP - 1), X + LEFT_W - FACT_X, FACT_H);
    }

    static Box size(int i) {
        return new Box(X + i * (SIZE_W + GAP), 174, SIZE_W, 16);
    }

    static Box rating(int i) {
        return new Box(X + i * (SIZE_W + GAP), 192, SIZE_W, 19);
    }

    /** The name of the first or second coat a flat ride has. */
    static Box coat(int row) {
        return new Box(X, COATS_Y + row * COAT_H, SWATCH_X - X - 2, 7);
    }

    static Box paint(int row, int paint) {
        return new Box(SWATCH_X + paint * SWATCH, COATS_Y + row * COAT_H, SWATCH - 1, 7);
    }
}
