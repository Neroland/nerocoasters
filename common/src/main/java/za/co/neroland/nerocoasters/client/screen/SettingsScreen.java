package za.co.neroland.nerocoasters.client.screen;

import java.util.EnumMap;
import java.util.Map;

import org.jetbrains.annotations.Nullable;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

import za.co.neroland.nerocoasters.client.RideSettings;
import za.co.neroland.nerocoasters.client.RideSettings.Option;

/** How this player likes to ride: one switch for each of their {@link RideSettings}, and how loud its music is. */
public final class SettingsScreen extends FlatScreen {

    private static final int WIDE = 236;
    private static final int FIRST = 24;
    private static final int ROW = 22;
    private static final int HIGH = FIRST + (Option.values().length + 1) * ROW + 42;

    private final Map<Option, Flat.Push> switches = new EnumMap<>(Option.class);

    private Flat.Push music;

    public SettingsScreen(@Nullable Screen parent) {
        super(Component.translatable("nerocoasters.settings.title"), parent, WIDE, HIGH);
    }

    /** Opens it over the game. */
    public static void open() {
        open(new SettingsScreen(null));
    }

    @Override
    protected void init() {
        super.init();
        int y = top() + FIRST;
        for (Option option : Option.values()) {
            String key = "nerocoasters.settings." + option.id();
            Flat.Push row = new Flat.Push(left() + PAD, y, WIDE - 2 * PAD, ROW - 4, Flat.Kind.SWITCH,
                    Component.translatable(key), Component.translatable(key + ".hover"), () -> flip(option));
            row.show(true, RideSettings.on(option));
            switches.put(option, addRenderableWidget(row));
            y += ROW;
        }
        music = addRenderableWidget(new Flat.Push(left() + PAD, y, WIDE - 2 * PAD, ROW - 4, Flat.Kind.PLAIN, loud(),
                Component.translatable("nerocoasters.settings.music.hover"), () -> {
                    RideSettings.changeMusic();
                    music.setMessage(loud());
                }));
        music.show(true, false);
        addRenderableWidget(new Flat.Push(left() + WIDE / 2 - 40, top() + HIGH - 24, 80, 16, Flat.Kind.MAIN,
                Component.translatable("nerocoasters.settings.done"), Component.translatable("nerocoasters.settings.done.hover"),
                this::onClose));
    }

    private static Component loud() {
        return Component.translatable("nerocoasters.settings.music", RideSettings.music() + "%");
    }

    private void flip(Option option) {
        RideSettings.change(option, !RideSettings.on(option));
        switches.get(option).show(true, RideSettings.on(option));
    }

    @Override
    protected void paint(GuiGraphicsExtractor graphics, int x, int y) {
        Flat.text(graphics, font, title.getString(), x + PAD, y + 8, WIDE - 2 * PAD, Flat.TEXT, Flat.Align.LEFT);
        Flat.caption(graphics, font, Component.translatable("nerocoasters.settings.mine"), x + PAD, y + HIGH - 38,
                WIDE - 2 * PAD, Flat.Align.MIDDLE);
    }
}
