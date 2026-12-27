package za.co.neroland.nerocoasters.client.screen;

import java.util.Locale;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;

import za.co.neroland.nerocoasters.menu.Names;
import za.co.neroland.nerocoasters.menu.PhotoBoothMenu;
import za.co.neroland.nerocoasters.ride.Family;

/** A Photo Booth: the player's own on-ride photos, each to take with their name on it or without. */
public class PhotoBoothScreen extends PanelScreen<PhotoBoothMenu> {

    static final int WIDTH = 256;
    static final int HEIGHT = 178;
    private static final int INNER = WIDTH - 2 * PAD;
    private static final int ROWS_Y = 32;
    private static final int ROW_H = 35;
    private static final int PLATE_H = 32;
    private static final int BUTTON_W = 62;
    private static final int BUTTON_H = 24;
    private static final int TEXT_W = INNER - 2 * BUTTON_W - 14;
    private static final int PRICE_W = 48;

    private final Flat.Push[] buttons = new Flat.Push[2 * PhotoBoothMenu.PHOTOS];

    public PhotoBoothScreen(PhotoBoothMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title, WIDTH, HEIGHT);
    }

    static int rowY(int photo) {
        return ROWS_Y + photo * ROW_H;
    }

    @Override
    protected void build() {
        for (int i = 0; i < buttons.length; i++) {
            boolean named = i < PhotoBoothMenu.BUTTON_PLAIN;
            String key = "nerocoasters.photo_booth." + (named ? "named" : "plain");
            buttons[i] = push(WIDTH - PAD - 4 - (named ? 2 * BUTTON_W + 3 : BUTTON_W),
                    rowY(i % PhotoBoothMenu.PHOTOS) + (PLATE_H - BUTTON_H) / 2, BUTTON_W, BUTTON_H, Flat.Kind.PLAIN,
                    Component.translatable(key), Component.translatable(key + ".hover"), i);
        }
    }

    @Override
    protected void refresh() {
        for (int i = 0; i < buttons.length; i++) {
            buttons[i].there(menu.has(i % PhotoBoothMenu.PHOTOS));
        }
    }

    private boolean none() {
        for (int i = 0; i < PhotoBoothMenu.PHOTOS; i++) {
            if (menu.has(i)) {
                return false;
            }
        }
        return true;
    }

    @Override
    protected void plates(GuiGraphicsExtractor graphics, int x, int y) {
        for (int i = 0; i < PhotoBoothMenu.PHOTOS; i++) {
            Flat.well(graphics, x + PAD, y + rowY(i), INNER, PLATE_H);
            if (menu.has(i)) {
                graphics.fill(x + PAD, y + rowY(i), x + PAD + 3, y + rowY(i) + PLATE_H, Flat.LIME);
            }
        }
    }

    @Override
    protected void paint(GuiGraphicsExtractor graphics) {
        boolean none = none();
        Flat.caption(graphics, font, Component.translatable("nerocoasters.photo_booth." + (none ? "none" : "hint")), PAD, 21,
                INNER, Flat.Align.LEFT);
        for (int i = 0; i < PhotoBoothMenu.PHOTOS; i++) {
            if (!menu.has(i)) {
                continue;
            }
            int y = rowY(i);
            int price = menu.value(i, PhotoBoothMenu.PRICE);
            Flat.text(graphics, font, Names.family(Family.byNumber(menu.value(i, PhotoBoothMenu.FAMILY))).getString(), PAD + 8,
                    y + 4, price > 0 ? TEXT_W - PRICE_W - 2 : TEXT_W, Flat.TEXT, Flat.Align.LEFT);
            if (price > 0) {
                Flat.text(graphics, font, Component.translatable("nerocoasters.desk.price.credits",
                        DeskScreen.count(price)).getString(), PAD + 8 + TEXT_W - PRICE_W, y + 4, PRICE_W, Flat.LIME,
                        Flat.Align.RIGHT);
            }
            Flat.caption(graphics, font, Component.translatable("nerocoasters.photo_booth.speed",
                    decimal(menu.value(i, PhotoBoothMenu.SPEED) / 10.0)), PAD + 8, y + 14, TEXT_W, Flat.Align.LEFT);
            Flat.caption(graphics, font, Component.translatable("nerocoasters.photo_booth.numbers",
                    decimal(menu.value(i, PhotoBoothMenu.FORCE) / 100.0), menu.value(i, PhotoBoothMenu.HEIGHT)), PAD + 8, y + 22,
                    TEXT_W, Flat.Align.LEFT);
        }
    }

    private static String decimal(double value) {
        return String.format(Locale.ROOT, "%.1f", value);
    }
}
