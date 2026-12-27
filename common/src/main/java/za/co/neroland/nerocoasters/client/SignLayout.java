package za.co.neroland.nerocoasters.client;

import java.util.ArrayList;
import java.util.List;
import java.util.function.ToIntFunction;

import org.jetbrains.annotations.Nullable;

import za.co.neroland.nerocoasters.client.screen.TextFit;
import za.co.neroland.nerocoasters.ride.RideStatus;

/**
 * Where the words of a Ride Sign go on its face. Places are in pixels of a block, sixteen to a block, from the face's
 * top left corner. Plain Java.
 */
final class SignLayout {

    /** The face is this large. */
    static final float WIDE = 14;
    static final float HIGH = 12;
    /** Height of a letter of Minecraft's font. */
    static final int LETTER = 8;
    private static final float EDGE = 0.6F;

    static final int LIME = 0xFFC8F02E;
    static final int TEXT = 0xFFF1F4EA;
    static final int SUBTLE = 0xFFA3AB9B;
    static final int WARN = 0xFFFFBC42;
    static final int DANGER = 0xFFFF6B5E;

    /** One word or line: its top left corner and how large a pixel of the font is. */
    record Line(String text, float x, float y, float size, int colour) {
    }

    /**
     * What is written, already in the reader's language.
     *
     * @param ratings the three ratings, and {@code names} what they are called
     * @param banner  in place of price and wait while the ride does not run, or null
     * @param broken  whether that is because something is wrong with it
     */
    record Words(String name, String kind, List<String> names, List<String> ratings, String price, String waiting,
            @Nullable String banner, boolean broken) {
    }

    private SignLayout() {
    }

    /** The last part of the key of what is said in place of price and wait; null while guests can ride. */
    static @Nullable String banner(RideStatus status) {
        return switch (status) {
            case BOARDING, RUNNING -> null;
            case CLOSED, STOPPED -> "closed";
            case NO_CIRCUIT, NO_STATION, NO_CARS, PLANNING, BUILDING -> "building";
            case TOO_SLOW, BROKEN, NO_POWER, STALLED -> "broken";
        };
    }

    static List<Line> lines(Words words, ToIntFunction<String> width) {
        List<Line> out = new ArrayList<>();
        middle(out, words.name(), 0, WIDE, 0.6F, 0.21F, LIME, width);
        middle(out, words.kind(), 0, WIDE, 2.7F, 0.13F, SUBTLE, width);
        float column = (WIDE - 2 * EDGE) / 3;
        for (int i = 0; i < 3; i++) {
            middle(out, words.names().get(i), EDGE + i * column, column, 4.5F, 0.085F, SUBTLE, width);
            middle(out, words.ratings().get(i), EDGE + i * column, column, 5.4F, 0.2F, TEXT, width);
        }
        if (words.banner() != null) {
            middle(out, words.banner(), 0, WIDE, 8.6F, 0.24F, words.broken() ? DANGER : WARN, width);
        } else {
            middle(out, words.price(), 0, WIDE, 7.7F, 0.17F, TEXT, width);
            middle(out, words.waiting(), 0, WIDE, 9.7F, 0.17F, LIME, width);
        }
        return out;
    }

    /** One line in the middle of a box, smaller or cut when it is too long. */
    private static void middle(List<Line> out, String text, float x, float room, float y, float size, int colour,
            ToIntFunction<String> width) {
        float inside = room - 2 * EDGE * Math.min(1, room / WIDE);
        TextFit.Fit fit = TextFit.fit(text, (int) (inside / size), 1, width);
        float drawn = size * fit.scale();
        float wide = width.applyAsInt(fit.text()) * drawn;
        out.add(new Line(fit.text(), x + (room - wide) / 2, y + LETTER * (size - drawn) / 2, drawn, colour));
    }
}
