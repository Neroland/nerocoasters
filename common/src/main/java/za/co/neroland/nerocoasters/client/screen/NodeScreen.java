package za.co.neroland.nerocoasters.client.screen;

import java.util.ArrayList;
import java.util.List;

import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;

import za.co.neroland.nerocoasters.menu.NodeMenu;
import za.co.neroland.nerocoasters.track.Section;

/** A Track Node's settings: what the stretch after it does, and which way the track runs and leans through it. */
public class NodeScreen extends PanelScreen<NodeMenu> {

    private static final int WIDTH = 240;
    private static final int HEIGHT = 204;
    private static final int INNER = WIDTH - 2 * PAD;
    private static final int GAP = 4;
    private static final int SECTION_Y = 24;
    private static final int NAME_W = 92;
    private static final int SETTING_X = PAD + NAME_W + GAP;
    private static final int SWITCH_Y = 48;
    private static final int ROWS_Y = 70;
    private static final int ROW = 20;
    private static final int STEP_W = 20;
    private static final int STEP_X = 54;
    private static final int VALUE_X = STEP_X + 3 * (STEP_W + 1);
    private static final int AFTER_X = WIDTH - PAD - 3 * (STEP_W + 1) + 1;
    /** Between the steps of a section's number. */
    private static final int NUMBER_W = WIDTH - PAD - SETTING_X - 4 * STEP_W - 4;
    /** The kinds of track to choose from lie over everything below the first row. */
    private static final DesignerLayout.Box CHOICE = new DesignerLayout.Box(PAD, SWITCH_Y, INNER, SectionChoice.HIGH);
    private static final int DRAW_Y = 144;
    private static final int DRAW = 50;
    private static final int SIDE_X = PAD + 3 * (DRAW + GAP) + 2;
    private static final String[] TURNS = {"yaw", "pitch", "lean"};
    private static final int[] FIRST = {NodeMenu.BUTTON_YAW, NodeMenu.BUTTON_PITCH, NodeMenu.BUTTON_LEAN};
    private static final int[] VALUES = {NodeMenu.YAW, NodeMenu.PITCH, NodeMenu.LEAN};

    private final List<Flat.Push> sections = new ArrayList<>();
    private final List<Flat.Push> settings = new ArrayList<>();
    private final List<Flat.Push> steps = new ArrayList<>();
    /** Everything the choice lies on. */
    private final List<Flat.Piece> below = new ArrayList<>();
    private Flat.Push sectionName;
    private boolean picking;
    private Flat.Push steer;
    private Flat.Push fixLean;
    private Flat.Push reverse;

    public NodeScreen(NodeMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title, WIDTH, HEIGHT);
    }

    @Override
    protected void build() {
        settings.clear();
        sections.clear();
        steps.clear();
        below.clear();
        sectionName = own(new DesignerLayout.Box(PAD, SECTION_Y, NAME_W, 18), Section.TRACK, () -> picking = !picking)
                .beside(Glyph.section(Section.TRACK));
        for (Section section : Section.values()) {
            sections.add(own(SectionChoice.at(CHOICE, section.ordinal()), section, () -> {
                picking = false;
                press(NodeMenu.BUTTON_SECTION + section.ordinal());
            }).beside(Glyph.section(section)));
        }
        for (int i = 0; i < 4; i++) {
            settings.add(push(i < 2 ? SETTING_X + i * (STEP_W + 1) : WIDTH - PAD - (4 - i) * (STEP_W + 1) + 1, SECTION_Y,
                    STEP_W, 18, Flat.Kind.PLAIN, step(NodeMenu.STEPS[i + 1]),
                    Component.translatable("nerocoasters.node.hover.setting"), NodeMenu.BUTTON_SETTING + i + 1));
        }
        int half = (INNER - GAP) / 2;
        steer = push(PAD, SWITCH_Y, half, 18, Flat.Kind.SWITCH, Component.translatable("nerocoasters.node.steer"),
                Component.translatable("nerocoasters.node.steer.hover"), NodeMenu.BUTTON_STEER);
        fixLean = push(PAD + half + GAP, SWITCH_Y, half, 18, Flat.Kind.SWITCH,
                Component.translatable("nerocoasters.node.fix_lean"),
                Component.translatable("nerocoasters.node.fix_lean.hover"), NodeMenu.BUTTON_FIX_LEAN);
        for (int row = 0; row < TURNS.length; row++) {
            for (int i = 0; i < NodeMenu.STEPS.length; i++) {
                int step = NodeMenu.STEPS[i];
                steps.add(push((i < 3 ? STEP_X : AFTER_X) + i % 3 * (STEP_W + 1), ROWS_Y + row * ROW, STEP_W, 18,
                        Flat.Kind.PLAIN, step(step),
                        Component.translatable("nerocoasters.node.hover." + TURNS[row]), FIRST[row] + i));
            }
            Flat.Reading name = reading(PAD, ROWS_Y + row * ROW, STEP_X - PAD - 2, 18);
            name.say(Component.translatable("nerocoasters.node.hover." + TURNS[row]));
            Flat.Reading drawing = reading(PAD + row * (DRAW + GAP), DRAW_Y, DRAW, DRAW);
            drawing.say(Component.translatable("nerocoasters.node.drawing." + TURNS[row]));
            below.add(name);
            below.add(drawing);
        }
        reverse = push(SIDE_X, DRAW_Y, WIDTH - PAD - SIDE_X, 18, Flat.Kind.PLAIN,
                Component.translatable("nerocoasters.node.reverse"),
                Component.translatable("nerocoasters.node.reverse.hover"), NodeMenu.BUTTON_REVERSE);
        below.addAll(steps);
        below.addAll(List.of(steer, fixLean, reverse));
    }

    /** A button for the choice of the kind of track. */
    private Flat.Push own(DesignerLayout.Box at, Section section, Runnable press) {
        return addRenderableWidget(new Flat.Push(leftPos + at.x(), topPos + at.y(), at.w(), at.h(), Flat.Kind.PLAIN,
                SectionChoice.name(section), SectionChoice.hover(section), () -> {
                    press.run();
                    refresh();
                }));
    }

    private static Component step(int step) {
        return Component.literal(step > 0 ? "+" + step : Integer.toString(step));
    }

    private Section section() {
        return Section.byNumber(menu.value(NodeMenu.SECTION));
    }

    private boolean is(int index) {
        return menu.value(index) != 0;
    }

    @Override
    protected void refresh() {
        boolean works = is(NodeMenu.EDITABLE);
        picking &= works;
        below.forEach(piece -> piece.there(!picking));
        for (int i = 0; i < sections.size(); i++) {
            sections.get(i).there(picking);
            sections.get(i).show(works, section().ordinal() == i);
        }
        sectionName.with(Glyph.section(section())).setMessage(SectionChoice.name(section()));
        sectionName.say(SectionChoice.hover(section()).copy().append("\n")
                .append(Component.translatable("nerocoasters.node.section.hover").withStyle(ChatFormatting.GRAY)));
        sectionName.show(works, picking);
        settings.forEach(button -> button.show(works && section().adjustable(), false));
        steer.show(works, is(NodeMenu.STEERED));
        fixLean.show(works, is(NodeMenu.LEANING));
        steps.forEach(step -> step.show(works, false));
        reverse.show(works && menu.value(NodeMenu.COUNT) > 1, false);
    }

    @Override
    protected void plates(GuiGraphicsExtractor graphics, int x, int y) {
        Flat.well(graphics, x + SETTING_X + 2 * STEP_W + 2, y + SECTION_Y, NUMBER_W, 18);
        if (picking) {
            return;
        }
        for (int row = 0; row < TURNS.length; row++) {
            Flat.well(graphics, x + VALUE_X, y + ROWS_Y + row * ROW, AFTER_X - VALUE_X - 1, 18);
            Flat.well(graphics, x + PAD + row * (DRAW + GAP), y + DRAW_Y, DRAW, DRAW);
        }
        int middle = y + DRAW_Y + DRAW / 2;
        heading(graphics, x + PAD + DRAW / 2, middle);
        slope(graphics, x + PAD + DRAW + GAP + DRAW / 2, middle);
        lean(graphics, x + PAD + 2 * (DRAW + GAP) + DRAW / 2, middle);
    }

    private int ink(boolean fixed) {
        return fixed ? Flat.LIME : Flat.SUBTLE;
    }

    /** From above, north up: the track through the node with an arrow head. */
    private void heading(GuiGraphicsExtractor graphics, int x, int y) {
        double yaw = Math.toRadians(menu.value(NodeMenu.YAW));
        arrow(graphics, x, y, -Math.sin(yaw), Math.cos(yaw), ink(is(NodeMenu.STEERED)));
    }

    /** From the side, the train going to the right. */
    private void slope(GuiGraphicsExtractor graphics, int x, int y) {
        double pitch = Math.toRadians(menu.value(NodeMenu.PITCH));
        graphics.fill(x - 18, y, x + 18, y + 1, Flat.EDGE);
        arrow(graphics, x, y, Math.cos(pitch), -Math.sin(pitch), ink(is(NodeMenu.STEERED)));
    }

    /** From behind the train: the sleeper, and which way is up. */
    private void lean(GuiGraphicsExtractor graphics, int x, int y) {
        double lean = is(NodeMenu.LEANING) ? Math.toRadians(menu.value(NodeMenu.LEAN)) : 0;
        int ink = ink(is(NodeMenu.LEANING));
        double dx = Math.cos(lean) * 14;
        double dy = Math.sin(lean) * 14;
        graphics.fill(x - 18, y, x + 18, y + 1, Flat.EDGE);
        Flat.line(graphics, x - dx, y - dy, x + dx, y + dy, 3, ink);
        Flat.line(graphics, x, y, x + dy * 0.7, y - dx * 0.7, 1, ink);
    }

    private static void arrow(GuiGraphicsExtractor graphics, int x, int y, double dx, double dy, int ink) {
        double tipX = x + dx * 17;
        double tipY = y + dy * 17;
        Flat.line(graphics, x - dx * 17, y - dy * 17, tipX, tipY, 2, ink);
        Flat.line(graphics, tipX, tipY, tipX - dx * 7 - dy * 6, tipY - dy * 7 + dx * 6, 2, ink);
        Flat.line(graphics, tipX, tipY, tipX - dx * 7 + dy * 6, tipY - dy * 7 - dx * 6, 2, ink);
        graphics.fill(x - 2, y - 2, x + 2, y + 2, Flat.TEXT);
    }

    @Override
    protected void paint(GuiGraphicsExtractor graphics) {
        Flat.text(graphics, font, Component.translatable("nerocoasters.node.number", menu.value(NodeMenu.NUMBER),
                menu.value(NodeMenu.COUNT)).getString(), WIDTH / 2, 8, WIDTH / 2 - PAD, Flat.SUBTLE, Flat.Align.RIGHT);
        Flat.text(graphics, font, SectionChoice.number(section(), menu.value(NodeMenu.SETTING)).getString(),
                SETTING_X + 2 * STEP_W + 3, SECTION_Y + 5, NUMBER_W - 2,
                section().adjustable() ? Flat.TEXT : Flat.SUBTLE, Flat.Align.MIDDLE);
        if (picking) {
            return;
        }
        for (int row = 0; row < TURNS.length; row++) {
            int y = ROWS_Y + row * ROW + 5;
            boolean fixed = is(row == 2 ? NodeMenu.LEANING : NodeMenu.STEERED);
            Flat.text(graphics, font, Component.translatable("nerocoasters.node." + TURNS[row]).getString(), PAD, y,
                    STEP_X - PAD - 3, Flat.TEXT, Flat.Align.LEFT);
            // A lean the track works out for itself differs along the way, so it has no one number.
            String value = row == 2 && !fixed ? Component.translatable("nerocoasters.node.auto").getString()
                    : menu.value(VALUES[row]) + "\u00B0";
            Flat.text(graphics, font, value, VALUE_X + 2, y, AFTER_X - VALUE_X - 5, fixed ? Flat.LIME : Flat.SUBTLE,
                    Flat.Align.MIDDLE);
            Flat.caption(graphics, font, Component.translatable("nerocoasters.node." + TURNS[row]),
                    PAD + row * (DRAW + GAP), DRAW_Y - 8, DRAW, Flat.Align.LEFT);
        }
        String key = !is(NodeMenu.EDITABLE) ? "nerocoasters.screen.read_only"
                : is(NodeMenu.CLOSED) ? "nerocoasters.node.circuit" : "nerocoasters.node.open_end";
        int room = WIDTH - PAD - SIDE_X;
        int y = DRAW_Y + 24;
        for (String line : TextFit.lines(Component.translatable(key).getString(), (int) (room / TextFit.SMALLEST), 4,
                font::width)) {
            Flat.text(graphics, font, line, SIDE_X, y, room, Flat.SUBTLE, TextFit.SMALLEST, Flat.Align.LEFT);
            y += 7;
        }
    }
}
