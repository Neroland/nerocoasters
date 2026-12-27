package za.co.neroland.nerocoasters.client.screen;

import za.co.neroland.nerocoasters.menu.DesignerMenu;
import za.co.neroland.nerocoasters.ride.Livery;

/** Where everything on the Ride Designer's screen is, from the panel's corner. Plain Java. */
final class DesignerLayout {

    static final int WIDTH = 384;
    static final int HEIGHT = 236;

    /** A place on the panel. */
    record Box(int x, int y, int w, int h) {

        boolean holds(double px, double py) {
            return px >= x && px < x + w && py >= y && py < y + h;
        }

        boolean touches(Box other) {
            return x < other.x + other.w && other.x < x + w && y < other.y + other.h && other.y < y + h;
        }
    }

    static final int LEFT_X = 8;
    static final int LEFT_W = 196;
    static final int RIGHT_X = DesignerMenu.STOCK_X;
    static final int RIGHT_W = 9 * 18;

    static final Box VIEW = new Box(LEFT_X, 20, LEFT_W, 130);
    static final Box PROBLEM = new Box(LEFT_X, 172, LEFT_W, 15);
    static final Box PROGRESS = new Box(LEFT_X, 189, LEFT_W, 11);
    static final Box STATUS = new Box(LEFT_X, 202, LEFT_W, 8);
    static final Box REPAIRS = new Box(LEFT_X, 213, 92, 15);
    static final Box TAKE_CART = new Box(LEFT_X + 94, 213, 50, 15);
    static final Box FINISH_NOW = new Box(LEFT_X + 146, 213, 50, 15);

    /** Two columns of ready-made rides in the picture's place. */
    private static final int READY_W = 90;
    private static final int READY_H = 14;
    static final Box START = new Box(LEFT_X + 24, 36, LEFT_W - 48, 22);
    static final Box OR = new Box(LEFT_X + 8, 63, LEFT_W - 16, 8);

    static final int TOP = 24;
    static final int PARTS_A_ROW = 9;
    static final int PART = 18;
    private static final int SIZE_Y = TOP + 2 * PART + 3;
    private static final int ADD_Y = SIZE_Y + 17;
    static final Box SIZE_VALUE = new Box(RIGHT_X + 38, SIZE_Y, 26, 15);
    static final Box SIDE = new Box(RIGHT_X + 105, SIZE_Y, RIGHT_W - 105, 15);
    static final Box FIT = new Box(RIGHT_X, ADD_Y, 50, 15);
    static final Box ADD = new Box(RIGHT_X + 53, ADD_Y, RIGHT_W - 53, 15);

    private static final int ROW = 12;
    private static final int ROW_H = 11;
    static final Box NODE_BEFORE = new Box(RIGHT_X, TOP, 18, ROW_H);
    static final Box NODE_NUMBER = new Box(RIGHT_X + 19, TOP, 78, ROW_H);
    static final Box NODE_AFTER = new Box(RIGHT_X + 98, TOP, 18, ROW_H);
    static final Box NODE_INSERT = new Box(RIGHT_X + 120, TOP, 20, ROW_H);
    static final Box NODE_DELETE = new Box(RIGHT_X + 142, TOP, 20, ROW_H);
    /** What the stretch after the node is, and the number that goes with it. */
    static final Box SECTION_BEFORE = new Box(RIGHT_X, TOP + 5 * ROW, 12, ROW_H);
    static final Box SECTION = new Box(RIGHT_X + 13, TOP + 5 * ROW, 57, ROW_H);
    static final Box SECTION_AFTER = new Box(RIGHT_X + 71, TOP + 5 * ROW, 12, ROW_H);
    static final Box SETTING = new Box(RIGHT_X + 115, TOP + 5 * ROW, 17, ROW_H);

    static final Box FEWER_CARS = new Box(RIGHT_X, TOP, 16, 13);
    static final Box CARS = new Box(RIGHT_X + 17, TOP, 34, 13);
    static final Box MORE_CARS = new Box(RIGHT_X + 52, TOP, 16, 13);
    static final Box SUPPORTS = new Box(RIGHT_X + 71, TOP, 43, 13);
    static final Box READY_MADE = new Box(RIGHT_X + 117, TOP, RIGHT_W - 117, 13);

    private static final int PAINT_ROW = 10;
    private static final int SWATCH = 8;
    private static final int PAINT_X = RIGHT_X + RIGHT_W - Livery.PAINTS * SWATCH;

    private DesignerLayout() {
    }

    /** The row under the picture: undo, redo, remove last, discard, test, build. */
    static Box action(int i) {
        int y = VIEW.y + VIEW.h + 3;
        return i < 4 ? new Box(LEFT_X + i * 20, y, 18, 16) : i == 4 ? new Box(LEFT_X + 80, y, 46, 16)
                : new Box(LEFT_X + 128, y, LEFT_W - 128, 16);
    }

    static Box readyMade(int i) {
        return new Box(VIEW.x + 6 + i % 2 * (READY_W + 4), 74 + i / 2 * (READY_H + 1), READY_W, READY_H);
    }

    static Box tab(int i) {
        return new Box(RIGHT_X + i * 41, 6, 39, 15);
    }

    static Box part(int i) {
        return new Box(RIGHT_X + i % PARTS_A_ROW * PART, TOP + i / PARTS_A_ROW * PART, PART, PART);
    }

    /** The buttons that change the size: two on each side of the number. */
    static Box size(int i) {
        return new Box(RIGHT_X + (i < 2 ? i * 19 : 65 + (i - 2) * 19), SIZE_Y, 18, 15);
    }

    static Box move(int i) {
        return new Box(RIGHT_X + i * 27, TOP + ROW, i == 5 ? 27 : 26, ROW_H);
    }

    /** What a row of steps changes: turn, slope or lean. */
    static Box turn(int row) {
        return new Box(RIGHT_X, TOP + (2 + row) * ROW, 34, ROW_H);
    }

    static Box step(int row, int i) {
        return new Box(RIGHT_X + (i < 3 ? 35 + i * 16 : 114 + (i - 3) * 16), TOP + (2 + row) * ROW, 16, ROW_H);
    }

    static Box turnValue(int row) {
        return new Box(RIGHT_X + 84, TOP + (2 + row) * ROW, 29, ROW_H);
    }

    /** The four middle steps, two on each side of the number. */
    static Box setting(int i) {
        return new Box(RIGHT_X + (i < 2 ? 86 + i * 14 : 134 + (i - 2) * 14), TOP + 5 * ROW, 14, ROW_H);
    }

    static Box family(int i) {
        return new Box(RIGHT_X + i % 4 * 41, TOP + i / 4 * 20, 39, 18);
    }

    static Box coat(int row) {
        return new Box(RIGHT_X, TOP + 42 + row * PAINT_ROW, PAINT_X - RIGHT_X - 1, PAINT_ROW - 2);
    }

    static Box paint(int row, int i) {
        return new Box(PAINT_X + i * SWATCH, TOP + 42 + row * PAINT_ROW, SWATCH - 1, PAINT_ROW - 2);
    }

    static Box rating(int i) {
        return new Box(RIGHT_X, TOP + 16 + i * 9, RIGHT_W, 8);
    }

    /** Six numbers in two columns. */
    static Box fact(int i) {
        return new Box(RIGHT_X + i % 2 * 83, TOP + 44 + i / 2 * 9, 79, 8);
    }

    /** What is needed of a material, above the slots it goes into. */
    static Box bill(int i) {
        return new Box(RIGHT_X + i * 54, 96, 54, 15);
    }
}
