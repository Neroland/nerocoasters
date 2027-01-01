package za.co.neroland.nerocoasters.client.screen;

import java.util.List;
import java.util.function.IntSupplier;

import org.jetbrains.annotations.Nullable;

import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.network.chat.Component;

import za.co.neroland.nerocoasters.client.screen.DesignerLayout.Box;
import za.co.neroland.nerocoasters.design.PlanCode;
import za.co.neroland.nerocoasters.menu.DeskMenu;
import za.co.neroland.nerocoasters.network.CoasterNetwork;
import za.co.neroland.nerocoasters.network.RidePayloads;
import za.co.neroland.nerocoasters.network.RidePayloads.Person;

/** The second page of a Control Desk: the ride's name, tickets, its timetable, its guests and who may run it. */
final class ParkPage {

    private static final String KEY = "nerocoasters.desk.";
    private static final int LISTS = 2;
    private static final String[] HEADINGS = {"operators", "near"};

    private final DeskScreen screen;
    private final DeskMenu menu;
    private EditBox name;
    private Flat.Push rename;
    private Flat.Push cheaper;
    private Flat.Push dearer;
    private Flat.Push photoCheaper;
    private Flat.Push photoDearer;
    private Flat.Push sooner;
    private Flat.Push later;
    private Flat.Push mobs;
    private Flat.Push payee;
    private Flat.Reading runs;
    private Flat.Reading operators;
    private final Flat.Push[][] acts = new Flat.Push[LISTS][DeskLayout.ROWS];
    private final Flat.Push[] nexts = new Flat.Push[LISTS];
    private final int[] pages = new int[LISTS];
    /** What stands in the field, kept until the desk knows it by that name; null until the player types. */
    private @Nullable String typed;
    private boolean filling;

    ParkPage(DeskScreen screen, DeskMenu menu) {
        this.screen = screen;
        this.menu = menu;
    }

    private static Component say(String key, Object... args) {
        return Component.translatable(KEY + key, args);
    }

    void build(Font font) {
        Box field = DeskLayout.NAME;
        name = screen.field(new EditBox(font, screen.left() + field.x() + 5, screen.top() + field.y() + 4, field.w() - 10, 10,
                say("name")));
        name.setBordered(false);
        name.setTextColor(Flat.TEXT);
        name.setMaxLength(PlanCode.NAME_LENGTH);
        name.setHint(say("name.hint"));
        fill(typed == null ? "" : typed);
        name.setResponder(text -> {
            if (!filling) {
                typed = text;
            }
        });
        rename = screen.own(DeskLayout.RENAME, Flat.Kind.PLAIN, say("rename"), say("rename.hover"), this::rename);
        cheaper = step(DeskLayout.CHEAPER, "-", "price.hover", () -> DeskMenu.price(-size(1, 10, 100)));
        dearer = step(DeskLayout.DEARER, "+", "price.hover", () -> DeskMenu.price(size(1, 10, 100)));
        photoCheaper = step(DeskLayout.PHOTO_CHEAPER, "-", "photo_price.hover",
                () -> DeskMenu.photoPrice(-size(1, 10, 100)));
        photoDearer = step(DeskLayout.PHOTO_DEARER, "+", "photo_price.hover",
                () -> DeskMenu.photoPrice(size(1, 10, 100)));
        sooner = step(DeskLayout.SOONER, "-", "every.hover", () -> DeskMenu.every(-size(5, 30, 30)));
        later = step(DeskLayout.LATER, "+", "every.hover", () -> DeskMenu.every(size(5, 30, 30)));
        mobs = screen.own(DeskLayout.MOBS, Flat.Kind.SWITCH, say("mobs"), say("mobs.hover"),
                () -> screen.press(DeskMenu.BUTTON_MOBS));
        payee = screen.own(DeskLayout.PAYEE, Flat.Kind.PLAIN, say("payee.you"), say("payee.hover"),
                () -> screen.press(DeskMenu.BUTTON_PAYEE));
        screen.readingAt(DeskLayout.PRICE).say(say("price.hover"));
        screen.readingAt(DeskLayout.PHOTO_PRICE).say(say("photo_price.hover"));
        screen.readingAt(DeskLayout.TAKINGS).say(say("takings.hover"));
        screen.readingAt(DeskLayout.EVERY).say(say("every.hover"));
        runs = screen.readingAt(DeskLayout.RUNS);
        screen.readingAt(DeskLayout.GUESTS).say(say("guests.hover"));
        for (int list = 0; list < LISTS; list++) {
            int which = list;
            Flat.Reading heading = screen.readingAt(DeskLayout.heading(list));
            heading.say(say(HEADINGS[list] + ".hover"));
            operators = list == 0 ? heading : operators;
            nexts[list] = screen.own(DeskLayout.next(list), Flat.Kind.PLAIN, Component.literal(">"), say("next.hover"),
                    () -> pages[which]++);
            for (int row = 0; row < DeskLayout.ROWS; row++) {
                int at = row;
                acts[list][row] = screen.own(DeskLayout.act(list, row), Flat.Kind.PLAIN,
                        Component.literal(list == 0 ? "x" : "+"), Component.empty(), () -> {
                            Person person = person(which, at);
                            if (person != null) {
                                screen.press((which == 0 ? DeskMenu.BUTTON_REMOVE : DeskMenu.BUTTON_ADD) + person.number());
                            }
                        });
            }
        }
    }

    /** A step whose size hangs on the keys held down. */
    private Flat.Push step(Box at, String label, String hover, IntSupplier button) {
        return screen.own(at, Flat.Kind.PLAIN, Component.literal(label), say(hover), () -> screen.press(button.getAsInt()));
    }

    private static int size(int plain, int shift, int control) {
        return PanelScreen.control() ? control : PanelScreen.shift() ? shift : plain;
    }

    private void fill(String text) {
        filling = true;
        name.setValue(text);
        filling = false;
    }

    /** Sends the name in the field. */
    void rename() {
        if (typed != null) {
            CoasterNetwork.sendToServer(new RidePayloads.RideName(menu.containerId, PlanCode.name(typed)));
        }
        name.setFocused(false);
        screen.setFocused(null);
    }

    /** The name's field while the player types in it. */
    @Nullable EditBox typing() {
        return name != null && name.isVisible() && name.isFocused() ? name : null;
    }

    private List<Person> people(int list) {
        RidePayloads.DeskInfo info = menu.info();
        return info == null ? List.of() : list == 0 ? info.operators() : info.near();
    }

    private @Nullable Person person(int list, int row) {
        List<Person> people = people(list);
        int at = DeskLayout.first(pages[list], people.size(), rows()) + row;
        return row < rows() && at < people.size() ? people.get(at) : null;
    }

    private int rows() {
        return DeskLayout.rows(menu.choosesPayee());
    }

    private String known() {
        return menu.info() == null ? "" : menu.info().name();
    }

    void refresh(boolean here) {
        boolean editable = menu.is(DeskMenu.EDITABLE);
        name.setVisible(here && editable);
        name.setEditable(here && editable);
        if (typed != null && !name.isFocused() && PlanCode.name(typed).equals(known())) {
            typed = null;
        }
        if (typed == null && !name.getValue().equals(known())) {
            fill(known());
        }
        rename.show(editable && typed != null && !PlanCode.name(typed).equals(known()), false);
        cheaper.show(menu.active(DeskMenu.price(-1)), false);
        dearer.show(menu.active(DeskMenu.price(1)), false);
        photoCheaper.show(menu.active(DeskMenu.photoPrice(-1)), false);
        photoDearer.show(menu.active(DeskMenu.photoPrice(1)), false);
        sooner.show(menu.active(DeskMenu.every(-5)), false);
        later.show(menu.active(DeskMenu.every(5)), false);
        mobs.say(screen.says("mobs.hover"));
        runs.say(screen.says("runs.hover"));
        operators.say(screen.says("operators.hover"));
        mobs.show(menu.active(DeskMenu.BUTTON_MOBS), menu.is(DeskMenu.MOBS));
        payee.there(here && menu.choosesPayee());
        if (menu.choosesPayee()) {
            String company = menu.info().company();
            payee.setMessage(company.isEmpty() ? say("payee.you") : say("payee.company", company));
        }
        for (int list = 0; list < LISTS; list++) {
            nexts[list].there(here && people(list).size() > rows());
            for (int row = 0; row < DeskLayout.ROWS; row++) {
                Person person = person(list, row);
                acts[list][row].there(here && person != null);
                if (person != null) {
                    acts[list][row].say(say(list == 0 ? "remove.hover" : "add.hover", person.name()));
                }
            }
        }
    }

    void plates(GuiGraphicsExtractor graphics, int x, int y) {
        for (Box box : List.of(DeskLayout.NAME, DeskLayout.PRICE, DeskLayout.PHOTO_PRICE, DeskLayout.EVERY, DeskLayout.RUNS,
                DeskLayout.GUESTS, DeskLayout.TAKINGS)) {
            Flat.well(graphics, x + box.x(), y + box.y(), box.w(), box.h());
        }
        for (int list = 0; list < LISTS; list++) {
            for (int row = 0; row < DeskLayout.ROWS; row++) {
                if (person(list, row) != null) {
                    Box box = DeskLayout.person(list, row);
                    Flat.well(graphics, x + box.x(), y + box.y(), box.w(), box.h());
                }
            }
        }
    }

    void paint(GuiGraphicsExtractor graphics, Font font) {
        caption(graphics, font, say("name"), DeskLayout.caption(DeskLayout.NAME));
        if (!menu.is(DeskMenu.EDITABLE)) {
            String called = known();
            value(graphics, font, called.isEmpty() ? "-" : called, DeskLayout.NAME, Flat.Align.LEFT);
        }
        caption(graphics, font, say("price"), DeskLayout.caption(
                new Box(DeskLayout.CHEAPER.x(), DeskLayout.CHEAPER.y(), DeskLayout.MOBS.w(), 16)));
        caption(graphics, font, say("photo_price"), DeskLayout.caption(
                new Box(DeskLayout.PHOTO_CHEAPER.x(), DeskLayout.PHOTO_CHEAPER.y(), DeskLayout.MOBS.w(), 16)));
        caption(graphics, font, screen.says("every"), DeskLayout.caption(
                new Box(DeskLayout.SOONER.x(), DeskLayout.SOONER.y(), DeskLayout.MOBS.w(), 16)));
        value(graphics, font, price(DeskMenu.PRICE, "price.off"), DeskLayout.PRICE, Flat.Align.MIDDLE);
        value(graphics, font, price(DeskMenu.PHOTO_PRICE, "photo_price.off"), DeskLayout.PHOTO_PRICE, Flat.Align.MIDDLE);
        value(graphics, font, say("time", menu.value(DeskMenu.EVERY)).getString(), DeskLayout.EVERY, Flat.Align.MIDDLE);
        total(graphics, font, screen.says("runs"), menu.both(DeskMenu.RUNS), DeskLayout.RUNS);
        total(graphics, font, say("guests"), menu.both(DeskMenu.GUESTS), DeskLayout.GUESTS);
        total(graphics, font, say("takings"), menu.both(DeskMenu.TAKINGS), DeskLayout.TAKINGS);
        for (int list = 0; list < LISTS; list++) {
            caption(graphics, font, say(HEADINGS[list]), DeskLayout.heading(list));
            for (int row = 0; row < DeskLayout.ROWS; row++) {
                Person person = person(list, row);
                Box at = DeskLayout.person(list, row);
                if (person != null) {
                    value(graphics, font, person.name(), at, Flat.Align.LEFT);
                }
            }
            if (people(list).isEmpty()) {
                Box at = DeskLayout.person(list, 0);
                String key = !menu.is(DeskMenu.EDITABLE) ? "people.owner" : HEADINGS[list] + ".none";
                int y = at.y();
                for (String line : TextFit.lines(say(key).getString(), (int) (at.w() / TextFit.SMALLEST), 3, font::width)) {
                    Flat.text(graphics, font, line, at.x(), y, at.w(), Flat.DIM, TextFit.SMALLEST, Flat.Align.LEFT);
                    y += 8;
                }
            }
        }
    }

    /** One of the prices in words; {@code off} where nobody can ask for any. */
    private String price(int index, String off) {
        int price = menu.value(index);
        return (menu.value(DeskMenu.MOST_PRICE) == 0 ? say(off) : price == 0 ? say("price.free")
                : say("price.credits", DeskScreen.count(price))).getString();
    }

    private static void caption(GuiGraphicsExtractor graphics, Font font, Component text, Box at) {
        Flat.caption(graphics, font, text, at.x(), at.y(), at.w(), Flat.Align.LEFT);
    }

    private static void value(GuiGraphicsExtractor graphics, Font font, String text, Box at, Flat.Align align) {
        Flat.text(graphics, font, text, at.x() + 4, at.y() + (at.h() - 8) / 2, at.w() - 8, Flat.TEXT, align);
    }

    private static void total(GuiGraphicsExtractor graphics, Font font, Component name, int total, Box at) {
        Flat.caption(graphics, font, name, at.x() + 4, at.y() + 3, at.w() - 8, Flat.Align.LEFT);
        Flat.text(graphics, font, DeskScreen.count(total), at.x() + 4, at.y() + 11, at.w() - 8, Flat.TEXT, Flat.Align.LEFT);
    }
}
