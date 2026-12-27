package za.co.neroland.nerocoasters.client.screen;

import net.minecraft.network.chat.Component;

import za.co.neroland.nerocoasters.client.screen.DesignerLayout.Box;
import za.co.neroland.nerocoasters.track.Section;

/** Every kind of track to choose from in a grid, and how the number of each is written. */
final class SectionChoice {

    static final int COLUMNS = 2;
    static final int ROWS = 7;
    static final int ROW = 18;
    /** The height of the whole grid. */
    static final int HIGH = ROWS * ROW + 1;

    private SectionChoice() {
    }

    /** Where choice {@code i} is on {@code area}, one column after the other. */
    static Box at(Box area, int i) {
        int wide = (area.w() - 3) / COLUMNS;
        return new Box(area.x() + 1 + i / ROWS * (wide + 1), area.y() + 1 + i % ROWS * ROW, wide, ROW - 1);
    }

    static Component name(Section section) {
        return Component.translatable("nerocoasters.section." + section.id());
    }

    static Component hover(Section section) {
        return name(section).copy().append("\n").append(Component.translatable("nerocoasters.section.hover." + section.id()));
    }

    /** The number a section works with and its unit; a dash for a section without one. */
    static Component number(Section section, int value) {
        if (!section.adjustable()) {
            return Component.literal("-");
        }
        return section == Section.BRAKE && value == 0 ? Component.translatable("nerocoasters.unit.crawl")
                : Component.translatable("nerocoasters.unit." + unit(section), value);
    }

    static String unit(Section section) {
        return switch (section) {
            case PAUSE -> "time";
            case DROP -> "depth";
            case TURNTABLE -> "angle";
            default -> "speed";
        };
    }
}
