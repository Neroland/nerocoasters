package za.co.neroland.nerocoasters.client.screen;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;

import za.co.neroland.nerocoasters.block.Burner;
import za.co.neroland.nerocoasters.block.RideGeneratorBlockEntity;
import za.co.neroland.nerocoasters.menu.GeneratorMenu;

/** A Ride Generator: its fuel, its fire and the energy it holds. */
public class GeneratorScreen extends PanelScreen<GeneratorMenu> {

    private static final int WIDTH = 176;
    private static final int HEIGHT = 178;
    private static final int FLAME_X = GeneratorMenu.FUEL_X + 1;
    private static final int FLAME_Y = GeneratorMenu.FUEL_Y - 19;
    private static final int FLAME_H = 14;
    private static final int BAR_X = 58;
    private static final int BAR_Y = 46;
    private static final int BAR_W = WIDTH - PAD - BAR_X;
    private static final int BAR_H = 16;
    /** The flame's outline: how far each row reaches from its middle, top row first. */
    private static final int[] FLAME = {1, 1, 2, 2, 3, 4, 4, 5, 6, 6, 6, 6, 5, 3};

    private Flat.Reading fire;
    private Flat.Reading energy;

    public GeneratorScreen(GeneratorMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title, WIDTH, HEIGHT);
    }

    @Override
    protected void build() {
        fire = reading(FLAME_X, FLAME_Y, FLAME_H, FLAME_H);
        energy = reading(BAR_X, BAR_Y, BAR_W, BAR_H);
    }

    @Override
    protected void refresh() {
        fire.say(menu.fire() > 0 ? Component.translatable("nerocoasters.generator.burning", Burner.MAKES)
                : Component.translatable("nerocoasters.generator.out"));
        energy.say(Component.translatable("nerocoasters.generator.energy.hover", stored()));
    }

    private Component stored() {
        return Component.translatable("nerocoasters.screen.energy", DeskScreen.count(menu.energy()),
                DeskScreen.count(RideGeneratorBlockEntity.CAPACITY));
    }

    @Override
    protected void plates(GuiGraphicsExtractor graphics, int x, int y) {
        menu.slots.forEach(slot -> Flat.well(graphics, x + slot.x - 1, y + slot.y - 1, 18, 18));
        int lit = (menu.fire() * FLAME_H + 999) / 1000;
        for (int row = 0; row < FLAME_H; row++) {
            int middle = x + FLAME_X + 7;
            graphics.fill(middle - FLAME[row], y + FLAME_Y + row, middle + FLAME[row], y + FLAME_Y + row + 1,
                    row >= FLAME_H - lit ? Flat.WARN : Flat.EDGE);
        }
        Flat.bar(graphics, x + BAR_X, y + BAR_Y, BAR_W, BAR_H,
                (int) (1000L * menu.energy() / RideGeneratorBlockEntity.CAPACITY), Flat.LIME);
    }

    @Override
    protected void paint(GuiGraphicsExtractor graphics) {
        Flat.text(graphics, font, Component.translatable("nerocoasters.generator.energy").getString(), BAR_X, BAR_Y - 12, 40,
                Flat.SUBTLE, Flat.Align.LEFT);
        Flat.text(graphics, font, stored().getString(), BAR_X + 40, BAR_Y - 12, BAR_W - 40, Flat.TEXT, Flat.Align.RIGHT);
        boolean burning = menu.fire() > 0;
        Flat.caption(graphics, font, burning ? Component.translatable("nerocoasters.generator.makes", Burner.MAKES)
                : Component.translatable("nerocoasters.generator.out"), BAR_X, BAR_Y + BAR_H + 4, BAR_W, Flat.Align.LEFT);
        Flat.text(graphics, font, playerInventoryTitle.getString(), GeneratorMenu.INVENTORY_X, GeneratorMenu.INVENTORY_Y - 12,
                WIDTH - 2 * PAD, Flat.SUBTLE, Flat.Align.LEFT);
    }
}
