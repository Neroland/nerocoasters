package za.co.neroland.nerocoasters.client.screen;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import org.junit.jupiter.api.Test;

import za.co.neroland.nerocoasters.client.screen.DesignerLayout.Box;
import za.co.neroland.nerocoasters.design.Part;
import za.co.neroland.nerocoasters.design.Presets;
import za.co.neroland.nerocoasters.menu.DesignerData;
import za.co.neroland.nerocoasters.menu.DesignerMenu;
import za.co.neroland.nerocoasters.menu.NodeMenu;
import za.co.neroland.nerocoasters.ride.Family;
import za.co.neroland.nerocoasters.ride.Livery;
import za.co.neroland.nerocoasters.track.Section;

/** Everything on the Ride Designer's screen has its own place on the panel, whichever tab is open. */
class DesignerLayoutTest {

    private static List<Box> always() {
        List<Box> out = new ArrayList<>(List.of(DesignerLayout.PROBLEM, DesignerLayout.PROGRESS, DesignerLayout.STATUS,
                DesignerLayout.REPAIRS, DesignerLayout.TAKE_CART, DesignerLayout.FINISH_NOW));
        for (int i = 0; i < 6; i++) {
            out.add(DesignerLayout.action(i));
        }
        for (int i = 0; i < 5; i++) {
            out.add(DesignerLayout.tab(i));
        }
        for (int i = 0; i < 3; i++) {
            out.add(DesignerLayout.bill(i));
        }
        // The slots with their edges, and the title.
        out.add(new Box(DesignerMenu.STOCK_X, DesignerMenu.STOCK_Y - 1, 162, 38));
        out.add(new Box(DesignerMenu.INVENTORY_X, DesignerMenu.INVENTORY_Y - 1, 162, 77));
        out.add(new Box(PanelScreen.PAD, 8, DesignerLayout.WIDTH / 2, 9));
        return out;
    }

    private static void apart(List<Box> boxes) {
        for (int i = 0; i < boxes.size(); i++) {
            Box box = boxes.get(i);
            assertTrue(box.w() > 0 && box.h() > 0 && box.x() >= 8 && box.y() >= 3
                    && box.x() + box.w() <= DesignerLayout.WIDTH - 8 && box.y() + box.h() <= DesignerLayout.HEIGHT - 5,
                    box + " leaves the panel");
            for (int j = i + 1; j < boxes.size(); j++) {
                assertFalse(box.touches(boxes.get(j)), box + " lies on " + boxes.get(j));
            }
        }
    }

    @Test
    void theCardsAreApart() {
        List<Box> all = always();
        all.add(DesignerLayout.VIEW);
        for (Part part : Part.values()) {
            all.add(DesignerLayout.part(part.ordinal()));
        }
        for (int i = 0; i < DesignerData.SIZE_STEPS.length; i++) {
            all.add(DesignerLayout.size(i));
        }
        all.addAll(List.of(DesignerLayout.SIZE_VALUE, DesignerLayout.SIDE, DesignerLayout.FIT, DesignerLayout.ADD));
        apart(all);
    }

    @Test
    void theNodeSettingsAreApart() {
        List<Box> all = always();
        all.addAll(List.of(DesignerLayout.VIEW, DesignerLayout.NODE_BEFORE, DesignerLayout.NODE_NUMBER,
                DesignerLayout.NODE_AFTER, DesignerLayout.NODE_INSERT, DesignerLayout.NODE_DELETE));
        for (int i = 0; i < 6; i++) {
            all.add(DesignerLayout.move(i));
        }
        for (int row = 0; row < 3; row++) {
            all.add(DesignerLayout.turn(row));
            all.add(DesignerLayout.turnValue(row));
            for (int i = 0; i < NodeMenu.STEPS.length; i++) {
                all.add(DesignerLayout.step(row, i));
            }
        }
        all.addAll(List.of(DesignerLayout.SECTION, DesignerLayout.SETTING));
        for (int i = 0; i < 4; i++) {
            all.add(DesignerLayout.setting(i));
        }
        apart(all);
    }

    @Test
    void theKindsOfTrackAreInThePicture() {
        List<Box> all = always();
        for (Section section : Section.values()) {
            Box box = SectionChoice.at(DesignerLayout.VIEW, section.ordinal());
            all.add(box);
            assertTrue(DesignerLayout.VIEW.holds(box.x(), box.y()));
            assertTrue(DesignerLayout.VIEW.holds(box.x() + box.w() - 1, box.y() + box.h() - 1), section.id());
        }
        apart(all);
        assertTrue(Section.values().length <= SectionChoice.COLUMNS * SectionChoice.ROWS);
    }

    @Test
    void theRidesNumbersAreApart() {
        List<Box> all = always();
        all.addAll(List.of(DesignerLayout.VIEW, DesignerLayout.FEWER_CARS, DesignerLayout.CARS,
                DesignerLayout.MORE_CARS, DesignerLayout.SUPPORTS, DesignerLayout.READY_MADE,
                DesignerLayout.FEWER_TRAINS, DesignerLayout.TRAINS, DesignerLayout.MORE_TRAINS));
        for (int i = 0; i < 3; i++) {
            all.add(DesignerLayout.rating(i));
        }
        for (int i = 0; i < 6; i++) {
            all.add(DesignerLayout.fact(i));
        }
        apart(all);
    }

    @Test
    void blueprintsAndCodesAreApart() {
        List<Box> all = always();
        all.addAll(List.of(DesignerLayout.VIEW, DesignerLayout.BLUEPRINT, DesignerLayout.SAVE, DesignerLayout.LOAD,
                DesignerLayout.COPY, DesignerLayout.PASTE, DesignerLayout.WHOLE, DesignerLayout.TURN_LEFT,
                DesignerLayout.TURN_RIGHT));
        for (int i = 0; i < 6; i++) {
            all.add(DesignerLayout.shift(i));
        }
        apart(all);
    }

    @Test
    void theKindsAndPaintsAreApart() {
        List<Box> all = always();
        all.add(DesignerLayout.VIEW);
        for (Family family : Family.values()) {
            all.add(DesignerLayout.family(family.ordinal()));
        }
        for (Livery.Coat coat : Livery.Coat.values()) {
            all.add(DesignerLayout.coat(coat.ordinal()));
            for (int paint = 0; paint < Livery.PAINTS; paint++) {
                all.add(DesignerLayout.paint(coat.ordinal(), paint));
            }
        }
        apart(all);
    }

    @Test
    void theFirstChoicesAreInThePicture() {
        List<Box> all = always();
        all.add(DesignerLayout.START);
        all.add(DesignerLayout.OR);
        for (int i = 0; i < Presets.IDS.size(); i++) {
            Box box = DesignerLayout.readyMade(i);
            all.add(box);
            assertTrue(DesignerLayout.VIEW.holds(box.x() + box.w() - 1, box.y() + box.h() - 1));
        }
        apart(all);
    }

    @Test
    void everyPartHasItsOwnDrawing() {
        Set<String> seen = new HashSet<>();
        for (Part part : Part.values()) {
            assertTrue(seen.add(drawing(Glyph.of(part))), part + " looks like another");
        }
        seen.clear();
        for (Section section : Section.values()) {
            assertTrue(seen.add(drawing(Glyph.section(section))), section + " looks like another");
        }
    }

    private static String drawing(Glyph glyph) {
        StringBuilder drawing = new StringBuilder();
        for (int y = 0; y < Glyph.SIZE; y++) {
            for (int x = 0; x < Glyph.SIZE; x++) {
                drawing.append(glyph.at(x, y) ? '#' : '.');
            }
            drawing.append('\n');
        }
        assertTrue(drawing.chars().filter(dot -> dot == '#').count() >= 14, "hardly there:\n" + drawing);
        return drawing.toString();
    }
}
