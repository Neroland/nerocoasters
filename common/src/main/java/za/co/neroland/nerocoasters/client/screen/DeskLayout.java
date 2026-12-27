package za.co.neroland.nerocoasters.client.screen;

import za.co.neroland.nerocoasters.client.screen.DesignerLayout.Box;

/** Where the tabs of a Control Desk, everything on its second one and what only a flat ride has on the first are, from the panel's corner. Plain Java. */
final class DeskLayout {

    static final int WIDTH = 256;
    static final int HEIGHT = 236;
    static final int X = PanelScreen.PAD;
    static final int INNER = WIDTH - 2 * X;
    private static final int GAP = 4;
    private static final int HALF = (INNER - GAP) / 2;
    private static final int TAB_W = 44;
    /** How tall the small line above a field is. */
    private static final int CAPTION = 8;

    /** What the viewer may do here, between the title and the tabs. */
    static final Box RIGHTS = new Box(100, 8, 54, 8);

    /** The picture of a flat ride, and its name beside it. */
    static final Box PICTURE = new Box(X, 102, 62, 39);
    static final Box KIND = new Box(X + 68, 112, INNER - 68, 18);

    private static final int NAME_Y = 29;
    static final Box NAME = new Box(X, NAME_Y, INNER - 60, 16);
    static final Box RENAME = new Box(X + INNER - 56, NAME_Y, 56, 16);

    private static final int STEPS_Y = 57;
    private static final int STEP_W = 18;
    static final Box CHEAPER = new Box(X, STEPS_Y, STEP_W, 16);
    static final Box PRICE = new Box(X + STEP_W + 1, STEPS_Y, HALF - 2 * STEP_W - 2, 16);
    static final Box DEARER = new Box(X + HALF - STEP_W, STEPS_Y, STEP_W, 16);
    static final Box SOONER = new Box(X + HALF + GAP, STEPS_Y, STEP_W, 16);
    static final Box EVERY = new Box(SOONER.x() + STEP_W + 1, STEPS_Y, HALF - 2 * STEP_W - 2, 16);
    static final Box LATER = new Box(X + INNER - STEP_W, STEPS_Y, STEP_W, 16);

    private static final int TOTALS_Y = 77;
    private static final int TOTAL_W = (HALF - GAP) / 2;
    static final Box MOBS = new Box(X, TOTALS_Y, HALF, 20);
    static final Box RUNS = new Box(X + HALF + GAP, TOTALS_Y, TOTAL_W, 20);
    static final Box GUESTS = new Box(X + INNER - TOTAL_W, TOTALS_Y, TOTAL_W, 20);

    /** How many players of a list are shown at once. */
    static final int ROWS = 8;
    private static final int LISTS_Y = 114;
    private static final int ROW_H = 14;

    private DeskLayout() {
    }

    static Box tab(int i) {
        return new Box(WIDTH - X - (2 - i) * TAB_W - (1 - i) * 2, 4, TAB_W, 14);
    }

    /** The small line above {@code field}. */
    static Box caption(Box field) {
        return new Box(field.x(), field.y() - CAPTION, field.w(), 7);
    }

    /** The heading of the list of operators (0) or of the players near the desk (1). */
    static Box heading(int list) {
        return new Box(X + list * (HALF + GAP), LISTS_Y - 11, HALF - STEP_W - 2, 9);
    }

    /** Shows the next few of a list. */
    static Box next(int list) {
        return new Box(X + list * (HALF + GAP) + HALF - STEP_W, LISTS_Y - 12, STEP_W, 11);
    }

    static Box person(int list, int row) {
        return new Box(X + list * (HALF + GAP), LISTS_Y + row * ROW_H, HALF - STEP_W - 1, ROW_H - 1);
    }

    static Box act(int list, int row) {
        return new Box(X + list * (HALF + GAP) + HALF - STEP_W, LISTS_Y + row * ROW_H, STEP_W, ROW_H - 1);
    }

    /** The first row shown on {@code page} of a list of {@code size}; behind the last page comes the first. */
    static int first(int page, int size) {
        int pages = Math.max(1, (size + ROWS - 1) / ROWS);
        return page % pages * ROWS;
    }
}
