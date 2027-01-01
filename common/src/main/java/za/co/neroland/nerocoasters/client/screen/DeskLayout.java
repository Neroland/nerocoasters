package za.co.neroland.nerocoasters.client.screen;

import za.co.neroland.nerocoasters.client.screen.DesignerLayout.Box;
import za.co.neroland.nerocoasters.menu.DeskMenu;
import za.co.neroland.nerocoasters.music.Music;

/**
 * Where the tabs of a Control Desk, everything on the park and music pages and the picture of a flat ride are, from the
 * panel's corner. Plain Java.
 */
final class DeskLayout {

    static final int WIDTH = 256;
    static final int HEIGHT = 236;
    static final int X = PanelScreen.PAD;
    static final int INNER = WIDTH - 2 * X;
    private static final int GAP = 4;
    private static final int HALF = (INNER - GAP) / 2;
    private static final int TAB_W = 34;
    static final int TABS = 3;
    /** How tall the small line above a field is. */
    private static final int CAPTION = 8;

    /** What the viewer may do here, between the title and the tabs. */
    static final Box RIGHTS = new Box(99, 8, 42, 8);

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

    private static final int PHOTO_Y = 85;
    static final Box PHOTO_CHEAPER = new Box(X, PHOTO_Y, STEP_W, 16);
    static final Box PHOTO_PRICE = new Box(X + STEP_W + 1, PHOTO_Y, HALF - 2 * STEP_W - 2, 16);
    static final Box PHOTO_DEARER = new Box(X + HALF - STEP_W, PHOTO_Y, STEP_W, 16);
    static final Box MOBS = new Box(X + HALF + GAP, PHOTO_Y, HALF, 16);

    private static final int TOTALS_Y = 105;
    private static final int TOTAL_W = (INNER - 2 * GAP) / 3;
    static final Box RUNS = new Box(X, TOTALS_Y, TOTAL_W, 20);
    static final Box GUESTS = new Box(X + TOTAL_W + GAP, TOTALS_Y, TOTAL_W, 20);
    static final Box TAKINGS = new Box(X + INNER - TOTAL_W, TOTALS_Y, TOTAL_W, 20);

    /** How many players of a list are shown at once. */
    static final int ROWS = 6;
    private static final int LISTS_Y = 142;
    private static final int ROW_H = 14;

    /** Who is paid, in place of the lists' last row for an owner who can choose. */
    static final Box PAYEE = new Box(X, LISTS_Y + (ROWS - 1) * ROW_H, INNER, ROW_H - 1);

    private static final int MUSIC_Y = 30;
    private static final int MUSIC_H = 15;
    private static final int THIRD = (INNER - 2 * GAP) / 3;
    /** The line above the slot for a disk; the slot is at {@link DeskMenu#DISK_X}. */
    static final Box DISK = new Box(X, 104, 110, 8);
    static final Box COPY = new Box(X + 24, 115, 86, 16);
    static final Box KEPT = new Box(X + 116, 106, INNER - 116, 9);
    static final Box SAID = new Box(X + 116, 119, INNER - 116, 9);

    private DeskLayout() {
    }

    /** One of the choices of music, three in a row: the tunes first. */
    static Box music(int choice) {
        int place = choice >= Music.TUNE && choice < Music.SONG ? choice - Music.TUNE
                : Music.TUNES + (choice == Music.SONG ? 0 : choice == Music.OFF ? 1 : 2);
        return new Box(X + place % 3 * (THIRD + GAP), MUSIC_Y + place / 3 * (MUSIC_H + 2), THIRD, MUSIC_H);
    }

    static Box tab(int i) {
        return new Box(WIDTH - X - (TABS - i) * TAB_W - (TABS - 1 - i) * 2, 4, TAB_W, 14);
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

    /** How many players of a list are shown, {@code payee} while {@link #PAYEE} is. */
    static int rows(boolean payee) {
        return payee ? ROWS - 1 : ROWS;
    }

    /** The first row shown on {@code page} of a list of {@code size}, {@code rows} at once; behind the last page comes the first. */
    static int first(int page, int size, int rows) {
        int pages = Math.max(1, (size + rows - 1) / rows);
        return page % pages * rows;
    }
}
