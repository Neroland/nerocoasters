package za.co.neroland.nerocoasters.client.screen;

import java.util.Arrays;

import net.minecraft.client.gui.GuiGraphicsExtractor;

import za.co.neroland.nerocoasters.design.Part;
import za.co.neroland.nerocoasters.track.Section;

/** Little line drawings for buttons, 16 pixels wide and high, drawn from rectangles. */
final class Glyph {

    static final int SIZE = 16;

    static final Glyph UNDO = of("6,2 2,6 6,10", "2,6 10,6 13,8 13,11 10,13 6,13");
    static final Glyph REDO = of("9,2 13,6 9,10", "13,6 5,6 2,8 2,11 5,13 9,13");
    static final Glyph REMOVE_LAST = of("1,8 7,8", "9,5 14,11", "14,5 9,11");
    static final Glyph DISCARD = of("2,4 13,4", "6,4 6,2 9,2 9,4", "3,4 4,13 11,13 12,4", "6,7 6,11", "9,7 9,11");

    private static final Glyph[] PARTS = parts();
    private static final Glyph[] SECTIONS = sections();

    /** The pixels of each row, the left one the lowest bit. */
    private final int[] rows;

    private Glyph(int[] rows) {
        this.rows = rows;
    }

    /** The shape of {@code part}, the train going to the right. */
    static Glyph of(Part part) {
        return PARTS[part.ordinal()];
    }

    /** What a stretch of track does, the train going to the right. */
    static Glyph section(Section section) {
        return SECTIONS[section.ordinal()];
    }

    private static Glyph[] sections() {
        Glyph[] out = new Glyph[Section.values().length];
        for (Section section : Section.values()) {
            out[section.ordinal()] = drawing(section);
        }
        return out;
    }

    private static Glyph drawing(Section section) {
        return switch (section) {
            case TRACK -> of("1,6 14,6", "1,10 14,10", "3,6 3,10", "8,6 8,10", "13,6 13,10");
            case STATION -> of(Part.STATION);
            case LIFT -> of(Part.LIFT_HILL);
            case BRAKE -> of(Part.BRAKES);
            case CABLE -> of("1,14 4,14 11,7 14,7", "2,12 9,4", "10,1 12,1 13,2 13,4 12,5 10,5 9,4 9,2 10,1", "11,3 11,3");
            case LAUNCH -> of("1,14 14,14", "2,3 6,7 2,11", "6,3 10,7 6,11", "10,3 14,7 10,11");
            case BOOSTER -> of("1,5 14,5", "3,7 5,7 6,8 6,10 5,11 3,11 2,10 2,8 3,7", "4,9 4,9",
                    "10,7 12,7 13,8 13,10 12,11 10,11 9,10 9,8 10,7", "11,9 11,9");
            case BLOCK -> of("1,13 14,13", "2,8 2,12", "6,8 6,12", "12,6 12,12", "10,1 14,1 14,6 10,6 10,1", "12,3 12,4");
            case PAUSE -> of("1,13 14,13", "4,3 4,10", "5,3 5,10", "10,3 10,10", "11,3 11,10");
            case DROP -> of("1,2 9,2", "5,4 5,11", "2,8 5,11 8,8", "1,14 14,14", "12,1 12,12", "14,1 14,12");
            case TURNTABLE -> of("5,1 10,1 14,5 14,10 10,14 5,14 1,10 1,5 5,1", "3,6 12,6", "3,9 12,9");
            case TRANSFER -> of("1,2 14,2", "1,4 14,4", "1,11 14,11", "1,13 14,13", "4,5 4,10", "11,5 11,10", "7,6 7,9");
            case SPUR -> of("1,11 13,11", "14,7 14,14", "13,7 13,14", "1,3 3,3 9,10");
        };
    }

    private static Glyph[] parts() {
        Glyph[] out = new Glyph[Part.values().length];
        for (Part part : Part.values()) {
            out[part.ordinal()] = switch (part) {
                case STRAIGHT -> of("1,8 14,8");
                case STATION -> of("1,11 14,11", "2,5 13,5", "4,5 4,11", "11,5 11,11", "1,13 14,13");
                case LIFT_HILL -> of("1,13 3,13 12,3 14,3", "4,9 4,8", "7,6 7,5", "10,3 10,2");
                case DROP -> of("1,3 3,3 5,4 10,12 12,13 14,13");
                case TURN -> of("3,14 3,9 4,6 6,4 9,3 14,3", "11,1 14,3 11,5");
                case OVERBANK -> of("2,12 8,12 11,11 13,8 13,6 11,4 8,3 2,3", "4,1 2,3 4,5");
                case HILL -> of("1,13 3,12 5,8 7,5 8,5 10,8 12,12 14,13");
                case LOOP -> of("1,13 8,13 11,12 13,9 13,6 11,3 9,2 6,2 4,3 2,6 2,8 4,11 7,13 14,13");
                case CORKSCREW -> of("1,12 4,11 6,7 7,4 9,3 10,5 9,8 7,8 6,6 7,4", "9,8 11,11 14,12");
                case ZERO_G_ROLL -> of("1,13 3,11 6,6 8,4 10,6 12,11 14,13", "4,3 7,1", "9,1 12,3", "8,7 8,10");
                case HEARTLINE_ROLL -> of("1,8 4,5 7,8 10,11 13,8", "1,8 4,11 7,8 10,5 13,8", "13,8 14,8");
                case IMMELMANN -> of("1,13 7,13 10,12 12,9 12,6 10,3 7,2 2,2", "4,0 2,2 4,4");
                case DIVE_LOOP -> of("1,2 7,2 10,3 12,6 12,9 10,12 7,13 2,13", "4,11 2,13 4,15");
                case COBRA_ROLL -> of("1,14 3,10 3,5 5,2 7,4 7,7 8,7 8,4 10,2 12,5 12,10 14,14");
                case HELIX -> of("2,3 7,1 12,3 13,5 8,7 3,8 2,10 7,12 12,10 13,8", "7,12 13,14");
                case TOP_HAT -> of("1,14 4,14 5,12 5,4 6,2 9,2 10,4 10,12 11,14 14,14");
                case BRAKES -> of("1,11 14,11", "4,4 4,9", "8,4 8,9", "12,4 12,9");
                case FINISH -> of("4,14 4,1", "4,1 13,1 13,8 4,8", "7,1 7,8", "10,1 10,8", "4,4 13,4");
                case CABLE_LIFT -> drawing(Section.CABLE);
                case LAUNCH -> drawing(Section.LAUNCH);
                case BOOSTER -> drawing(Section.BOOSTER);
                case BLOCK_BRAKE -> drawing(Section.BLOCK);
                case HOLDING_BRAKE -> drawing(Section.PAUSE);
                case DROP_TRACK -> drawing(Section.DROP);
                case TURNTABLE -> drawing(Section.TURNTABLE);
                case TRANSFER -> drawing(Section.TRANSFER);
                case SPUR -> drawing(Section.SPUR);
            };
        }
        return out;
    }

    /** Lines through points, each written as "x,y x,y ...". */
    static Glyph of(String... lines) {
        int[] rows = new int[SIZE];
        for (String line : lines) {
            int[] last = null;
            for (String point : line.split(" ")) {
                int[] next = Arrays.stream(point.split(",")).mapToInt(Integer::parseInt).toArray();
                stroke(rows, last == null ? next : last, next);
                last = next;
            }
        }
        return new Glyph(rows);
    }

    private static void stroke(int[] rows, int[] from, int[] to) {
        int steps = Math.max(Math.abs(to[0] - from[0]), Math.abs(to[1] - from[1]));
        for (int i = 0; i <= steps; i++) {
            double t = steps == 0 ? 0 : (double) i / steps;
            int x = (int) Math.round(from[0] + (to[0] - from[0]) * t);
            int y = (int) Math.round(from[1] + (to[1] - from[1]) * t);
            rows[y] |= 1 << x;
        }
    }

    boolean at(int x, int y) {
        return (rows[y] >> x & 1) != 0;
    }

    void draw(GuiGraphicsExtractor graphics, int x, int y, int color) {
        for (int row = 0; row < SIZE; row++) {
            for (int from = 0; from < SIZE; from++) {
                int to = from;
                while (to < SIZE && at(to, row)) {
                    to++;
                }
                if (to > from) {
                    graphics.fill(x + from, y + row, x + to, y + row + 1, color);
                    from = to;
                }
            }
        }
    }
}
