package za.co.neroland.nerocoasters.client.screen;

import java.util.ArrayList;
import java.util.List;

import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.network.chat.Component;
import net.minecraft.world.inventory.Slot;

import za.co.neroland.nerocoasters.client.screen.DesignerLayout.Box;
import za.co.neroland.nerocoasters.flat.FlatKind;
import za.co.neroland.nerocoasters.menu.DeskMenu;
import za.co.neroland.nerocoasters.music.Music;
import za.co.neroland.nerocoasters.music.SongReader;

/** The third page of a Control Desk: what plays on board, and the slot a song is copied from. */
final class MusicPage {

    private static final String KEY = "nerocoasters.desk.music";

    private final DeskScreen screen;
    private final DeskMenu menu;
    private final List<Flat.Push> choices = new ArrayList<>();
    private Flat.Push copy;

    MusicPage(DeskScreen screen, DeskMenu menu) {
        this.screen = screen;
        this.menu = menu;
    }

    private static Component say(String key, Object... args) {
        return Component.translatable(KEY + key, args);
    }

    /** What a choice is called. */
    private static Component name(int choice) {
        return switch (choice) {
            case Music.OWN -> say(".organ");
            case Music.OFF -> say(".off");
            case Music.SONG -> say(".song");
            default -> Component.translatable("nerocoasters.tune." + (choice - Music.TUNE));
        };
    }

    private static Component hover(int choice) {
        return switch (choice) {
            case Music.OWN -> say(".organ.hover");
            case Music.OFF -> say(".off.hover");
            case Music.SONG -> say(".song.hover");
            default -> say(".tune.hover");
        };
    }

    void build() {
        choices.clear();
        for (int choice = 0; choice < Music.CHOICES; choice++) {
            int button = DeskMenu.BUTTON_MUSIC + choice;
            choices.add(screen.own(DeskLayout.music(choice), Flat.Kind.PLAIN, name(choice), hover(choice),
                    () -> screen.press(button)));
        }
        copy = screen.own(DeskLayout.COPY, Flat.Kind.MAIN, say(".copy"), say(".copy.hover"),
                () -> screen.press(DeskMenu.BUTTON_COPY));
        screen.readingAt(DeskLayout.DISK).say(say(".disk.hover"));
    }

    void refresh(boolean here) {
        menu.showMusic(here);
        boolean organ = menu.flat() && menu.kind() == FlatKind.CAROUSEL;
        int now = menu.value(DeskMenu.MUSIC);
        // Only a carousel has music of its own; every other ride is silent as it was built.
        now = now == Music.OWN && !organ ? Music.OFF : now;
        for (int choice = 0; choice < choices.size(); choice++) {
            Flat.Push push = choices.get(choice);
            push.there(here && (choice != Music.OWN || organ));
            push.show(menu.active(DeskMenu.BUTTON_MUSIC + choice), menu.is(DeskMenu.RIDE) && choice == now);
        }
        choices.get(Music.SONG).say(say(menu.value(DeskMenu.SONG_NOTES) > 0 ? ".song.hover" : ".song.none"));
        copy.show(menu.active(DeskMenu.BUTTON_COPY), false);
    }

    void plates(GuiGraphicsExtractor graphics, int x, int y) {
        menu.slots.stream().filter(Slot::isActive)
                .forEach(slot -> Flat.well(graphics, x + slot.x - 1, y + slot.y - 1, 18, 18));
    }

    void paint(GuiGraphicsExtractor graphics, Font font) {
        caption(graphics, font, say(""), DeskLayout.caption(DeskLayout.music(Music.TUNE)));
        caption(graphics, font, say(".disk"), DeskLayout.DISK);
        int notes = menu.value(DeskMenu.SONG_NOTES);
        int seconds = menu.value(DeskMenu.SONG_SECONDS);
        text(graphics, font, notes == 0 ? say(".empty")
                : say(".kept", DeskScreen.count(notes), seconds / 60 + ":" + (seconds % 60 < 10 ? "0" : "") + seconds % 60),
                DeskLayout.KEPT, Flat.TEXT);
        int said = menu.value(DeskMenu.SONG_SAID);
        if (said > 0) {
            SongReader.Said told = SongReader.Said.byNumber(said - 1);
            boolean good = told == SongReader.Said.COPIED;
            text(graphics, font, Component.translatable(told.key()), DeskLayout.SAID, good ? Flat.GOOD : Flat.WARN);
        }
    }

    private static void caption(GuiGraphicsExtractor graphics, Font font, Component text, Box at) {
        Flat.caption(graphics, font, text, at.x(), at.y(), at.w(), Flat.Align.LEFT);
    }

    private static void text(GuiGraphicsExtractor graphics, Font font, Component text, Box at, int colour) {
        Flat.text(graphics, font, text.getString(), at.x(), at.y(), at.w(), colour, Flat.Align.LEFT);
    }
}
