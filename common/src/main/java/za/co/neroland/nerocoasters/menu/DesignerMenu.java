package za.co.neroland.nerocoasters.menu;

import java.util.ArrayList;
import java.util.List;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Container;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.inventory.SimpleContainerData;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;

import org.jetbrains.annotations.Nullable;

import za.co.neroland.nerocoasters.block.RideDesignerBlockEntity;
import za.co.neroland.nerocoasters.config.NeroCoastersConfig;
import za.co.neroland.nerocoasters.design.Elements;
import za.co.neroland.nerocoasters.design.Part;
import za.co.neroland.nerocoasters.design.PlanCode;
import za.co.neroland.nerocoasters.design.PlanMoves;
import za.co.neroland.nerocoasters.design.PlanReport;
import za.co.neroland.nerocoasters.design.PlanReport.Found;
import za.co.neroland.nerocoasters.design.Presets;
import za.co.neroland.nerocoasters.design.Problem;
import za.co.neroland.nerocoasters.design.RidePlan;
import za.co.neroland.nerocoasters.item.BlueprintItem;
import za.co.neroland.nerocoasters.network.CoasterNetwork;
import za.co.neroland.nerocoasters.network.RidePayloads;
import za.co.neroland.nerocoasters.physics.TestRun;
import za.co.neroland.nerocoasters.registry.ModBlocks;
import za.co.neroland.nerocoasters.registry.ModItems;
import za.co.neroland.nerocoasters.registry.ModMenus;
import za.co.neroland.nerocoasters.ride.Family;
import za.co.neroland.nerocoasters.ride.Livery;
import za.co.neroland.nerocoasters.ride.Ride;
import za.co.neroland.nerocoasters.ride.RideStore;
import za.co.neroland.nerocoasters.server.BuildRun;
import za.co.neroland.nerocoasters.server.PlanWork;
import za.co.neroland.nerocoasters.server.RideRun;
import za.co.neroland.nerocoasters.server.RideServer;
import za.co.neroland.nerocoasters.server.TrackWork;
import za.co.neroland.nerocoasters.track.Section;
import za.co.neroland.nerocoasters.track.TrackNode;
import za.co.neroland.nerocoasters.track.TrackPath;
import za.co.neroland.nerocoasters.track.Vec;

/**
 * A Ride Designer's parts and everything its screen shows and does; {@link DesignerData} has the numbers of both. The
 * card, its size and side and the node being adjusted belong to this one open screen. The server checks every press
 * again: the block still there and in reach, no more clicks than {@link ClickLimit} takes, and the player's right to
 * change the ride.
 */
public class DesignerMenu extends AbstractContainerMenu {

    /** Where the slots stand; the screen draws their wells there. */
    public static final int STOCK_X = 212;
    public static final int STOCK_Y = 112;
    public static final int INVENTORY_X = 212;
    public static final int INVENTORY_Y = 154;
    public static final int HOTBAR_Y = INVENTORY_Y + 58;
    public static final int BLUEPRINT_X = STOCK_X + 1;
    public static final int BLUEPRINT_Y = 25;
    private static final int CELL = 18;
    private static final int SLOTS = RideDesignerBlockEntity.SLOTS;
    private static final int INVENTORY_END = SLOTS + 36;
    /** The place of the blueprint among the slots. */
    public static final int BLUEPRINT = INVENTORY_END;
    private static final int STATION_LENGTH = 9;
    private static final int STATION_CARS = 2;
    private static final Vec[] MOVES = {new Vec(1, 0, 0), new Vec(-1, 0, 0), new Vec(0, 1, 0), new Vec(0, -1, 0),
            new Vec(0, 0, 1), new Vec(0, 0, -1)};

    private final Container stock;
    /** Only of this open screen: the player gets it back when they close it. */
    private final Container paper = new SimpleContainer(1);
    /** Whether the client's screen shows the blueprint's slot. The server takes it as shown. */
    private boolean paperShown = true;
    /** Client only: the share code that came, until the screen takes it. */
    private @Nullable String code;
    private final ContainerData data;
    private final ClickLimit clicks = new ClickLimit();

    private Part part = Part.LIFT_HILL;
    /** 0 until the player or "Fit" picks one: then the usual size of the card. */
    private int size;
    private boolean left;
    private int node;
    /** What the ride or its plan looks like; without a ride, what the next one will. */
    private Livery livery = Livery.PLAIN;

    /** The client's menu. */
    public DesignerMenu(int containerId, Inventory inventory) {
        this(containerId, inventory, new SimpleContainer(SLOTS), new SimpleContainerData(DesignerData.COUNT));
    }

    public DesignerMenu(int containerId, Inventory inventory, RideDesignerBlockEntity designer) {
        this(containerId, inventory, designer, null);
    }

    private DesignerMenu(int containerId, Inventory inventory, Container stock, @Nullable ContainerData data) {
        super(ModMenus.DESIGNER.get(), containerId);
        this.stock = stock;
        this.data = data == null ? new Readings(inventory.player) : data;
        for (int slot = 0; slot < SLOTS; slot++) {
            addSlot(new Slot(stock, slot, STOCK_X + slot % 9 * CELL, STOCK_Y + slot / 9 * CELL, Slot.Section.CONTAINER) {
                @Override
                public boolean mayPlace(ItemStack stack) {
                    return RideDesignerBlockEntity.isPart(stack);
                }
            });
        }
        for (int row = 0; row < 3; row++) {
            for (int column = 0; column < 9; column++) {
                addSlot(new Slot(inventory, 9 + row * 9 + column, INVENTORY_X + column * CELL,
                        INVENTORY_Y + row * CELL, Slot.Section.INVENTORY));
            }
        }
        for (int column = 0; column < 9; column++) {
            addSlot(new Slot(inventory, column, INVENTORY_X + column * CELL, HOTBAR_Y, Slot.Section.HOTBAR));
        }
        addSlot(new Slot(paper, 0, BLUEPRINT_X, BLUEPRINT_Y, Slot.Section.CONTAINER) {
            @Override
            public boolean mayPlace(ItemStack stack) {
                return stack.is(ModItems.RIDE_BLUEPRINT.get());
            }

            @Override
            public int getMaxStackSize() {
                return 1;
            }

            @Override
            public boolean isActive() {
                return paperShown;
            }
        });
        addDataSlots(this.data);
    }

    /** Client only: whether the page with the blueprint's slot is open. */
    public void showBlueprint(boolean shown) {
        paperShown = shown;
    }

    /** Client only: the share code the player asked for. */
    public void told(String said) {
        code = said;
    }

    /** Client only: the share code that came since the last time, or null. */
    public @Nullable String takeCode() {
        String said = code;
        code = null;
        return said;
    }

    /** The blueprint in the slot, or an empty stack. */
    public ItemStack blueprint() {
        return paper.getItem(0);
    }

    // ---- what the screen shows --------------------------------------------------------------------------------

    /** The values, read from the ride once a tick. */
    private final class Readings implements ContainerData {

        private final Player viewer;
        private int[] values = new int[DesignerData.COUNT];
        private long readAt = Long.MIN_VALUE;

        Readings(Player viewer) {
            this.viewer = viewer;
        }

        @Override
        public int get(int index) {
            if (viewer instanceof ServerPlayer player && readAt != player.level().getGameTime()) {
                readAt = player.level().getGameTime();
                values = read(player);
            }
            return values[index];
        }

        @Override
        public void set(int index, int value) {
            // Changed by buttons only.
        }

        @Override
        public int getCount() {
            return DesignerData.COUNT;
        }
    }

    private @Nullable BlockPos pos() {
        return stock instanceof RideDesignerBlockEntity designer ? designer.getBlockPos() : null;
    }

    /** The ride the designer works on now; asked every time, because another player may have thrown it away. */
    private @Nullable Ride ride(ServerLevel level) {
        BlockPos pos = pos();
        return pos == null ? null : RideStore.get(level).designedAt(pos);
    }

    private int size() {
        int[] sizes = Elements.sizes(part, livery.family());
        return size == 0 ? sizes[1] : Math.max(sizes[0], Math.min(sizes[2], size));
    }

    private void look(ServerLevel level, @Nullable Ride ride) {
        if (ride != null) {
            livery = RideServer.runNow(level, ride).plan().current().livery();
        }
    }

    private int[] read(ServerPlayer player) {
        int[] out = new int[DesignerData.COUNT];
        ServerLevel level = (ServerLevel) player.level();
        Ride ride = ride(level);
        look(level, ride);
        out[DesignerData.FAMILY] = livery.family().ordinal();
        for (Livery.Coat coat : Livery.Coat.values()) {
            out[DesignerData.PAINT + coat.ordinal()] = livery.paint(coat);
        }
        out[DesignerData.PART] = part.ordinal();
        out[DesignerData.SIZE] = size();
        out[DesignerData.LEFTWARDS] = left ? 1 : 0;
        boolean creative = player.hasInfiniteMaterials();
        if (ride == null) {
            out[DesignerData.FLAGS] = DesignerData.FLAG_EDITABLE | (creative ? DesignerData.FLAG_CREATIVE : 0);
            return out;
        }
        RideRun run = RideServer.runNow(level, ride);
        PlanWork work = run.plan();
        RidePlan plan = work.current();
        PlanWork.Known known = work.known();
        two(out, DesignerData.RIDE, ride.id());
        out[DesignerData.NODES] = plan.nodes().size();
        out[DesignerData.GRAVITY] = (int) Math.round(run.gravity() * 100);
        out[DesignerData.CARS] = plan.cars();
        out[DesignerData.TRAINS] = plan.trains();
        out[DesignerData.CART] = run.build().state().ordinal();
        int[] have = run.build().stock();
        for (int kind = 0; kind < have.length; kind++) {
            two(out, DesignerData.HAVE_NODES + 2 * kind, have[kind]);
        }
        PlanReport report = known == null ? null : known.report();
        out[DesignerData.MOST_TRAINS] = most(report);
        if (known != null) {
            two(out, DesignerData.LEFT, known.left());
            two(out, DesignerData.WHOLE, known.whole());
            for (int kind = 0; kind < have.length; kind++) {
                two(out, DesignerData.NEED_NODES + 2 * kind, known.need()[kind]);
            }
            two(out, DesignerData.TIME_LEFT, known.left() / NeroCoastersConfig.builderBlocksPerSecond());
            problem(out, run, known);
        }
        if (report != null) {
            numbers(out, report);
        }
        adjusted(out, plan, report == null ? null : report.path());
        out[DesignerData.FLAGS] = flag(TrackWork.mayEdit(player, ride), DesignerData.FLAG_EDITABLE)
                | flag(TrackWork.mayRun(player, ride), DesignerData.FLAG_RUNNABLE)
                | flag(ride.works().plan() != null, DesignerData.FLAG_PLAN)
                | flag(plan.closed(), DesignerData.FLAG_CLOSED)
                | flag(plan.supports(), DesignerData.FLAG_SUPPORTS)
                | flag(work.canUndo(), DesignerData.FLAG_UNDO)
                | flag(work.canRedo(), DesignerData.FLAG_REDO)
                | flag(BuildRun.building(ride), DesignerData.FLAG_BUILDING)
                | flag(ride.works().cart(), DesignerData.FLAG_CART)
                | flag(ride.works().repairs(), DesignerData.FLAG_REPAIRS)
                | flag(creative, DesignerData.FLAG_CREATIVE)
                | flag(!ride.broken().isEmpty() && !ride.works().building(), DesignerData.FLAG_BROKEN)
                | flag(work.working(), DesignerData.FLAG_WORKING)
                | flag(report != null && report.rideable(), DesignerData.FLAG_RIDEABLE);
        return out;
    }

    /** How many trains a plan with this report may have; one until it is worked out. */
    private static int most(@Nullable PlanReport report) {
        return report == null ? 1 : Math.max(1, Math.min(report.mostTrains(), NeroCoastersConfig.mostTrains()));
    }

    private static int flag(boolean on, int bit) {
        return on ? bit : 0;
    }

    private static void two(int[] out, int at, int value) {
        out[at] = Halves.low(value);
        out[at + 1] = Halves.high(value);
    }

    private static void problem(int[] out, RideRun run, PlanWork.Known known) {
        if (run.build().halt() == BuildRun.Halt.BLOCKED) {
            // What the cart stands before now matters more than what a train would do later.
            out[DesignerData.PROBLEM] = Problem.BLOCKED.ordinal();
            return;
        }
        if (!known.problems().isEmpty()) {
            Found worst = known.problems().get(0);
            out[DesignerData.PROBLEM] = worst.problem().ordinal();
            out[DesignerData.PROBLEM_NODE] = known.nodeAt(worst.at()) + 1;
            out[DesignerData.PROBLEM_VALUE] = Halves.one(worst.value(), 10);
        }
    }

    private static void numbers(int[] out, PlanReport report) {
        out[DesignerData.EXCITEMENT] = Halves.one(report.rating().excitement(), 10);
        out[DesignerData.INTENSITY] = Halves.one(report.rating().intensity(), 10);
        out[DesignerData.NAUSEA] = Halves.one(report.rating().nausea(), 10);
        out[DesignerData.LENGTH] = report.path() == null ? 0 : Halves.one(report.path().length(), 1);
        out[DesignerData.HEIGHT] = Halves.one(report.height(), 1);
        out[DesignerData.END_SPEED] = Halves.one(report.endSpeed(), 10);
        TestRun test = report.run();
        if (test != null) {
            out[DesignerData.TOP_SPEED] = Halves.one(test.topSpeed(), 10);
            out[DesignerData.MOST_SEAT] = Halves.one(test.mostSeat(), 10);
            out[DesignerData.LEAST_SEAT] = Halves.one(test.leastSeat(), 10);
            out[DesignerData.MOST_SIDE] = Halves.one(test.mostSide(), 10);
            out[DesignerData.SECONDS] = Halves.one(test.seconds(), 1);
        }
    }

    private void adjusted(int[] out, RidePlan plan, @Nullable TrackPath path) {
        if (plan.nodes().isEmpty()) {
            return;
        }
        node = Math.max(0, Math.min(node, plan.nodes().size() - 1));
        TrackNode at = plan.nodes().get(node);
        float[] way = way(path, node);
        out[DesignerData.NODE] = node;
        out[DesignerData.NODE_STEERED] = at.steered() ? 1 : 0;
        out[DesignerData.NODE_YAW] = Math.round(at.steered() ? at.yaw() : way[0]);
        out[DesignerData.NODE_PITCH] = Math.round(at.steered() ? at.pitch() : way[1]);
        out[DesignerData.NODE_LEANING] = at.leaning() ? 1 : 0;
        out[DesignerData.NODE_LEAN] = Math.round(at.lean());
        out[DesignerData.NODE_SECTION] = at.section().ordinal();
        out[DesignerData.NODE_SETTING] = at.section().adjustable() ? at.setting() : 0;
    }

    private static float[] way(@Nullable TrackPath path, int index) {
        return path == null || path.nodes() <= index ? new float[] {0, 0}
                : NodeMenu.way(path.direction(path.nodeAt(index)));
    }

    /** One of {@link DesignerData}'s values, as last synced. */
    public int value(int index) {
        return data.get(index);
    }

    /** One of the values that take two slots. */
    public int both(int index) {
        return Halves.join(data.get(index), data.get(index + 1));
    }

    /** Whether one of {@link DesignerData}'s flags is set. */
    public boolean is(int flag) {
        return (data.get(DesignerData.FLAGS) & flag) != 0;
    }

    // ---- the buttons ------------------------------------------------------------------------------------------

    @Override
    public boolean clickMenuButton(Player player, int button) {
        // Older Minecraft sends one signed byte.
        int id = button & DesignerData.LAST_BUTTON;
        if (!(player instanceof ServerPlayer sp) || pos() == null || !stillValid(sp)
                || !clicks.allows(System.nanoTime())) {
            return false;
        }
        ServerLevel level = (ServerLevel) sp.level();
        Ride ride = ride(level);
        look(level, ride);
        if (id >= DesignerData.BUTTON_PART && id < DesignerData.BUTTON_PART + Part.values().length) {
            part = Part.byNumber(id - DesignerData.BUTTON_PART);
            size = 0;
            return true;
        }
        if (id >= DesignerData.BUTTON_SIZE && id < DesignerData.BUTTON_SIZE + DesignerData.SIZE_STEPS.length) {
            return resize(size() + DesignerData.SIZE_STEPS[id - DesignerData.BUTTON_SIZE]);
        }
        if (id == DesignerData.BUTTON_SIDE) {
            left = !left;
            return true;
        }
        if (id == DesignerData.BUTTON_NEW || id == DesignerData.BUTTON_ADD && ride == null
                && part == Part.STATION) {
            return begin(level, sp, -1);
        }
        if (id >= DesignerData.BUTTON_PRESET && id < DesignerData.BUTTON_PRESET + Presets.IDS.size()) {
            return begin(level, sp, id - DesignerData.BUTTON_PRESET);
        }
        if (id == DesignerData.BUTTON_LOAD) {
            PlanCode.Shared shared = BlueprintItem.read(blueprint());
            if (shared == null) {
                PlanWork.say(sp, "empty_blueprint");
                return false;
            }
            return bring(level, sp, shared);
        }
        Livery look = pressed(livery, id);
        if (ride == null && look != null) {
            livery = look;
            return true;
        }
        if (ride == null) {
            PlanWork.say(sp, "no_ride");
            return false;
        }
        if (!(id == DesignerData.BUTTON_REPAIRS ? TrackWork.mayRun(sp, ride) : TrackWork.mayEdit(sp, ride))) {
            TrackWork.say(sp, "not_yours");
            return false;
        }
        RideRun run = RideServer.runNow(level, ride);
        PlanWork work = run.plan();
        RidePlan plan = work.current();
        if (look != null) {
            if (look.family() != livery.family()) {
                return work.edit(Elements.with(plan, look.family()), sp);
            }
            // What stands is painted at once; there is nothing to build for it.
            return ride.works().plan() == null ? TrackWork.paint(level, ride, look, sp)
                    : work.edit(plan.withLivery(look), sp);
        }
        PlanWork.Known known = work.known();
        PlanReport report = known == null ? null : known.report();
        return switch (id) {
            case DesignerData.BUTTON_ADD -> {
                String refused = Elements.refused(part, livery.family());
                if (refused != null) {
                    PlanWork.say(sp, refused, Names.family(livery.family()));
                    yield false;
                }
                if (part == Part.FINISH) {
                    // Finding the way home takes too long for the server thread.
                    int wide = size();
                    boolean toLeft = left;
                    double gravity = run.gravity();
                    PlanWork.draw(level, sp, () -> Elements.add(plan, Part.FINISH, wide, toLeft, gravity), next -> {
                        if (stillValid(sp) && plan.equals(work.current())) {
                            work.edit(next, sp);
                        }
                    });
                    yield true;
                }
                boolean added = work.edit(Elements.add(plan, part, size(), left), sp);
                if (added) {
                    node = Math.max(0, work.current().nodes().size() - 1);
                }
                yield added;
            }
            case DesignerData.BUTTON_UNDO -> work.undo(sp);
            case DesignerData.BUTTON_REDO -> work.redo(sp);
            case DesignerData.BUTTON_REMOVE_LAST -> work.edit(Elements.removeLast(plan), sp);
            case DesignerData.BUTTON_DISCARD -> work.discard(sp);
            case DesignerData.BUTTON_TEST -> work.test(sp);
            case DesignerData.BUTTON_SUPPORTS -> work.edit(plan.withSupports(!plan.supports()), sp);
            case DesignerData.BUTTON_BUILD -> run.build().start(sp, false);
            case DesignerData.BUTTON_STOP -> run.build().stop(sp);
            case DesignerData.BUTTON_FINISH_NOW -> run.build().start(sp, true);
            case DesignerData.BUTTON_REPAIRS -> run.build().switchRepairs(sp);
            case DesignerData.BUTTON_FEWER_CARS -> work.edit(plan.withCars(plan.cars() - 1), sp);
            case DesignerData.BUTTON_MORE_CARS -> work.edit(plan.withCars(plan.cars() + 1), sp);
            case DesignerData.BUTTON_FEWER_TRAINS -> plan.trains() > 1 && work.edit(plan.withTrains(plan.trains() - 1), sp);
            case DesignerData.BUTTON_MORE_TRAINS -> plan.trains() < most(report)
                    && work.edit(plan.withTrains(plan.trains() + 1), sp);
            case DesignerData.BUTTON_FIT -> resize(Elements.fitting(part, report == null ? 0 : report.endSpeed(),
                    run.gravity(), livery.family(), plan.cars()));
            case DesignerData.BUTTON_TAKE_CART -> run.build().takeCart(sp);
            case DesignerData.BUTTON_SAVE -> save(sp, ride, plan);
            case DesignerData.BUTTON_COPY -> {
                String code = PlanCode.write(ride.name(), plan);
                if (code == null) {
                    PlanWork.say(sp, "too_big");
                    yield false;
                }
                yield CoasterNetwork.send(sp, new RidePayloads.PlanText(code));
            }
            case DesignerData.BUTTON_TURN_LEFT -> work.edit(PlanMoves.turned(plan, -1), sp);
            case DesignerData.BUTTON_TURN_RIGHT -> work.edit(PlanMoves.turned(plan, 1), sp);
            case DesignerData.BUTTON_NODE_BEFORE -> pick(node - 1, plan);
            case DesignerData.BUTTON_NODE_AFTER -> pick(node + 1, plan);
            default -> {
                Vec by = shift(id);
                RidePlan next = by != null ? PlanMoves.shifted(plan, by) : adjust(plan, id, report == null || work.working() ? null : report.path());
                yield next != null && work.edit(next, sp);
            }
        };
    }

    /** {@code now} with the family or the paint button {@code id} picks; null for any other button. */
    private static @Nullable Livery pressed(Livery now, int id) {
        if (id >= DesignerData.BUTTON_FAMILY && id < DesignerData.BUTTON_FAMILY + Family.values().length) {
            return now.with(Family.byNumber(id - DesignerData.BUTTON_FAMILY));
        }
        return now.pressed(id - DesignerData.BUTTON_PAINT);
    }

    private boolean resize(int wanted) {
        int[] sizes = Elements.sizes(part, livery.family());
        size = Math.max(sizes[0], Math.min(sizes[2], wanted));
        return true;
    }

    private boolean pick(int index, RidePlan plan) {
        node = plan.nodes().isEmpty() ? 0 : Math.floorMod(index, plan.nodes().size());
        return true;
    }

    /** A new plan in front of the designer: ready-made ride number {@code preset}, or only a station for -1. */
    private boolean begin(ServerLevel level, ServerPlayer player, int preset) {
        BlockPos pos = pos();
        BlockState state = level.getBlockState(pos);
        Vec at = PlanWork.stationAt(state, pos, STATION_LENGTH);
        float yaw = PlanWork.stationYaw(state);
        node = 0;
        if (preset < 0) {
            Vec start = at.plus(new Vec(0, Elements.lift(livery.family()), 0));
            return PlanWork.start(level, pos, Elements.station(start, yaw, STATION_LENGTH, STATION_CARS, livery), player);
        }
        PlanWork.draw(level, player, () -> Presets.of(preset, at, yaw), plan -> {
            if (plan != null && stillValid(player)) {
                PlanWork.start(level, pos, plan, player);
            }
        });
        return true;
    }

    /** How far button {@code id} moves the whole ride; null for any other button. */
    static @Nullable Vec shift(int id) {
        int at = id - DesignerData.BUTTON_SHIFT;
        return at < 0 || at >= 2 * MOVES.length ? null
                : MOVES[at % MOVES.length].times(at < MOVES.length ? 1 : DesignerData.FAR);
    }

    // ---- blueprints and codes ---------------------------------------------------------------------------------

    private boolean save(ServerPlayer player, Ride ride, RidePlan plan) {
        if (!blueprint().is(ModItems.RIDE_BLUEPRINT.get())) {
            PlanWork.say(player, "no_blueprint");
            return false;
        }
        ItemStack drawn = BlueprintItem.withPlan(blueprint(), ride.name(), plan);
        if (drawn == null) {
            PlanWork.say(player, "too_big");
            return false;
        }
        paper.setItem(0, drawn);
        PlanWork.say(player, "saved");
        return true;
    }

    /** {@code sender} pasted a share code at the Ride Designer they have open. */
    public static void pasted(RidePayloads.PlanCode sent, ServerPlayer sender) {
        if (!(sender.containerMenu instanceof DesignerMenu menu) || menu.containerId != sent.menu()
                || menu.pos() == null || !menu.stillValid(sender) || !menu.clicks.allows(System.nanoTime())) {
            return;
        }
        ServerLevel level = (ServerLevel) sender.level();
        Ride ride = menu.ride(level);
        if (ride != null && !TrackWork.mayEdit(sender, ride)) {
            TrackWork.say(sender, "not_yours");
            return;
        }
        PlanCode.Shared shared = PlanCode.read(sent.code());
        if (shared == null) {
            PlanWork.say(sender, "bad_code");
            return;
        }
        menu.bring(level, sender, shared);
    }

    /** Puts a plan from elsewhere in front of the designer, as one step to undo. A ride without a name takes its name. */
    private boolean bring(ServerLevel level, ServerPlayer player, PlanCode.Shared shared) {
        RidePlan plan = shared.plan();
        if (plan.nodes().isEmpty()) {
            return false;
        }
        BlockPos pos = pos();
        BlockState state = level.getBlockState(pos);
        Vec at = PlanWork.stationAt(state, pos, STATION_LENGTH)
                .plus(new Vec(0, Elements.lift(plan.livery().family()), 0));
        if (!PlanWork.start(level, pos, PlanMoves.placed(plan, at, PlanWork.stationYaw(state)), player)) {
            return false;
        }
        node = 0;
        Ride ride = ride(level);
        if (ride != null && ride.name().isEmpty() && !shared.name().isEmpty()) {
            RideStore.get(level).setName(ride, shared.name());
        }
        return true;
    }

    @Override
    public void removed(Player player) {
        super.removed(player);
        if (player instanceof ServerPlayer) {
            clearContainer(player, paper);
        }
    }

    // ---- changing one node ------------------------------------------------------------------------------------

    /** {@code plan} with the picked node changed; null for a button that changes nothing. */
    private @Nullable RidePlan adjust(RidePlan plan, int id, @Nullable TrackPath path) {
        if (plan.nodes().isEmpty()) {
            return null;
        }
        node = Math.max(0, Math.min(node, plan.nodes().size() - 1));
        TrackNode at = plan.nodes().get(node);
        if (id == DesignerData.BUTTON_NODE_INSERT) {
            RidePlan next = inserted(plan, node, path);
            if (next != null) {
                node++;
            }
            return next;
        }
        if (id == DesignerData.BUTTON_NODE_DELETE) {
            return plan.nodes().size() < 2 ? null : with(plan, node, null);
        }
        int move = id - DesignerData.BUTTON_MOVE;
        if (move >= 0 && move < MOVES.length) {
            return with(plan, node, moved(at, MOVES[move]));
        }
        float[] way = way(path, node);
        TrackNode next = id < DesignerData.BUTTON_NODE ? null
                : NodeMenu.pressed(at, id - DesignerData.BUTTON_NODE, way[0], way[1]);
        return next == null ? null : with(plan, node, next);
    }

    private static TrackNode moved(TrackNode n, Vec by) {
        return new TrackNode(n.pos().plus(by), n.steered(), n.yaw(), n.pitch(), n.leaning(), n.lean(), n.section(),
                n.value());
    }

    /** {@code plan} with node {@code index} replaced, or without it for null. */
    static RidePlan with(RidePlan plan, int index, @Nullable TrackNode next) {
        List<TrackNode> nodes = new ArrayList<>(plan.nodes());
        List<Part> parts = new ArrayList<>(plan.parts());
        if (next == null) {
            nodes.remove(index);
            parts.remove(index);
        } else {
            nodes.set(index, next);
        }
        return new RidePlan(nodes, plan.closed(), parts, plan.cars(), plan.supports(), plan.livery(), plan.trains());
    }

    /** {@code plan} with a node halfway between node {@code index} and the next; null behind the last of an open one. */
    static @Nullable RidePlan inserted(RidePlan plan, int index, @Nullable TrackPath path) {
        int size = plan.nodes().size();
        if (index == size - 1 && !plan.closed()) {
            return null;
        }
        TrackNode from = plan.nodes().get(index);
        TrackNode to = plan.nodes().get((index + 1) % size);
        Vec middle = from.pos().plus(to.pos()).times(0.5);
        if (path != null && path.nodes() == size) {
            double a = path.nodeAt(index);
            double b = index + 1 < size ? path.nodeAt(index + 1) : path.length();
            middle = path.position((a + b) / 2);
        }
        // Only one node of a moving piece or a dead end is one.
        Section section = from.section().moves() || from.section() == Section.SPUR ? Section.TRACK : from.section();
        List<TrackNode> nodes = new ArrayList<>(plan.nodes());
        List<Part> parts = new ArrayList<>(plan.parts());
        nodes.add(index + 1, TrackNode.free(middle, section).withSection(section, section == from.section() ? from.value() : 0));
        parts.add(index + 1, plan.parts().get(index));
        return new RidePlan(nodes, plan.closed(), parts, plan.cars(), plan.supports(), plan.livery(), plan.trains());
    }

    // ---- the slots --------------------------------------------------------------------------------------------

    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        Slot slot = slots.get(index);
        if (!slot.hasItem()) {
            return ItemStack.EMPTY;
        }
        ItemStack stack = slot.getItem();
        ItemStack before = stack.copy();
        boolean moved = index < SLOTS || index == BLUEPRINT ? moveItemStackTo(stack, SLOTS, INVENTORY_END, true)
                : stack.is(ModItems.RIDE_BLUEPRINT.get()) ? moveItemStackTo(stack, BLUEPRINT, BLUEPRINT + 1, false)
                : slots.get(0).mayPlace(stack) && moveItemStackTo(stack, 0, SLOTS, false);
        if (!moved) {
            return ItemStack.EMPTY;
        }
        if (stack.isEmpty()) {
            slot.setByPlayer(ItemStack.EMPTY);
        } else {
            slot.setChanged();
        }
        return before;
    }

    @Override
    public boolean stillValid(Player player) {
        return stock.stillValid(player) && (!(player instanceof ServerPlayer sp) || sp.isAlive()
                && pos() != null && sp.level().getBlockState(pos()).is(ModBlocks.RIDE_DESIGNER.get()));
    }
}
