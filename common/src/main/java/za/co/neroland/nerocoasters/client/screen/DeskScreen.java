package za.co.neroland.nerocoasters.client.screen;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

import com.mojang.blaze3d.platform.InputConstants;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.EditBox;
//? if >=1.21.9 {
import net.minecraft.client.input.KeyEvent;
//?}
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.world.entity.player.Inventory;

import za.co.neroland.nerocoasters.block.PowerInletBlockEntity;
import za.co.neroland.nerocoasters.client.screen.DesignerLayout.Box;
import za.co.neroland.nerocoasters.menu.DeskMenu;
import za.co.neroland.nerocoasters.menu.DeskTrains;
import za.co.neroland.nerocoasters.menu.Names;
import za.co.neroland.nerocoasters.ride.Dispatch;
import za.co.neroland.nerocoasters.ride.Livery;
import za.co.neroland.nerocoasters.ride.RideStatus;
import za.co.neroland.nerocoasters.ride.RideTrack;
import za.co.neroland.nerocoasters.ride.TrainState;
import za.co.neroland.nerocoasters.server.RidePower;
import za.co.neroland.nerocoasters.track.Section;

/** A Control Desk: what the ride is doing and what it needs, its train, its power, and the buttons that run it. */
public class DeskScreen extends PanelScreen<DeskMenu> {

    private static final int WIDTH = DeskLayout.WIDTH;
    private static final int HEIGHT = DeskLayout.HEIGHT;
    private static final int INNER = WIDTH - 2 * PAD;
    private static final int GAP = 4;
    private static final int STATUS_Y = 20;
    private static final int STATUS_H = 36;
    private static final int TRAIN_Y = 66;
    private static final int TRAIN_H = 16;
    private static final int TRAIN_W = 160;
    private static final int CAR_W = 17;
    private static final int POWER_Y = 91;
    private static final int POWER_H = 8;
    /** The ride as a line, with its blocks and trains. */
    private static final int LINE_Y = 109;
    private static final int LINE_H = 12;
    private static final int LINE_IN = 4;
    private static final int LINE_W = INNER - 2 * LINE_IN;
    private static final int TRAINS_Y = 125;
    private static final int TRAINS_H = 16;
    private static final int COUNT_W = 58;
    private static final int SIGN_W = 18;
    private static final int STORE_X = PAD + 2 * SIGN_W + COUNT_W + 2 * GAP;
    private static final int STORE_W = (INNER - 2 * SIGN_W - COUNT_W - 3 * GAP) / 2;
    private static final int FACTS_Y = 144;
    private static final int FACTS_H = 20;
    private static final int BUTTONS_Y = 167;
    private static final int LOWER_Y = 187;
    private static final int PAINT_Y = 207;
    private static final int PAINT_ROW = 9;
    private static final int SWATCH = 10;
    private static final int PAINT_X = WIDTH - PAD - Livery.PAINTS * SWATCH;
    private static final String[] TABS = {"ride", "park"};
    private static final int PARK = 1;
    private static final String[] FACTS = {"length", "seconds", "top_speed", "hardest"};

    private Flat.Push send;
    private Flat.Push stop;
    private Flat.Push open;
    private Flat.Push dispatch;
    private Flat.Push takeCar;
    private Flat.Push fewer;
    private Flat.Push more;
    private Flat.Push store;
    private Flat.Push bring;
    private Flat.Reading trains;
    private Flat.Reading line;
    private Flat.Reading power;
    private final List<Flat.Push> paints = new ArrayList<>();
    private final List<Flat.Push> tabs = new ArrayList<>();
    /** What is on each page. */
    private final List<List<Flat.Piece>> pages = List.of(new ArrayList<>(), new ArrayList<>());
    private final ParkPage park;
    private Flat.Reading rights;
    private int tab;

    public DeskScreen(DeskMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title, WIDTH, HEIGHT);
        park = new ParkPage(this, menu);
    }

    int left() {
        return leftPos;
    }

    int top() {
        return topPos;
    }

    EditBox field(EditBox field) {
        return addRenderableWidget(field);
    }

    Flat.Reading readingAt(Box at) {
        return reading(at.x(), at.y(), at.w(), at.h());
    }

    /** A button that does more than press one of the menu's. */
    Flat.Push own(Box at, Flat.Kind kind, Component label, Component hover, Runnable press) {
        return addRenderableWidget(new Flat.Push(leftPos + at.x(), topPos + at.y(), at.w(), at.h(), kind, label, hover, () -> {
            press.run();
            refresh();
        }));
    }

    @Override
    protected void build() {
        tabs.clear();
        for (int i = 0; i < TABS.length; i++) {
            int page = i;
            tabs.add(own(DeskLayout.tab(i), Flat.Kind.PLAIN, Component.translatable("nerocoasters.desk.tab." + TABS[i]),
                    Component.translatable("nerocoasters.desk.tab." + TABS[i] + ".hover"), () -> turnTo(page)));
        }
        rights = readingAt(DeskLayout.RIGHTS);
        page(0, this::buildRide);
        page(PARK, () -> park.build(font));
    }

    private void turnTo(int page) {
        tab = page;
        refresh();
    }

    /** Everything {@code build} adds is on page {@code number}. */
    private void page(int number, Runnable build) {
        int before = children().size();
        build.run();
        pages.get(number).clear();
        children().stream().skip(before).filter(Flat.Piece.class::isInstance).map(Flat.Piece.class::cast)
                .forEach(pages.get(number)::add);
    }

    private void buildRide() {
        int half = (INNER - GAP) / 2;
        send = push(PAD, BUTTONS_Y, half, 18, Flat.Kind.MAIN, Component.translatable("nerocoasters.desk.send"),
                Component.translatable("nerocoasters.desk.send.hover"), DeskMenu.BUTTON_SEND);
        stop = push(PAD + half + GAP, BUTTONS_Y, half, 18, Flat.Kind.STOP, Component.empty(),
                Component.translatable("nerocoasters.desk.stop.hover"), DeskMenu.BUTTON_STOP);
        int third = (INNER - 2 * GAP) / 3;
        open = push(PAD, LOWER_Y, third, 16, Flat.Kind.SWITCH, Component.translatable("nerocoasters.desk.open"),
                Component.translatable("nerocoasters.desk.open.hover"), DeskMenu.BUTTON_OPEN);
        dispatch = push(PAD + third + GAP, LOWER_Y, third, 16, Flat.Kind.PLAIN, Component.empty(),
                Component.translatable("nerocoasters.desk.dispatch.hover"), DeskMenu.BUTTON_DISPATCH);
        takeCar = push(PAD + 2 * (third + GAP), LOWER_Y, third, 16, Flat.Kind.PLAIN,
                Component.translatable("nerocoasters.desk.take_car"),
                Component.translatable("nerocoasters.desk.take_car.hover"), DeskMenu.BUTTON_TAKE_CAR);
        reading(PAD, TRAIN_Y, TRAIN_W, TRAIN_H).say(Component.translatable("nerocoasters.desk.train.hover"));
        reading(PAD + TRAIN_W + GAP, TRAIN_Y, INNER - TRAIN_W - GAP, TRAIN_H)
                .say(Component.translatable("nerocoasters.desk.speed.hover"));
        power = reading(PAD, POWER_Y, INNER, POWER_H);
        line = reading(PAD, LINE_Y, INNER, LINE_H);
        fewer = push(PAD, TRAINS_Y, SIGN_W, TRAINS_H, Flat.Kind.PLAIN, Component.literal("-"),
                Component.translatable("nerocoasters.desk.fewer_trains.hover"), DeskMenu.BUTTON_FEWER_TRAINS);
        trains = reading(PAD + SIGN_W + 1, TRAINS_Y, COUNT_W, TRAINS_H);
        more = push(PAD + SIGN_W + COUNT_W + 2, TRAINS_Y, SIGN_W, TRAINS_H, Flat.Kind.PLAIN, Component.literal("+"),
                Component.empty(), DeskMenu.BUTTON_MORE_TRAINS);
        store = push(STORE_X, TRAINS_Y, STORE_W, TRAINS_H, Flat.Kind.SWITCH,
                Component.translatable("nerocoasters.desk.store"),
                Component.translatable("nerocoasters.desk.store.hover"), DeskMenu.BUTTON_STORE);
        bring = push(STORE_X + STORE_W + GAP, TRAINS_Y, STORE_W, TRAINS_H, Flat.Kind.PLAIN,
                Component.translatable("nerocoasters.desk.bring_back"),
                Component.translatable("nerocoasters.desk.bring_back.hover"), DeskMenu.BUTTON_BRING_BACK);
        paints.clear();
        for (Livery.Coat coat : Livery.Coat.values()) {
            for (int paint = 0; paint < Livery.PAINTS; paint++) {
                paints.add(swatch(PAINT_X + paint * SWATCH, PAINT_Y + coat.ordinal() * PAINT_ROW, SWATCH - 1, PAINT_ROW - 2,
                        coat, paint, DeskMenu.BUTTON_PAINT));
            }
        }
        for (int i = 0; i < FACTS.length; i++) {
            reading(factX(i), FACTS_Y, factW(), FACTS_H)
                    .say(Component.translatable("nerocoasters.desk." + FACTS[i] + ".hover"));
        }
    }

    private static int factW() {
        return (INNER - 3 * GAP) / 4;
    }

    private static int factX(int i) {
        return PAD + i * (factW() + GAP);
    }

    private RideStatus status() {
        return RideStatus.byNumber(menu.value(DeskMenu.STATUS));
    }

    @Override
    protected void refresh() {
        for (int i = 0; i < tabs.size(); i++) {
            boolean here = i == tab;
            tabs.get(i).show(true, here);
            pages.get(i).forEach(piece -> piece.there(here));
        }
        rights.there(menu.is(DeskMenu.RIDE) && !menu.is(DeskMenu.EDITABLE));
        rights.say(Component.translatable(menu.is(DeskMenu.RUNNABLE) ? "nerocoasters.desk.operator.hover"
                : "nerocoasters.screen.read_only"));
        park.refresh(tab == PARK);
        boolean halted = menu.is(DeskMenu.HALTED);
        send.show(menu.active(DeskMenu.BUTTON_SEND), false);
        stop.show(menu.active(DeskMenu.BUTTON_STOP), halted);
        stop.setMessage(Component.translatable(halted ? "nerocoasters.desk.resume" : "nerocoasters.desk.stop"));
        open.show(menu.active(DeskMenu.BUTTON_OPEN), menu.is(DeskMenu.OPEN));
        dispatch.show(menu.active(DeskMenu.BUTTON_DISPATCH), false);
        dispatch.setMessage(Component.translatable("nerocoasters.dispatch."
                + Dispatch.byNumber(menu.value(DeskMenu.DISPATCH)).id()));
        takeCar.show(menu.active(DeskMenu.BUTTON_TAKE_CAR), false);
        trains();
        for (int i = 0; i < paints.size(); i++) {
            paints.get(i).show(menu.active(DeskMenu.BUTTON_PAINT + i),
                    menu.value(DeskMenu.PAINT + i / Livery.PAINTS) == i % Livery.PAINTS);
        }
        power.say(menu.is(DeskMenu.FREE_POWER) ? Component.translatable("nerocoasters.desk.power.free.hover")
                : Component.translatable("nerocoasters.desk.power.hover", menu.value(DeskMenu.INLETS), RidePower.REACH));
    }

    private void trains() {
        int cars = menu.value(DeskMenu.CARS);
        int most = menu.value(DeskMenu.MOST_TRAINS);
        boolean transfer = menu.is(DeskMenu.TRANSFER);
        fewer.show(menu.active(DeskMenu.BUTTON_FEWER_TRAINS), false);
        more.show(menu.active(DeskMenu.BUTTON_MORE_TRAINS), false);
        more.say(menu.value(DeskMenu.TRAINS) < most ? Component.translatable("nerocoasters.desk.more_trains.hover", cars)
                : Component.translatable("nerocoasters.desk.trains_full.hover", most));
        store.show(menu.active(DeskMenu.BUTTON_STORE), menu.is(DeskMenu.STORING));
        bring.show(menu.active(DeskMenu.BUTTON_BRING_BACK), false);
        store.say(Component.translatable(transfer ? "nerocoasters.desk.store.hover" : "nerocoasters.desk.no_transfer.hover"));
        bring.say(Component.translatable(
                transfer ? "nerocoasters.desk.bring_back.hover" : "nerocoasters.desk.no_transfer.hover"));
        trains.say(Component.translatable("nerocoasters.desk.trains.hover", menu.value(DeskMenu.STORED)));
        MutableComponent told = Component.translatable("nerocoasters.desk.line.hover");
        for (int i = 0; i < RideTrack.MOST_TRAINS; i++) {
            int sent = menu.value(DeskMenu.TRAIN + i);
            if (sent != 0) {
                DeskTrains.Train train = DeskTrains.train(sent);
                told.append("\n").append(train.state() == TrainState.STORED
                        ? Component.translatable("nerocoasters.desk.line.stored", i + 1)
                        : Component.translatable("nerocoasters.desk.line.train", i + 1, train.block(),
                                Component.translatable("nerocoasters.train." + train.state().id())));
            }
        }
        line.say(told);
    }

    private static int color(TrainState state) {
        return switch (state) {
            case BOARDING, RUNNING -> Flat.GOOD;
            case NO_POWER, WAITING -> Flat.WARN;
            case STOPPED, STALLED -> Flat.DANGER;
            default -> Flat.DIM;
        };
    }

    private static int lineX(int at) {
        return PAD + LINE_IN + at * (LINE_W - 1) / DeskTrains.LAP;
    }

    /** The track laid out straight: a mark where each block ends, lime for a station, and the trains in their colours. */
    private void line(GuiGraphicsExtractor graphics, int x, int y) {
        Flat.well(graphics, x + PAD, y, INNER, LINE_H);
        graphics.fill(x + PAD + LINE_IN, y + 5, x + PAD + LINE_IN + LINE_W, y + 7, Flat.EDGE);
        for (int i = 0; i < menu.value(DeskMenu.BLOCK_COUNT); i++) {
            DeskTrains.Block block = DeskTrains.block(menu.value(DeskMenu.BLOCK + i));
            int at = x + lineX(block.at());
            graphics.fill(at, y + 2, at + 1, y + LINE_H - 2, block.kind() == Section.STATION ? Flat.LIME : Flat.SUBTLE);
        }
        for (int i = 0; i < RideTrack.MOST_TRAINS; i++) {
            int sent = menu.value(DeskMenu.TRAIN + i);
            if (sent != 0) {
                DeskTrains.Train train = DeskTrains.train(sent);
                int at = Math.max(PAD + 1, Math.min(PAD + INNER - 8, lineX(train.at()) - 3)) + x;
                int top = train.state() == TrainState.STORED ? y + 8 : y + 4;
                graphics.fill(at, top, at + 7, top + (train.state() == TrainState.STORED ? 3 : 4), color(train.state()));
            }
        }
    }

    private int capacity() {
        return menu.value(DeskMenu.INLETS) * PowerInletBlockEntity.CAPACITY;
    }

    private int color() {
        if (!menu.is(DeskMenu.RIDE)) {
            return Flat.WARN;
        }
        return switch (status()) {
            case BOARDING, RUNNING -> Flat.GOOD;
            case BROKEN, STOPPED, STALLED -> Flat.DANGER;
            default -> Flat.WARN;
        };
    }

    @Override
    protected void plates(GuiGraphicsExtractor graphics, int x, int y) {
        if (tab == PARK) {
            park.plates(graphics, x, y);
            return;
        }
        Flat.well(graphics, x + PAD, y + STATUS_Y, INNER, STATUS_H);
        graphics.fill(x + PAD, y + STATUS_Y, x + PAD + 4, y + STATUS_Y + STATUS_H, color());
        Flat.well(graphics, x + PAD, y + TRAIN_Y, TRAIN_W, TRAIN_H);
        train(graphics, x + PAD + 5, y + TRAIN_Y + 4);
        Flat.well(graphics, x + PAD + TRAIN_W + GAP, y + TRAIN_Y, INNER - TRAIN_W - GAP, TRAIN_H);
        int capacity = capacity();
        int share = menu.is(DeskMenu.FREE_POWER) ? 1000 : capacity == 0 ? 0 : (int) (1000L * menu.energy() / capacity);
        Flat.bar(graphics, x + PAD, y + POWER_Y, INNER, POWER_H, share, share < 100 ? Flat.DANGER : Flat.LIME);
        line(graphics, x, y + LINE_Y);
        Flat.well(graphics, x + PAD + SIGN_W + 1, y + TRAINS_Y, COUNT_W, TRAINS_H);
        for (int i = 0; i < FACTS.length; i++) {
            Flat.well(graphics, x + factX(i), y + FACTS_Y, factW(), FACTS_H);
        }
    }

    /** A block for each car, front car right, and an outline for each more the station has room for. */
    private void train(GuiGraphicsExtractor graphics, int x, int y) {
        int cars = menu.value(DeskMenu.CARS);
        int places = Math.min(RideTrack.MOST_CARS, Math.max(cars, menu.value(DeskMenu.LONGEST)));
        for (int i = 0; i < places; i++) {
            int left = x + (places - 1 - i) * (CAR_W + 2);
            if (i >= cars) {
                Flat.frame(graphics, left, y, CAR_W, 7, Flat.WELL, Flat.EDGE);
                continue;
            }
            graphics.fill(left, y, left + CAR_W, y + 7, i == 0 ? Flat.LIME : Flat.SUBTLE);
            graphics.fill(left + 3, y + 7, left + 6, y + 9, Flat.DIM);
            graphics.fill(left + CAR_W - 6, y + 7, left + CAR_W - 3, y + 9, Flat.DIM);
            if (i > 0) {
                graphics.fill(left + CAR_W, y + 4, left + CAR_W + 2, y + 6, Flat.DIM);
            }
        }
    }

    @Override
    protected void paint(GuiGraphicsExtractor graphics) {
        boolean ride = menu.is(DeskMenu.RIDE);
        if (ride && !menu.is(DeskMenu.EDITABLE)) {
            Box at = DeskLayout.RIGHTS;
            Flat.caption(graphics, font, Component.translatable(menu.is(DeskMenu.RUNNABLE) ? "nerocoasters.desk.operator"
                    : "nerocoasters.desk.look"), at.x(), at.y(), at.w(), Flat.Align.RIGHT);
        }
        if (tab == PARK) {
            park.paint(graphics, font);
            return;
        }
        String key = ride ? "nerocoasters.status." + status().id() : "nerocoasters.desk.no_ride";
        Flat.text(graphics, font, Component.translatable(key, RidePower.REACH).getString(), PAD + 9, STATUS_Y + 4, INNER - 14,
                color(), 1.4F, Flat.Align.LEFT);
        int y = STATUS_Y + 18;
        for (String line : TextFit.lines(Component.translatable(key + ".hint").getString(),
                (int) ((INNER - 14) / TextFit.SMALLEST), 2, font::width)) {
            Flat.text(graphics, font, line, PAD + 9, y, INNER - 14, Flat.TEXT, TextFit.SMALLEST, Flat.Align.LEFT);
            y += 8;
        }
        Flat.caption(graphics, font, Component.translatable("nerocoasters.desk.train", menu.value(DeskMenu.CARS),
                menu.value(DeskMenu.LONGEST), menu.value(DeskMenu.RIDERS)), PAD, TRAIN_Y - 8, TRAIN_W, Flat.Align.LEFT);
        int speedX = PAD + TRAIN_W + GAP;
        int speedW = WIDTH - PAD - speedX;
        Flat.caption(graphics, font, Component.translatable("nerocoasters.desk.speed"), speedX, TRAIN_Y - 8, speedW,
                Flat.Align.LEFT);
        Flat.text(graphics, font, speed(menu.value(DeskMenu.SPEED)), speedX + 4, TRAIN_Y + 4, speedW - 8, Flat.TEXT,
                Flat.Align.MIDDLE);
        Flat.caption(graphics, font, Component.translatable("nerocoasters.desk.power"), PAD, POWER_Y - 8, 60,
                Flat.Align.LEFT);
        Flat.caption(graphics, font, menu.is(DeskMenu.FREE_POWER) ? Component.translatable("nerocoasters.desk.power.free")
                : Component.translatable("nerocoasters.screen.energy", count(menu.energy()), count(capacity())),
                PAD + 60, POWER_Y - 8, INNER - 60, Flat.Align.RIGHT);
        Flat.caption(graphics, font, Component.translatable("nerocoasters.desk.line", menu.value(DeskMenu.BLOCK_COUNT)),
                PAD, LINE_Y - 8, INNER, Flat.Align.LEFT);
        Flat.text(graphics, font, Component.translatable("nerocoasters.desk.trains", menu.value(DeskMenu.TRAINS),
                menu.value(DeskMenu.MOST_TRAINS)).getString(), PAD + SIGN_W + 3, TRAINS_Y + 4, COUNT_W - 4, Flat.TEXT,
                Flat.Align.MIDDLE);
        facts(graphics);
        for (Livery.Coat coat : Livery.Coat.values()) {
            Flat.caption(graphics, font, Names.coat(coat), PAD, PAINT_Y + coat.ordinal() * PAINT_ROW, PAINT_X - PAD - 4,
                    Flat.Align.LEFT);
        }
    }

    @Override
    //? if >=1.21.9 {
    public boolean keyPressed(KeyEvent event) {
        EditBox field = park.typing();
        if (field == null || event.key() == InputConstants.KEY_ESCAPE || event.key() == InputConstants.KEY_TAB) {
            return super.keyPressed(event);
        }
        if (event.key() == InputConstants.KEY_RETURN || event.key() == InputConstants.KEY_NUMPADENTER) {
            park.rename();
            return true;
        }
        field.keyPressed(event);
        return true;
    }
    //?} else {
    /*public boolean keyPressed(int key, int scan, int modifiers) {
        EditBox field = park.typing();
        if (field == null || key == InputConstants.KEY_ESCAPE || key == InputConstants.KEY_TAB) {
            return super.keyPressed(key, scan, modifiers);
        }
        if (key == InputConstants.KEY_RETURN || key == InputConstants.KEY_NUMPADENTER) {
            park.rename();
            return true;
        }
        field.keyPressed(key, scan, modifiers);
        return true;
    }
    *///?}

    private void facts(GuiGraphicsExtractor graphics) {
        boolean tested = menu.is(DeskMenu.TESTED);
        String none = "-";
        int length = menu.value(DeskMenu.LENGTH);
        String[] values = {
            length == 0 ? none : Component.translatable("nerocoasters.desk.blocks", length).getString(),
            tested ? Component.translatable("nerocoasters.desk.time", menu.value(DeskMenu.SECONDS)).getString() : none,
            tested ? Component.translatable("nerocoasters.desk.a_second.short", tenth(menu.value(DeskMenu.TOP_SPEED)))
                    .getString() : none,
            tested ? String.format(Locale.ROOT, "%.1f G", menu.value(DeskMenu.HARDEST) / 100.0) : none
        };
        for (int i = 0; i < FACTS.length; i++) {
            Flat.caption(graphics, font, Component.translatable("nerocoasters.desk." + FACTS[i]), factX(i) + 4, FACTS_Y + 3,
                    factW() - 8, Flat.Align.LEFT);
            Flat.text(graphics, font, values[i], factX(i) + 4, FACTS_Y + 11, factW() - 8, Flat.TEXT, Flat.Align.LEFT);
        }
    }

    private static String speed(int tenths) {
        return Component.translatable("nerocoasters.desk.a_second", tenth(tenths)).getString();
    }

    private static String tenth(int tenths) {
        return String.format(Locale.ROOT, "%.1f", tenths / 10.0);
    }

    static String count(int number) {
        return String.format(Locale.ROOT, "%,d", number);
    }
}
