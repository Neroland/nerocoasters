package za.co.neroland.nerocoasters.client.screen;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import java.util.function.ToIntFunction;

import org.junit.jupiter.api.Test;

class TextFitTest {

    /** Every letter is six wide, as most are in the game. */
    private static final ToIntFunction<String> WIDTH = text -> text.length() * 6;

    @Test
    void textShrinksBeforeItIsCut() {
        assertEquals(new TextFit.Fit("Station", 1), TextFit.fit("Station", 42, 1, WIDTH));
        TextFit.Fit smaller = TextFit.fit("Station", 36, 1, WIDTH);
        assertEquals("Station", smaller.text());
        assertTrue(smaller.scale() < 1 && WIDTH.applyAsInt(smaller.text()) * smaller.scale() <= 36.01);
        TextFit.Fit cut = TextFit.fit("Emergency stop", 45, 1, WIDTH);
        assertEquals("Emergen...", cut.text());
        assertEquals(TextFit.SMALLEST, cut.scale());
    }

    @Test
    void linesBreakAtSpacesAndTheLastOneIsCut() {
        assertEquals(List.of("one two", "three"), TextFit.lines("one two three", 48, 2, WIDTH));
        assertEquals(List.of("one two", "three..."), TextFit.lines("one two three four", 48, 2, WIDTH));
        assertEquals(List.of("one"), TextFit.lines(" one ", 48, 2, WIDTH));
    }
}
