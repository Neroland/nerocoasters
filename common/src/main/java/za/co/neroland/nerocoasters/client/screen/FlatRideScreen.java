package za.co.neroland.nerocoasters.client.screen;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.Slot;

import za.co.neroland.nerocoasters.client.screen.DesignerLayout.Box;
import za.co.neroland.nerocoasters.flat.FlatKind;
import za.co.neroland.nerocoasters.flat.FlatProgram;
import za.co.neroland.nerocoasters.menu.FlatMenu;
import za.co.neroland.nerocoasters.menu.Names;
import za.co.neroland.nerocoasters.physics.Rating;
import za.co.neroland.nerocoasters.ride.CartState;
import za.co.neroland.nerocoasters.ride.Livery;
import za.co.neroland.nerocoasters.ride.RideStatus;
import za.co.neroland.nerocoasters.server.BuildRun;

/** The base of a flat ride: how the ride is, how big it is, what its frame still needs, and its colours. */
public class FlatRideScreen extends PanelScreen<FlatMenu> {

    private static final String KEY = "nerocoasters.flat.";
    private static final String PLAN = "nerocoasters.plan.";
    private static final String[] SIZES = {"small", "medium", "large"};
    private static final String[] FACTS = {"guests", "room", "energy", "time"};
    private static final String[] RATINGS = {"excitement", "intensity", "nausea"};
    private static final Livery.Coat[] COATS = {Livery.Coat.SUPPORTS, Livery.Coat.CARS};

    private final List<Flat.Push> sizes = new ArrayList<>();
    private final List<Flat.Push> paints = new ArrayList<>();
    private final List<Flat.Reading> readings = new ArrayList<>();
    private Flat.Push build;
    private Flat.Push stop;
    private Flat.Push takeCart;
    private Flat.Push repairs;
    private Flat.Push finishNow;
    private Flat.Reading supports;

    public FlatRideScreen(FlatMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title, FlatRideLayout.WIDTH, FlatRideLayout.HEIGHT);
    }

    static Component say(String key, Object... args) {
        return Component.translatable(KEY + key, args);
    }

    /** What a size, by its number, is called. */
    static Component size(int size) {
        return say("size." + SIZES[Math.max(0, Math.min(SIZES.length - 1, size))]);
    }

    static Component room(FlatKind kind, int size) {
        int[] room = FlatPicture.room(kind, size);
        return say("room.of", room[0], room[1], room[2]);
    }

    static int seconds(FlatKind kind, int size) {
        return (int) Math.round(new FlatProgram(FlatPicture.of(kind, size), 1, 0).seconds());
    }

    private Flat.Push push(Box at, Flat.Kind kind, Component label, Component hover, int button) {
        return push(at.x(), at.y(), at.w(), at.h(), kind, label, hover, button);
    }

    private Flat.Reading reading(Box at) {
        return reading(at.x(), at.y(), at.w(), at.h());
    }

    private static Component plan(String key) {
        return Component.translatable(PLAN + key);
    }

    @Override
    protected void build() {
        sizes.clear();
        paints.clear();
        readings.clear();
        for (int i = 0; i < FlatKind.SIZES; i++) {
            sizes.add(push(FlatRideLayout.size(i), Flat.Kind.PLAIN, size(i), Component.empty(), FlatMenu.BUTTON_SIZE + i));
        }
        build = push(FlatRideLayout.BUILD, Flat.Kind.MAIN, plan("build"), say("build.hover"), FlatMenu.BUTTON_BUILD);
        stop = push(FlatRideLayout.BUILD, Flat.Kind.STOP, plan("stop"), say("stop.hover"), FlatMenu.BUTTON_STOP);
        takeCart = push(FlatRideLayout.TAKE_CART, Flat.Kind.PLAIN, plan("take_cart"), plan("take_cart.hover"),
                FlatMenu.BUTTON_TAKE_CART);
        repairs = push(FlatRideLayout.REPAIRS, Flat.Kind.SWITCH, plan("repairs"), say("repairs.hover"),
                FlatMenu.BUTTON_REPAIRS);
        finishNow = push(FlatRideLayout.FINISH_NOW, Flat.Kind.PLAIN, plan("finish_now"), say("finish_now.hover"),
                FlatMenu.BUTTON_FINISH_NOW);
        for (int row = 0; row < COATS.length; row++) {
            for (int paint = 0; paint < Livery.PAINTS; paint++) {
                Box at = FlatRideLayout.paint(row, paint);
                paints.add(swatch(at.x(), at.y(), at.w(), at.h(), COATS[row], paint, FlatMenu.BUTTON_PAINT));
            }
        }
        for (int i = 0; i < FACTS.length; i++) {
            Flat.Reading fact = reading(FlatRideLayout.fact(i));
            fact.say(say(FACTS[i] + ".hover"));
            readings.add(fact);
        }
        for (int i = 0; i < RATINGS.length; i++) {
            Flat.Reading rating = reading(FlatRideLayout.rating(i));
            rating.say(plan(RATINGS[i] + ".hover"));
            readings.add(rating);
        }
        supports = reading(FlatRideLayout.SUPPORTS);
    }

    private boolean ride() {
        return menu.flag(FlatMenu.FLAG_RIDE);
    }

    private FlatKind kind() {
        return FlatKind.byNumber(menu.value(FlatMenu.KIND));
    }

    @Override
    protected void refresh() {
        FlatKind kind = kind();
        for (int i = 0; i < sizes.size(); i++) {
            int[] room = FlatPicture.room(kind, i);
            sizes.get(i).show(menu.active(FlatMenu.BUTTON_SIZE + i), ride() && menu.value(FlatMenu.SIZE) == i);
            sizes.get(i).say(say("size.hover", size(i), kind.cabins(i) * kind.seats().size(),
                    FlatPicture.of(kind, i).frame().size(), room[0], room[1], room[2]));
        }
        // Without a cart nothing is being laid yet, so Build says what is missing.
        boolean laying = menu.flag(FlatMenu.FLAG_BUILDING) && menu.flag(FlatMenu.FLAG_HAS_CART);
        build.there(!laying);
        build.show(menu.active(FlatMenu.BUTTON_BUILD), false);
        stop.there(laying);
        stop.show(menu.active(FlatMenu.BUTTON_STOP), false);
        takeCart.show(menu.active(FlatMenu.BUTTON_TAKE_CART), false);
        repairs.show(menu.active(FlatMenu.BUTTON_REPAIRS), menu.flag(FlatMenu.FLAG_REPAIRS));
        finishNow.there(menu.flag(FlatMenu.FLAG_CREATIVE));
        finishNow.show(menu.active(FlatMenu.BUTTON_FINISH_NOW), false);
        for (int i = 0; i < paints.size(); i++) {
            Livery.Coat coat = COATS[i / Livery.PAINTS];
            int paint = i % Livery.PAINTS;
            paints.get(i).show(menu.active(FlatMenu.BUTTON_PAINT + coat.ordinal() * Livery.PAINTS + paint),
                    ride() && menu.value(FlatMenu.PAINT + coat.ordinal()) == paint);
        }
        supports.there(ride());
        supports.say(say("supports.hover", menu.value(FlatMenu.WHOLE), menu.value(FlatMenu.LEFT),
                DeskScreen.count(menu.have())));
    }

    private RideStatus status() {
        return RideStatus.byNumber(menu.value(FlatMenu.STATUS));
    }

    private int color() {
        return ride() ? DeskScreen.color(status()) : Flat.WARN;
    }

    /** What to do next. */
    private Component hint() {
        if (!ride()) {
            return say("no_ride.hint");
        }
        CartState cart = CartState.byNumber(menu.value(FlatMenu.CART));
        if (menu.value(FlatMenu.LEFT) > 0) {
            if (cart == CartState.WAITING) {
                BuildRun.Halt[] halts = BuildRun.Halt.values();
                BuildRun.Halt halt = halts[Math.floorMod(menu.value(FlatMenu.HALT), halts.length)];
                if (halt != BuildRun.Halt.NONE) {
                    return say("cart." + halt.name().toLowerCase(Locale.ROOT));
                }
            }
            if (cart == CartState.BUILDING || cart == CartState.REPAIRING) {
                return say("cart." + cart.name().toLowerCase(Locale.ROOT));
            }
            if (cart == CartState.NONE) {
                return say("cart.none");
            }
        }
        return say("status." + status().id() + ".hint");
    }

    @Override
    protected void plates(GuiGraphicsExtractor graphics, int x, int y) {
        well(graphics, x, y, FlatRideLayout.STATUS);
        Box status = FlatRideLayout.STATUS;
        graphics.fill(x + status.x(), y + status.y(), x + status.x() + 4, y + status.y() + status.h(), color());
        well(graphics, x, y, FlatRideLayout.PICTURE);
        for (int i = 0; i < FACTS.length; i++) {
            well(graphics, x, y, FlatRideLayout.fact(i));
        }
        for (int i = 0; i < RATINGS.length; i++) {
            well(graphics, x, y, FlatRideLayout.rating(i));
        }
        well(graphics, x, y, FlatRideLayout.SUPPORTS);
        int whole = menu.value(FlatMenu.WHOLE);
        int left = menu.value(FlatMenu.LEFT);
        Box bar = FlatRideLayout.PROGRESS;
        Flat.bar(graphics, x + bar.x(), y + bar.y(), bar.w(), bar.h(), whole == 0 ? 0 : 1000 * (whole - left) / whole,
                0xFF5E7A14);
        menu.slots.stream().filter(Slot::isActive)
                .forEach(slot -> Flat.well(graphics, x + slot.x - 1, y + slot.y - 1, 18, 18));
    }

    private static void well(GuiGraphicsExtractor graphics, int x, int y, Box at) {
        Flat.well(graphics, x + at.x(), y + at.y(), at.w(), at.h());
    }

    @Override
    protected void paint(GuiGraphicsExtractor graphics) {
        Box status = FlatRideLayout.STATUS;
        int room = status.w() - 14;
        Component head = ride() ? say("status." + status().id()) : say("no_ride");
        Flat.text(graphics, font, head.getString(), status.x() + 9, status.y() + 4, room, color(), 1.4F, Flat.Align.LEFT);
        int y = status.y() + 18;
        for (String line : TextFit.lines(hint().getString(), (int) (room / TextFit.SMALLEST), 2, font::width)) {
            Flat.text(graphics, font, line, status.x() + 9, y, room, Flat.TEXT, TextFit.SMALLEST, Flat.Align.LEFT);
            y += 8;
        }
        FlatKind kind = kind();
        int size = menu.value(FlatMenu.SIZE);
        new FlatPicture(kind, size, FlatRideLayout.PICTURE, menu.value(FlatMenu.PAINT + Livery.Coat.SUPPORTS.ordinal()),
                menu.value(FlatMenu.PAINT + Livery.Coat.CARS.ordinal()))
                .draw(graphics, FlatRideLayout.PICTURE, System.currentTimeMillis() % 3_600_000L / 1000.0);
        String[] facts = {
            say("guests.of", menu.value(FlatMenu.RIDERS), kind.cabins(size) * kind.seats().size()).getString(),
            room(kind, size).getString(),
            say("energy.of", kind.cost()).getString(),
            Component.translatable("nerocoasters.desk.time", seconds(kind, size)).getString()
        };
        for (int i = 0; i < FACTS.length; i++) {
            fact(graphics, FlatRideLayout.fact(i), say(FACTS[i]), facts[i], 13);
        }
        Rating rating = kind.rating(size);
        double[] rated = {rating.excitement(), rating.intensity(), rating.nausea()};
        for (int i = 0; i < RATINGS.length; i++) {
            fact(graphics, FlatRideLayout.rating(i), plan(RATINGS[i]), String.format(Locale.ROOT, "%.1f", rated[i]), 10);
        }
        caption(graphics, say("size"), FlatRideLayout.SIZE);
        for (int row = 0; row < COATS.length; row++) {
            caption(graphics, Names.coat(COATS[row]), FlatRideLayout.coat(row));
        }
        supports(graphics);
        caption(graphics, say("stock"), FlatRideLayout.STOCK);
        if (ride() && !menu.flag(FlatMenu.FLAG_EDITABLE)) {
            Flat.caption(graphics, font, Component.translatable("nerocoasters.screen.read_only"), FlatMenu.STOCK_X, 9,
                    FlatRideLayout.SUPPORTS.w(), Flat.Align.RIGHT);
        }
    }

    private void supports(GuiGraphicsExtractor graphics) {
        if (!ride()) {
            return;
        }
        int whole = menu.value(FlatMenu.WHOLE);
        int left = menu.value(FlatMenu.LEFT);
        Box at = FlatRideLayout.SUPPORTS;
        boolean lacking = menu.have() < left && !menu.flag(FlatMenu.FLAG_CREATIVE);
        Flat.text(graphics, font, say("supports").getString(), at.x() + 5, at.y() + 6, at.w() / 2 - 8, Flat.SUBTLE,
                Flat.Align.LEFT);
        Flat.text(graphics, font, (left == 0 ? say("supports.done")
                : Component.translatable(PLAN + "bill.of", DeskScreen.count(menu.have()), left)).getString(),
                at.x() + at.w() / 2, at.y() + 6, at.w() / 2 - 5, lacking ? Flat.DANGER : Flat.GOOD, Flat.Align.RIGHT);
        if (left > 0) {
            int time = menu.value(FlatMenu.TIME_LEFT);
            Box bar = FlatRideLayout.PROGRESS;
            Flat.text(graphics, font, Component.translatable(PLAN + "progress", whole - left, whole,
                    String.format(Locale.ROOT, "%d:%02d", time / 60, time % 60)).getString(), bar.x() + 3, bar.y() + 1,
                    bar.w() - 6, Flat.TEXT, TextFit.SMALLEST, Flat.Align.MIDDLE);
        }
    }

    private void caption(GuiGraphicsExtractor graphics, Component text, Box at) {
        Flat.caption(graphics, font, text, at.x(), at.y(), at.w(), Flat.Align.LEFT);
    }

    private void fact(GuiGraphicsExtractor graphics, Box at, Component name, String value, int down) {
        Flat.caption(graphics, font, name, at.x() + 4, at.y() + 3, at.w() - 8, Flat.Align.LEFT);
        Flat.text(graphics, font, value, at.x() + 4, at.y() + down, at.w() - 8, Flat.TEXT, Flat.Align.LEFT);
    }
}
