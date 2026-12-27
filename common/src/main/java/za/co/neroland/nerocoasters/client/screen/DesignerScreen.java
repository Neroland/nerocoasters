package za.co.neroland.nerocoasters.client.screen;

import java.util.ArrayList;
import java.util.EnumSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

import org.jetbrains.annotations.Nullable;

import com.mojang.blaze3d.platform.InputConstants;

import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
//? if >=1.21.9 {
import net.minecraft.client.input.MouseButtonEvent;
//?}
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.Slot;

import za.co.neroland.nerocoasters.client.ClientRides;
import za.co.neroland.nerocoasters.client.mesh.RideLines;
import za.co.neroland.nerocoasters.client.mesh.SeatColour;
import za.co.neroland.nerocoasters.client.screen.DesignerLayout.Box;
import za.co.neroland.nerocoasters.design.Elements;
import za.co.neroland.nerocoasters.design.Part;
import za.co.neroland.nerocoasters.design.PlanCode;
import za.co.neroland.nerocoasters.design.Presets;
import za.co.neroland.nerocoasters.design.Problem;
import za.co.neroland.nerocoasters.item.BlueprintItem;
import za.co.neroland.nerocoasters.menu.DesignerData;
import za.co.neroland.nerocoasters.menu.DesignerMenu;
import za.co.neroland.nerocoasters.menu.Halves;
import za.co.neroland.nerocoasters.menu.Names;
import za.co.neroland.nerocoasters.menu.NodeMenu;
import za.co.neroland.nerocoasters.network.CoasterNetwork;
import za.co.neroland.nerocoasters.network.RidePayloads;
import za.co.neroland.nerocoasters.ride.CartState;
import za.co.neroland.nerocoasters.ride.Family;
import za.co.neroland.nerocoasters.ride.Livery;
import za.co.neroland.nerocoasters.track.Section;

/** A Ride Designer's screen: the plan to look at from all sides, the cards to add to it, and what it takes to build. */
public final class DesignerScreen extends PanelScreen<DesignerMenu> {

    private static final String KEY = "nerocoasters.plan.";
    private static final String[] TABS = {"build", "node", "ride", "look", "share"};
    private static final String[] MOVES = {"east", "west", "up", "down", "south", "north"};
    private static final String[] TURNS = {"yaw", "pitch", "lean"};
    private static final int[] TURN_FIRST = {NodeMenu.BUTTON_YAW, NodeMenu.BUTTON_PITCH, NodeMenu.BUTTON_LEAN};
    private static final int[] TURN_VALUE =
            {DesignerData.NODE_YAW, DesignerData.NODE_PITCH, DesignerData.NODE_LEAN};
    private static final String[] RATINGS = {"excitement", "intensity", "nausea"};
    private static final String[] FACTS = {"length", "height", "top_speed", "seconds", "seat", "side_force"};
    private static final String[] BILL = {"nodes", "track", "supports"};
    /** The most pixels of the picture to one of the screen's; more costs time and shows no more. */
    private static final int FINEST = 4;
    private static final int BLINK_MS = 400;
    private static final int NOTE_MS = 4000;
    private static final int SHARE = 4;
    /** Tenths of a rider's weight at the ends of the key to the colours. */
    private static final int LIGHTEST = -10;
    private static final int HEAVIEST = 60;

    /** The problems whose number is a count. */
    private static final Set<Problem> WHOLE = EnumSet.of(Problem.TOO_TALL, Problem.TOO_MANY_TRAINS, Problem.SPUR_TOO_SHORT,
            Problem.PIECE_TOO_SHORT);

    /** What the picture shows now; it is only drawn again when this changes. */
    private record Shown(@Nullable RideLines lines, LineRaster.View view, int chosen, int wrong, boolean lit) {
    }

    private final List<List<Flat.Piece>> tabs = new ArrayList<>();
    private final List<Flat.Push> tabButtons = new ArrayList<>();
    private final List<Flat.Push> actions = new ArrayList<>();
    private final List<Flat.Push> starts = new ArrayList<>();
    private final List<Flat.Push> parts = new ArrayList<>();
    private final List<Flat.Push> sizes = new ArrayList<>();
    private final List<Flat.Push> nodeButtons = new ArrayList<>();
    private final List<Flat.Push> turns = new ArrayList<>();
    private final List<Flat.Push> settings = new ArrayList<>();
    private Flat.Push sectionName;
    /** The kinds of track to choose from, over the picture. */
    private final List<Flat.Push> sections = new ArrayList<>();
    private final List<Flat.Push> families = new ArrayList<>();
    private final List<Flat.Push> paints = new ArrayList<>();
    private final List<Flat.Reading> bills = new ArrayList<>();
    private Flat.Push stop;
    private Flat.Push fit;
    private Flat.Push add;
    private Flat.Push side;
    private Flat.Push fewerCars;
    private Flat.Push moreCars;
    private Flat.Push fewerTrains;
    private Flat.Push moreTrains;
    private final List<Flat.Reading> trainBills = new ArrayList<>();
    private Flat.Push supports;
    private Flat.Push repairs;
    private Flat.Push takeCart;
    private Flat.Push finishNow;
    private Flat.Push readyMade;
    private Flat.Push save;
    private Flat.Push load;
    private Flat.Push copy;
    private Flat.Push paste;
    private final List<Flat.Push> shifts = new ArrayList<>();
    /** A blueprint was in the slot when it was last looked at. */
    private boolean drawn;
    /** What came of the last copy or paste, shown for a moment. */
    private @Nullable Component note;
    private boolean noteBad;
    private long noteUntil;
    private int tab;
    /** The ready-made rides are shown in place of the plan. */
    private boolean choosing;
    /** The kinds of track are shown in place of the plan. */
    private boolean picking;
    private boolean turning;
    private LineRaster.View view = LineRaster.View.START;
    private @Nullable LineRaster raster;
    private @Nullable PlanPicture picture;
    private @Nullable Shown shown;

    public DesignerScreen(DesignerMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title, DesignerLayout.WIDTH, DesignerLayout.HEIGHT);
    }

    private static Component say(String key, Object... args) {
        return Component.translatable(KEY + key, args);
    }

    private static Component hover(String key) {
        return say(key + ".hover");
    }

    private Flat.Push push(Box at, Flat.Kind kind, Component label, Component hover, int button) {
        return push(at.x(), at.y(), at.w(), at.h(), kind, label, hover, button);
    }

    private Flat.Push push(Box at, String key, int button) {
        return push(at, Flat.Kind.PLAIN, say(key), hover(key), button);
    }

    private Flat.Reading reading(Box at) {
        return reading(at.x(), at.y(), at.w(), at.h());
    }

    private <W extends Flat.Piece> W on(int page, W widget) {
        tabs.get(page).add(widget);
        return widget;
    }

    @Override
    protected void build() {
        for (List<?> list : List.of(tabs, tabButtons, actions, starts, parts, sizes, nodeButtons, turns, settings,
                families, paints, bills, sections, trainBills, shifts)) {
            list.clear();
        }
        for (int i = 0; i < TABS.length; i++) {
            int page = i;
            Box at = DesignerLayout.tab(i);
            tabs.add(new ArrayList<>());
            tabButtons.add(addRenderableWidget(new Flat.Push(leftPos + at.x(), topPos + at.y(), at.w(), at.h(),
                    Flat.Kind.PLAIN, say("tab." + TABS[i]), hover("tab." + TABS[i]), () -> turnTo(page))));
        }
        buildLeft();
        buildCards();
        buildNode();
        buildRide();
        buildLook();
        buildShare();
        for (int i = 0; i < BILL.length; i++) {
            bills.add(reading(DesignerLayout.bill(i)));
        }
        close();
        int fine = Math.max(1, Math.min(FINEST, (int) Minecraft.getInstance().getWindow().getGuiScale()));
        raster = new LineRaster(DesignerLayout.VIEW.w() * fine, DesignerLayout.VIEW.h() * fine);
        picture = new PlanPicture(raster.width, raster.height);
    }

    /** Shows another page of the panel. */
    private void turnTo(int page) {
        tab = page;
        refresh();
    }

    private void buildLeft() {
        starts.add(push(DesignerLayout.START, Flat.Kind.MAIN, say("start"), hover("start"), DesignerData.BUTTON_NEW));
        for (int i = 0; i < Presets.IDS.size(); i++) {
            Box at = DesignerLayout.readyMade(i);
            int button = DesignerData.BUTTON_PRESET + i;
            starts.add(addRenderableWidget(new Flat.Push(leftPos + at.x(), topPos + at.y(), at.w(), at.h(), Flat.Kind.PLAIN,
                    preset(i), Names.family(Presets.family(i)).copy().append("\n").append(Component.translatable(
                            "nerocoasters.preset." + Presets.IDS.get(i) + ".hint")), () -> {
                        choosing = false;
                        press(button);
                    })));
        }
        actions.add(push(DesignerLayout.action(0), "undo", DesignerData.BUTTON_UNDO).with(Glyph.UNDO));
        actions.add(push(DesignerLayout.action(1), "redo", DesignerData.BUTTON_REDO).with(Glyph.REDO));
        actions.add(push(DesignerLayout.action(2), "remove_last", DesignerData.BUTTON_REMOVE_LAST)
                .with(Glyph.REMOVE_LAST));
        actions.add(push(DesignerLayout.action(3), "discard", DesignerData.BUTTON_DISCARD).with(Glyph.DISCARD));
        actions.add(push(DesignerLayout.action(4), "test", DesignerData.BUTTON_TEST));
        actions.add(push(DesignerLayout.action(5), Flat.Kind.MAIN, say("build"), hover("build"),
                DesignerData.BUTTON_BUILD));
        stop = push(DesignerLayout.action(5), Flat.Kind.STOP, say("stop"), hover("stop"), DesignerData.BUTTON_STOP);
        repairs = push(DesignerLayout.REPAIRS, Flat.Kind.SWITCH, say("repairs"), hover("repairs"),
                DesignerData.BUTTON_REPAIRS);
        takeCart = push(DesignerLayout.TAKE_CART, "take_cart", DesignerData.BUTTON_TAKE_CART);
        finishNow = push(DesignerLayout.FINISH_NOW, "finish_now", DesignerData.BUTTON_FINISH_NOW);
    }

    private static Component preset(int i) {
        return Component.translatable("nerocoasters.preset." + Presets.IDS.get(i));
    }

    private void buildCards() {
        for (Part part : Part.values()) {
            String key = "nerocoasters.part." + part.id();
            parts.add(on(0, push(DesignerLayout.part(part.ordinal()), Flat.Kind.PLAIN, Component.translatable(key), card(part),
                    DesignerData.BUTTON_PART + part.ordinal()).with(Glyph.of(part))));
        }
        for (int i = 0; i < DesignerData.SIZE_STEPS.length; i++) {
            sizes.add(on(0, push(DesignerLayout.size(i), Flat.Kind.PLAIN, step(DesignerData.SIZE_STEPS[i]), hover("size"),
                    DesignerData.BUTTON_SIZE + i)));
        }
        on(0, reading(DesignerLayout.SIZE_VALUE)).say(hover("size"));
        side = on(0, push(DesignerLayout.SIDE, "side", DesignerData.BUTTON_SIDE));
        fit = on(0, push(DesignerLayout.FIT, "fit", DesignerData.BUTTON_FIT));
        add = on(0, push(DesignerLayout.ADD, Flat.Kind.MAIN, say("add"), hover("add"), DesignerData.BUTTON_ADD));
    }

    private static Component step(int step) {
        return Component.literal(step > 0 ? "+" + step : Integer.toString(step));
    }

    private void buildNode() {
        nodeButtons.add(on(1, push(DesignerLayout.NODE_BEFORE, Flat.Kind.PLAIN, Component.literal("<"),
                say("node_before"), DesignerData.BUTTON_NODE_BEFORE)));
        nodeButtons.add(on(1, push(DesignerLayout.NODE_AFTER, Flat.Kind.PLAIN, Component.literal(">"),
                say("node_after"), DesignerData.BUTTON_NODE_AFTER)));
        nodeButtons.add(on(1, push(DesignerLayout.NODE_INSERT, Flat.Kind.PLAIN, Component.literal("+"),
                say("node_insert"), DesignerData.BUTTON_NODE_INSERT)));
        nodeButtons.add(on(1, push(DesignerLayout.NODE_DELETE, Flat.Kind.PLAIN, Component.literal("x"),
                say("node_delete"), DesignerData.BUTTON_NODE_DELETE)));
        for (int i = 0; i < MOVES.length; i++) {
            nodeButtons.add(on(1, push(DesignerLayout.move(i), Flat.Kind.PLAIN, say("move." + MOVES[i]), say("move"),
                    DesignerData.BUTTON_MOVE + i)));
        }
        for (int row = 0; row < TURNS.length; row++) {
            boolean lean = row == 2;
            turns.add(on(1, push(DesignerLayout.turn(row), Flat.Kind.PLAIN,
                    Component.translatable("nerocoasters.node." + TURNS[row]),
                    Component.translatable("nerocoasters.node." + (lean ? "fix_lean" : "steer") + ".hover"),
                    DesignerData.BUTTON_NODE + (lean ? NodeMenu.BUTTON_FIX_LEAN : NodeMenu.BUTTON_STEER))));
            for (int i = 0; i < NodeMenu.STEPS.length; i++) {
                nodeButtons.add(on(1, push(DesignerLayout.step(row, i), Flat.Kind.PLAIN, step(NodeMenu.STEPS[i]),
                        Component.translatable("nerocoasters.node.hover." + TURNS[row]),
                        DesignerData.BUTTON_NODE + TURN_FIRST[row] + i)));
            }
        }
        Box name = DesignerLayout.SECTION;
        sectionName = on(1, own(name, SectionChoice.name(Section.TRACK), Component.empty(), () -> picking = !picking));
        for (Section section : Section.values()) {
            int button = DesignerData.BUTTON_NODE + NodeMenu.BUTTON_SECTION + section.ordinal();
            sections.add(own(SectionChoice.at(DesignerLayout.VIEW, section.ordinal()), SectionChoice.name(section),
                    SectionChoice.hover(section), () -> {
                        picking = false;
                        press(button);
                    }).beside(Glyph.section(section)));
        }
        for (int i = 0; i < 4; i++) {
            settings.add(on(1, push(DesignerLayout.setting(i), Flat.Kind.PLAIN, step(NodeMenu.STEPS[i + 1]),
                    Component.translatable("nerocoasters.node.hover.setting"),
                    DesignerData.BUTTON_NODE + NodeMenu.BUTTON_SETTING + i + 1)));
        }
    }

    /** A button that changes what this screen shows. */
    private Flat.Push own(Box at, Component label, Component hover, Runnable press) {
        return addRenderableWidget(new Flat.Push(leftPos + at.x(), topPos + at.y(), at.w(), at.h(), Flat.Kind.PLAIN, label,
                hover, () -> {
                    press.run();
                    refresh();
                }));
    }

    private Section section() {
        return Section.byNumber(menu.value(DesignerData.NODE_SECTION));
    }

    private void buildRide() {
        fewerCars = on(2, push(DesignerLayout.FEWER_CARS, Flat.Kind.PLAIN, Component.literal("-"), say("fewer_cars"),
                DesignerData.BUTTON_FEWER_CARS));
        moreCars = on(2, push(DesignerLayout.MORE_CARS, Flat.Kind.PLAIN, Component.literal("+"), say("more_cars"),
                DesignerData.BUTTON_MORE_CARS));
        supports = on(2, push(DesignerLayout.SUPPORTS, "supports", DesignerData.BUTTON_SUPPORTS));
        fewerTrains = on(2, push(DesignerLayout.FEWER_TRAINS, Flat.Kind.PLAIN, Component.literal("-"), say("fewer_trains"),
                DesignerData.BUTTON_FEWER_TRAINS));
        moreTrains = on(2, push(DesignerLayout.MORE_TRAINS, Flat.Kind.PLAIN, Component.literal("+"), say("more_trains"),
                DesignerData.BUTTON_MORE_TRAINS));
        trainBills.add(on(2, reading(DesignerLayout.CARS)));
        trainBills.add(on(2, reading(DesignerLayout.TRAINS)));
        readyMade = on(2, own(DesignerLayout.READY_MADE, say("ready_made"), hover("ready_made"), () -> choosing = !choosing));
        for (int i = 0; i < RATINGS.length; i++) {
            on(2, reading(DesignerLayout.rating(i))).say(hover(RATINGS[i]));
        }
        for (int i = 0; i < FACTS.length; i++) {
            on(2, reading(DesignerLayout.fact(i))).say(hover(FACTS[i]));
        }
    }

    private void buildLook() {
        for (Family family : Family.values()) {
            families.add(on(3, push(DesignerLayout.family(family.ordinal()), Flat.Kind.PLAIN, Names.family(family),
                    Names.family(family).copy().append("\n").append(Names.line(family)).append("\n")
                            .append(Names.facts(family)), DesignerData.BUTTON_FAMILY + family.ordinal())));
        }
        for (Livery.Coat coat : Livery.Coat.values()) {
            for (int paint = 0; paint < Livery.PAINTS; paint++) {
                Box at = DesignerLayout.paint(coat.ordinal(), paint);
                paints.add(on(3, swatch(at.x(), at.y(), at.w(), at.h(), coat, paint, DesignerData.BUTTON_PAINT)));
            }
        }
    }

    private void buildShare() {
        save = on(SHARE, push(DesignerLayout.SAVE, "save", DesignerData.BUTTON_SAVE));
        load = on(SHARE, push(DesignerLayout.LOAD, "load", DesignerData.BUTTON_LOAD));
        copy = on(SHARE, push(DesignerLayout.COPY, "copy", DesignerData.BUTTON_COPY));
        paste = on(SHARE, own(DesignerLayout.PASTE, say("paste"), hover("paste"), this::paste));
        for (int i = 0; i < MOVES.length; i++) {
            int way = i;
            shifts.add(on(SHARE, own(DesignerLayout.shift(i), say("move." + MOVES[i]), say("shift"),
                    () -> press((shift() ? DesignerData.BUTTON_SHIFT_FAR : DesignerData.BUTTON_SHIFT) + way))));
        }
        shifts.add(on(SHARE, push(DesignerLayout.TURN_LEFT, "turn_left", DesignerData.BUTTON_TURN_LEFT)));
        shifts.add(on(SHARE, push(DesignerLayout.TURN_RIGHT, "turn_right", DesignerData.BUTTON_TURN_RIGHT)));
    }

    private void note(boolean bad, String key) {
        note = say(key);
        noteBad = bad;
        noteUntil = System.currentTimeMillis() + NOTE_MS;
    }

    private boolean noted() {
        return note != null && System.currentTimeMillis() < noteUntil;
    }

    /** Puts the share code the player asked for in their clipboard once it is there. */
    private void copied() {
        String code = menu.takeCode();
        if (code != null) {
            Minecraft.getInstance().keyboardHandler.setClipboard(code);
            note(false, "copied");
        }
    }

    private void paste() {
        String code = PlanCode.tidy(Minecraft.getInstance().keyboardHandler.getClipboard());
        if (PlanCode.read(code) == null) {
            note(true, "no_code");
            return;
        }
        CoasterNetwork.sendToServer(new RidePayloads.PlanCode(menu.containerId, code));
        note(false, "pasted");
    }

    private Family family() {
        return Family.byNumber(menu.value(DesignerData.FAMILY));
    }

    /** Why the kind of coaster cannot have {@code part}; null when it can. */
    private @Nullable Component refused(Part part) {
        String why = Elements.refused(part, family());
        return why == null ? null : Component.translatable("nerocoasters.designer." + why, Names.family(family()));
    }

    private static Component card(Part part) {
        String key = "nerocoasters.part." + part.id();
        return Component.translatable(key).append("\n").append(Component.translatable(key + ".hint"));
    }

    /** Whether the picture's place is taken by the first choices. */
    private boolean choices() {
        return choosing || menu.value(DesignerData.NODES) == 0;
    }

    /** Whether something else is shown in the picture's place. */
    private boolean covered() {
        return choices() || picking;
    }

    private int two(int index) {
        return Halves.join(menu.value(index), menu.value(index + 1));
    }

    private boolean flag(int flag) {
        return (menu.value(DesignerData.FLAGS) & flag) != 0;
    }

    private Problem problem() {
        return Problem.byNumber(menu.value(DesignerData.PROBLEM));
    }

    @Override
    protected void refresh() {
        boolean works = flag(DesignerData.FLAG_EDITABLE);
        boolean building = flag(DesignerData.FLAG_BUILDING);
        int nodes = menu.value(DesignerData.NODES);
        boolean any = works && nodes > 0;
        for (int i = 0; i < tabs.size(); i++) {
            boolean here = i == tab;
            tabs.get(i).forEach(widget -> widget.there(here));
            tabButtons.get(i).show(true, here);
        }
        copied();
        // A blueprint also comes in with a shift-click, while its slot is not shown.
        boolean paper = !menu.blueprint().isEmpty();
        if (paper && !drawn && tab != SHARE) {
            drawn = true;
            turnTo(SHARE);
            return;
        }
        drawn = paper;
        menu.showBlueprint(tab == SHARE);
        choosing &= tab == 2 && works;
        picking &= tab == 1 && any;
        for (int i = 0; i < sections.size(); i++) {
            sections.get(i).there(picking);
            sections.get(i).show(any, section().ordinal() == i);
        }
        for (int i = 0; i < starts.size(); i++) {
            starts.get(i).there(i == 0 ? nodes == 0 : choices());
            starts.get(i).show(works, false);
        }
        actions.get(0).show(works && flag(DesignerData.FLAG_UNDO), false);
        actions.get(1).show(works && flag(DesignerData.FLAG_REDO), false);
        actions.get(2).show(any, false);
        actions.get(3).show(works && flag(DesignerData.FLAG_PLAN), false);
        actions.get(4).show(works && nodes > 1, false);
        actions.get(5).there(!building);
        actions.get(5).show(any && flag(DesignerData.FLAG_PLAN) && !problem().stopsBuilding(), false);
        stop.there(building);
        stop.show(works, false);
        repairs.show(works || flag(DesignerData.FLAG_RUNNABLE), flag(DesignerData.FLAG_REPAIRS));
        takeCart.show(works && flag(DesignerData.FLAG_CART) && !building, false);
        finishNow.there(flag(DesignerData.FLAG_CREATIVE));
        finishNow.show(works && (building || flag(DesignerData.FLAG_PLAN)), false);

        Part part = Part.byNumber(menu.value(DesignerData.PART));
        for (int i = 0; i < parts.size(); i++) {
            Component refused = refused(Part.byNumber(i));
            parts.get(i).show(works && refused == null, part.ordinal() == i);
            parts.get(i).say(refused == null ? card(Part.byNumber(i)) : card(Part.byNumber(i)).copy().append("\n")
                    .append(refused.copy().withStyle(ChatFormatting.RED)));
        }
        sizes.forEach(size -> size.show(works, false));
        side.setMessage(say(menu.value(DesignerData.LEFTWARDS) == 1 ? "left" : "right"));
        side.show(works && part.sided(), false);
        Component refused = refused(part);
        fit.show(any && refused == null, false);
        add.show(any && refused == null, false);
        add.say(refused == null ? hover("add") : refused);

        nodeButtons.forEach(button -> button.show(any, false));
        for (int i = 0; i < turns.size(); i++) {
            turns.get(i).show(any, fixed(i));
        }
        sectionName.setMessage(nodes == 0 ? Component.empty() : SectionChoice.name(section()));
        sectionName.say(SectionChoice.hover(section()).copy().append("\n")
                .append(Component.translatable("nerocoasters.node.section.hover").withStyle(ChatFormatting.GRAY)));
        sectionName.show(any, picking);
        settings.forEach(button -> button.show(any && section().adjustable(), false));
        save.show(any && paper, false);
        load.show(works && BlueprintItem.read(menu.blueprint()) != null, false);
        copy.show(any, false);
        paste.show(works, false);
        shifts.forEach(button -> button.show(any, false));
        fewerCars.show(works && menu.value(DesignerData.CARS) > 1, false);
        moreCars.show(works && menu.value(DesignerData.CARS) < family().mostCars(), false);
        int trains = menu.value(DesignerData.TRAINS);
        int most = menu.value(DesignerData.MOST_TRAINS);
        fewerTrains.show(any && trains > 1, false);
        moreTrains.show(any && trains < most, false);
        moreTrains.say(trains < most ? say("more_trains", most) : say("trains_full", most));
        int cars = menu.value(DesignerData.CARS);
        trainBills.forEach(bill -> bill.say(say("all_cars", cars * trains, trains, cars)));
        supports.show(works, flag(DesignerData.FLAG_SUPPORTS));
        readyMade.show(works && nodes > 0, choosing);
        for (int i = 0; i < families.size(); i++) {
            families.get(i).show(works, family().ordinal() == i);
        }
        for (int i = 0; i < paints.size(); i++) {
            paints.get(i).show(works, menu.value(DesignerData.PAINT + i / Livery.PAINTS) == i % Livery.PAINTS);
        }
        for (int i = 0; i < bills.size(); i++) {
            int need = two(DesignerData.NEED_NODES + 2 * i);
            int have = two(DesignerData.HAVE_NODES + 2 * i);
            bills.get(i).say(say("bill.hover", say("bill." + BILL[i]), DeskScreen.count(need), DeskScreen.count(have),
                    DeskScreen.count(Math.max(0, need - have))));
        }
    }

    private boolean fixed(int turn) {
        return menu.value(turn == 2 ? DesignerData.NODE_LEANING : DesignerData.NODE_STEERED) != 0;
    }

    @Override
    protected void plates(GuiGraphicsExtractor graphics, int x, int y) {
        menu.slots.stream().filter(Slot::isActive)
                .forEach(slot -> Flat.well(graphics, x + slot.x - 1, y + slot.y - 1, 18, 18));
        Box view = DesignerLayout.VIEW;
        Flat.well(graphics, x + view.x() - 1, y + view.y() - 1, view.w() + 2, view.h() + 2);
        if (!covered()) {
            picture(graphics, x + view.x(), y + view.y());
        }
        Box bar = DesignerLayout.PROGRESS;
        if (flag(DesignerData.FLAG_BUILDING)) {
            int whole = Math.max(1, two(DesignerData.WHOLE));
            Flat.bar(graphics, x + bar.x(), y + bar.y(), bar.w(), bar.h(),
                    (int) (1000L * (whole - two(DesignerData.LEFT)) / whole), 0xFF5E7A14);
        } else {
            for (int i = 0; i < bar.w(); i += 4) {
                graphics.fill(x + bar.x() + i, y + bar.y() + 2, x + bar.x() + i + 4, y + bar.y() + 7,
                        SeatColour.of(LIGHTEST + (HEAVIEST - LIGHTEST) * i / bar.w()));
            }
        }
        if (tab == 0) {
            well(graphics, x, y, DesignerLayout.SIZE_VALUE);
        } else if (tab == 1) {
            for (int row = 0; row < TURNS.length; row++) {
                well(graphics, x, y, DesignerLayout.turnValue(row));
            }
            well(graphics, x, y, DesignerLayout.SETTING);
        } else if (tab == 2) {
            for (int i = 0; i < RATINGS.length; i++) {
                Box row = DesignerLayout.rating(i);
                Flat.bar(graphics, x + row.x() + 48, y + row.y() + 1, 92, 6, menu.value(DesignerData.EXCITEMENT + i) * 10,
                        Flat.LIME);
            }
        }
    }

    private static void well(GuiGraphicsExtractor graphics, int x, int y, Box at) {
        Flat.well(graphics, x + at.x(), y + at.y(), at.w(), at.h());
    }

    private void picture(GuiGraphicsExtractor graphics, int x, int y) {
        RideLines lines = ClientRides.lines(two(DesignerData.RIDE));
        if (lines == null || raster == null || picture == null) {
            return;
        }
        Problem problem = problem();
        int wrong = problem == Problem.NONE || problem == Problem.OPEN ? -1 : menu.value(DesignerData.PROBLEM_NODE) - 1;
        boolean lit = wrong < 0 && lines.stalled().length == 0 || System.currentTimeMillis() / BLINK_MS % 2 == 0;
        Shown now = new Shown(lines, view, tab == 1 ? menu.value(DesignerData.NODE) : -1, wrong, lit);
        if (shown == null || shown.lines != lines || !shown.equals(now)) {
            shown = now;
            int fine = raster.width / DesignerLayout.VIEW.w();
            raster.draw(lines, view, fine + 1, now.chosen, wrong, lit);
            picture.show(raster.pixels);
        }
        picture.blit(graphics, x, y, DesignerLayout.VIEW.w(), DesignerLayout.VIEW.h());
    }

    private void close() {
        if (picture != null) {
            picture.close();
            picture = null;
        }
        shown = null;
    }

    @Override
    public void removed() {
        super.removed();
        close();
    }

    private void small(GuiGraphicsExtractor graphics, Component text, Box at, int color, Flat.Align align) {
        Flat.text(graphics, font, text.getString(), at.x(), at.y(), at.w(), color, TextFit.SMALLEST, align);
    }

    private void middle(GuiGraphicsExtractor graphics, String text, Box at, int color) {
        Flat.text(graphics, font, text, at.x() + 1, at.y() + (at.h() - 8) / 2, at.w() - 2, color, Flat.Align.MIDDLE);
    }

    @Override
    protected void paint(GuiGraphicsExtractor graphics) {
        paintLeft(graphics);
        if (tab == 0) {
            middle(graphics, Integer.toString(menu.value(DesignerData.SIZE)), DesignerLayout.SIZE_VALUE, Flat.TEXT);
        } else if (tab == 1) {
            paintNode(graphics);
        } else if (tab == 2) {
            paintRide(graphics);
        } else if (tab == SHARE) {
            small(graphics, say("whole"), DesignerLayout.WHOLE, Flat.SUBTLE, Flat.Align.LEFT);
        } else {
            for (Livery.Coat coat : Livery.Coat.values()) {
                small(graphics, Names.coat(coat), DesignerLayout.coat(coat.ordinal()), Flat.SUBTLE, Flat.Align.LEFT);
            }
        }
        for (int i = 0; i < BILL.length; i++) {
            Box at = DesignerLayout.bill(i);
            int need = two(DesignerData.NEED_NODES + 2 * i);
            int have = two(DesignerData.HAVE_NODES + 2 * i);
            boolean lacking = have < need && !flag(DesignerData.FLAG_CREATIVE);
            small(graphics, say("bill." + BILL[i]), new Box(at.x(), at.y(), at.w() - 3, 7), Flat.SUBTLE, Flat.Align.LEFT);
            small(graphics, say("bill.of", DeskScreen.count(have), DeskScreen.count(need)),
                    new Box(at.x(), at.y() + 7, at.w() - 3, 7), lacking ? Flat.DANGER : need > 0 ? Flat.GOOD : Flat.DIM,
                    Flat.Align.LEFT);
        }
    }

    private void paintLeft(GuiGraphicsExtractor graphics) {
        boolean none = menu.value(DesignerData.NODES) == 0;
        Box view = DesignerLayout.VIEW;
        Box foot = new Box(view.x() + 3, view.y() + view.h() - 9, view.w() - 6, 8);
        if (choices()) {
            small(graphics, say(none ? "or" : "replaces"), DesignerLayout.OR, Flat.SUBTLE, Flat.Align.MIDDLE);
        } else if (!picking) {
            Part part = Part.byNumber(menu.value(DesignerData.PART));
            Box half = new Box(foot.x(), foot.y(), foot.w() / 2 - 2, foot.h());
            if (tab == 0) {
                small(graphics, Component.translatable("nerocoasters.part." + part.id()), half, Flat.TEXT,
                        Flat.Align.LEFT);
            } else if (tab == 2 && menu.value(DesignerData.GRAVITY) != 100) {
                small(graphics, say("gravity", String.format(Locale.ROOT, "%.2f", menu.value(DesignerData.GRAVITY) / 100.0)),
                        half, Flat.TEXT, Flat.Align.LEFT);
            } else if (tab == 3) {
                small(graphics, Names.facts(family()), foot, Flat.TEXT, Flat.Align.LEFT);
            }
            if (tab != 3 && menu.value(DesignerData.END_SPEED) > 0) {
                small(graphics, say("end_speed", tenths(menu.value(DesignerData.END_SPEED))),
                        new Box(foot.x() + foot.w() / 2, foot.y(), foot.w() / 2, foot.h()), Flat.SUBTLE,
                        Flat.Align.RIGHT);
            }
        }
        int y = DesignerLayout.PROBLEM.y();
        for (String line : TextFit.lines(message(none).getString(), (int) (view.w() / TextFit.SMALLEST), 2, font::width)) {
            Flat.text(graphics, font, line, view.x(), y, view.w(), messageColor(none), TextFit.SMALLEST, Flat.Align.LEFT);
            y += 8;
        }
        Box status = DesignerLayout.STATUS;
        if (flag(DesignerData.FLAG_BUILDING)) {
            int whole = two(DesignerData.WHOLE);
            int left = two(DesignerData.TIME_LEFT);
            Box bar = DesignerLayout.PROGRESS;
            small(graphics, say("progress", DeskScreen.count(whole - two(DesignerData.LEFT)), DeskScreen.count(whole),
                    String.format(Locale.ROOT, "%d:%02d", left / 60, left % 60)),
                    new Box(bar.x() + 3, bar.y() + 1, bar.w() - 6, 8), Flat.TEXT, Flat.Align.MIDDLE);
            CartState state = CartState.byNumber(menu.value(DesignerData.CART));
            small(graphics, say("cart." + state.name().toLowerCase(Locale.ROOT)), status,
                    state == CartState.WAITING || state == CartState.NONE ? Flat.WARN : Flat.SUBTLE, Flat.Align.LEFT);
        } else {
            small(graphics, say("floating"), status, Flat.SUBTLE, Flat.Align.LEFT);
            small(graphics, say("colours"), new Box(status.x() + 50, status.y(), status.w() - 100, status.h()), Flat.DIM,
                    Flat.Align.MIDDLE);
            small(graphics, say("heavy"), status, Flat.SUBTLE, Flat.Align.RIGHT);
        }
    }

    /** The one thing to know now: what is wrong and where, or what to do next. */
    private Component message(boolean none) {
        if (noted()) {
            return note;
        }
        if (!flag(DesignerData.FLAG_EDITABLE)) {
            return Component.translatable("nerocoasters.screen.read_only");
        }
        if (none) {
            return say("empty");
        }
        if (flag(DesignerData.FLAG_WORKING)) {
            return say("working");
        }
        Problem problem = problem();
        if (problem != Problem.NONE) {
            return Component.translatable("nerocoasters.problem." + problem.id(), menu.value(DesignerData.PROBLEM_NODE),
                    WHOLE.contains(problem) ? String.valueOf(menu.value(DesignerData.PROBLEM_VALUE) / 10)
                            : tenths(menu.value(DesignerData.PROBLEM_VALUE)));
        }
        return flag(DesignerData.FLAG_BROKEN) ? say("broken") : flag(DesignerData.FLAG_BUILDING) ? say("under_way")
                : flag(DesignerData.FLAG_PLAN) ? say("ready") : say("stands");
    }

    private int messageColor(boolean none) {
        if (noted()) {
            return noteBad ? Flat.DANGER : Flat.GOOD;
        }
        Problem problem = problem();
        if (none || !flag(DesignerData.FLAG_EDITABLE) || flag(DesignerData.FLAG_WORKING)) {
            return Flat.SUBTLE;
        }
        if (problem == Problem.NONE) {
            return flag(DesignerData.FLAG_BROKEN) ? Flat.WARN : Flat.GOOD;
        }
        return problem.stopsBuilding() || problem == Problem.STALLS ? Flat.DANGER : Flat.WARN;
    }

    private void paintNode(GuiGraphicsExtractor graphics) {
        int nodes = menu.value(DesignerData.NODES);
        middle(graphics, nodes == 0 ? "-" : say("node_number", menu.value(DesignerData.NODE) + 1, nodes).getString(),
                DesignerLayout.NODE_NUMBER, Flat.TEXT);
        for (int row = 0; row < TURNS.length && nodes > 0; row++) {
            boolean fixed = fixed(row);
            String value = row == 2 && !fixed ? Component.translatable("nerocoasters.node.auto").getString()
                    : menu.value(TURN_VALUE[row]) + "\u00B0";
            middle(graphics, value, DesignerLayout.turnValue(row), fixed ? Flat.LIME : Flat.SUBTLE);
        }
        if (nodes > 0) {
            middle(graphics, SectionChoice.number(section(), menu.value(DesignerData.NODE_SETTING)).getString(),
                    DesignerLayout.SETTING, section().adjustable() ? Flat.TEXT : Flat.SUBTLE);
        }
    }

    private void paintRide(GuiGraphicsExtractor graphics) {
        middle(graphics, say("cars", menu.value(DesignerData.CARS)).getString(), DesignerLayout.CARS, Flat.TEXT);
        middle(graphics, say("trains", menu.value(DesignerData.TRAINS)).getString(), DesignerLayout.TRAINS,
                menu.value(DesignerData.TRAINS) > menu.value(DesignerData.MOST_TRAINS) ? Flat.WARN : Flat.TEXT);
        boolean tested = menu.value(DesignerData.TOP_SPEED) > 0;
        for (int i = 0; i < RATINGS.length; i++) {
            Box row = DesignerLayout.rating(i);
            small(graphics, say(RATINGS[i]), new Box(row.x(), row.y(), 46, row.h()), Flat.TEXT, Flat.Align.LEFT);
            small(graphics, Component.literal(tested ? tenths(menu.value(DesignerData.EXCITEMENT + i)) : "-"),
                    new Box(row.x() + 142, row.y(), row.w() - 142, row.h()), Flat.TEXT, Flat.Align.RIGHT);
        }
        int seconds = menu.value(DesignerData.SECONDS);
        String[] values = {DeskScreen.count(menu.value(DesignerData.LENGTH)),
            DeskScreen.count(menu.value(DesignerData.HEIGHT)), tested ? tenths(menu.value(DesignerData.TOP_SPEED)) : "-",
            tested ? String.format(Locale.ROOT, "%d:%02d", seconds / 60, seconds % 60) : "-",
            tested ? tenths(menu.value(DesignerData.LEAST_SEAT)) + ".." + tenths(menu.value(DesignerData.MOST_SEAT)) : "-",
            tested ? tenths(menu.value(DesignerData.MOST_SIDE)) + " G" : "-"};
        for (int i = 0; i < FACTS.length; i++) {
            Box at = DesignerLayout.fact(i);
            small(graphics, say(FACTS[i]), new Box(at.x(), at.y(), 37, at.h()), Flat.SUBTLE, Flat.Align.LEFT);
            small(graphics, Component.literal(values[i]), new Box(at.x() + 38, at.y(), at.w() - 38, at.h()), Flat.TEXT,
                    Flat.Align.RIGHT);
        }
    }

    private static String tenths(int value) {
        return String.format(Locale.ROOT, "%.1f", value / 10.0);
    }

    private boolean overView(double x, double y) {
        return !covered() && DesignerLayout.VIEW.holds(x - leftPos, y - topPos);
    }

    @Override
    //? if >=1.21.9 {
    public boolean mouseClicked(MouseButtonEvent event, boolean twice) {
        if (event.button() == InputConstants.MOUSE_BUTTON_LEFT && overView(event.x(), event.y())) {
            turning = true;
            return true;
        }
        return super.mouseClicked(event, twice);
    }
    //?} else {
    /*public boolean mouseClicked(double x, double y, int button) {
        if (button == InputConstants.MOUSE_BUTTON_LEFT && overView(x, y)) {
            turning = true;
            return true;
        }
        return super.mouseClicked(x, y, button);
    }
    *///?}

    @Override
    //? if >=1.21.9 {
    public boolean mouseDragged(MouseButtonEvent event, double right, double down) {
        if (turning) {
            view = view.turned(right, down);
            return true;
        }
        return super.mouseDragged(event, right, down);
    }
    //?} else {
    /*public boolean mouseDragged(double x, double y, int button, double right, double down) {
        if (turning) {
            view = view.turned(right, down);
            return true;
        }
        return super.mouseDragged(x, y, button, right, down);
    }
    *///?}

    @Override
    //? if >=1.21.9 {
    public boolean mouseReleased(MouseButtonEvent event) {
        if (turning) {
            turning = false;
            return true;
        }
        return super.mouseReleased(event);
    }
    //?} else {
    /*public boolean mouseReleased(double x, double y, int button) {
        if (turning) {
            turning = false;
            return true;
        }
        return super.mouseReleased(x, y, button);
    }
    *///?}

    @Override
    //? if >=1.20.2 {
    public boolean mouseScrolled(double x, double y, double across, double steps) {
        if (overView(x, y)) {
            view = view.zoomed(steps);
            return true;
        }
        return super.mouseScrolled(x, y, across, steps);
    }
    //?} else {
    /*public boolean mouseScrolled(double x, double y, double steps) {
        if (overView(x, y)) {
            view = view.zoomed(steps);
            return true;
        }
        return super.mouseScrolled(x, y, steps);
    }
    *///?}
}
