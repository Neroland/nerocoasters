package za.co.neroland.nerocoasters.server;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.Deque;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.function.Consumer;
import java.util.function.Supplier;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Util;
import net.minecraft.world.level.block.state.BlockState;

import org.jetbrains.annotations.Nullable;

import za.co.neroland.nerolandcore.protection.ClaimChecks;

import za.co.neroland.nerocoasters.block.RideDesignerBlock;
import za.co.neroland.nerocoasters.block.RideDesignerBlockEntity;
import za.co.neroland.nerocoasters.design.PlanReport;
import za.co.neroland.nerocoasters.design.PlanReport.Found;
import za.co.neroland.nerocoasters.design.Problem;
import za.co.neroland.nerocoasters.design.RidePlan;
import za.co.neroland.nerocoasters.design.Supports;
import za.co.neroland.nerocoasters.network.CoasterNetwork;
import za.co.neroland.nerocoasters.network.RidePayloads;
import za.co.neroland.nerocoasters.registry.ModBlocks;
import za.co.neroland.nerocoasters.registry.ModItems;
import za.co.neroland.nerocoasters.ride.BuildOrder;
import za.co.neroland.nerocoasters.ride.BuildOrder.Step;
import za.co.neroland.nerocoasters.ride.Family;
import za.co.neroland.nerocoasters.ride.Livery;
import za.co.neroland.nerocoasters.ride.Material;
import za.co.neroland.nerocoasters.ride.Ride;
import za.co.neroland.nerocoasters.ride.RideStore;
import za.co.neroland.nerocoasters.ride.Works;
import za.co.neroland.nerocoasters.telemetry.NeroCoastersTelemetry;
import za.co.neroland.nerocoasters.track.Cell;
import za.co.neroland.nerocoasters.track.Section;
import za.co.neroland.nerocoasters.track.Support;
import za.co.neroland.nerocoasters.track.TrackNode;
import za.co.neroland.nerocoasters.track.TrackPath;
import za.co.neroland.nerocoasters.track.Vec;

/**
 * The plan of one ride while the server is up: every change to it, undo and redo, and what is known about it. The sums
 * run in the background; what stands in its way in the world is looked up a few hundred blocks a tick. The plan itself is
 * saved with the ride, the rest is memory only. Server thread only.
 */
public final class PlanWork {

    /** How far a station may be from a designer that is to work on its ride. */
    private static final int REACH = RidePower.REACH;
    private static final int DEEP = 64;
    private static final int BLOCKS_A_TICK = 512;
    private static final int MOST_NODES = 1000;
    private static final int MOST_SHOWN = 256;
    /** How long the sums stay wanted after somebody read them, in ticks. */
    private static final int LINGER = 40;
    private static final int COUNT_EVERY = 10;
    /** Places for a support looked at in one tick; each looks down to the ground at up to nine spots. */
    private static final int POSTS_A_TICK = 4;
    /** Ticks between two looks whether land that was not loaded is there now. */
    private static final int LOOK_AGAIN = 40;

    /** The players a plan is being drawn for: one at a time each. Only while it is drawn. */
    private static final Set<UUID> DRAWING = new HashSet<>();

    /**
     * What the background worked out.
     *
     * @param trains the blocks trains sweep through; null when the plan gets no supports
     * @param room   what riders beside or under the track need free, with its place along the track
     * @param swept  what the pieces of track that move need free
     * @param crossed where the track itself is in the way of one of them
     */
    private record Sums(@Nullable PlanReport report, BuildOrder order, @Nullable Set<Cell> trains,
            List<Supports.Spot> room, List<Supports.Spot> swept, List<Supports.Spot> crossed) {
    }

    /**
     * What is known about a plan, or about the track as it stands when there is no plan.
     *
     * @param report   null when its sums failed
     * @param problems heaviest first, those of the world included
     * @param blocked  where something is in the way
     * @param need     how many of each {@link RideBlock} it takes beyond what stands
     * @param whole    how many blocks the ride has
     * @param left     how many of them are not standing
     */
    public record Known(RidePlan plan, @Nullable PlanReport report, BuildOrder order, List<Support> supports,
            List<Found> problems, List<BlockPos> blocked, int[] need, int whole, int left) {

        /** The worst thing that keeps it from being built; null when it can be built. */
        @Nullable Found stopper() {
            return problems.stream().filter(p -> p.problem().stopsBuilding()).findFirst().orElse(null);
        }

        /** The node nearest to {@code at}, a length from the first node. */
        public int nodeAt(double at) {
            TrackPath path = report == null ? null : report.path();
            int best = 0;
            for (int i = 1; path != null && i < path.nodes(); i++) {
                if (Math.abs(path.nodeAt(i) - at) < Math.abs(path.nodeAt(best) - at)) {
                    best = i;
                }
            }
            return best;
        }
    }

    private final ServerLevel level;
    private final Ride ride;
    private final RideRun run;
    private final Deque<Optional<RidePlan>> undo = new ArrayDeque<>();
    private final Deque<Optional<RidePlan>> redo = new ArrayDeque<>();
    /** The plan the track was last built from, which still knows its cards. */
    private @Nullable RidePlan built;

    private boolean stale = true;
    private @Nullable RidePlan subject;
    private @Nullable CompletableFuture<Sums> working;
    private @Nullable Sums sums;
    private int looked;
    private int roomed;
    private int freed;
    private final List<BlockPos> blocked = new ArrayList<>();
    private final List<Found> found = new ArrayList<>();
    private Supports.@Nullable Placer placer;
    /** One block of every chunk that was not loaded when the plan was looked at, by chunk. */
    private final Map<Long, BlockPos> unseen = new HashMap<>();
    /** Sums to look at the land with again, once more of it is loaded. */
    private @Nullable Sums unsure;
    private @Nullable Known known;
    private long wanted = Long.MIN_VALUE / 2;
    /** Whose land rights the blocks are checked with: whoever changed the plan last. */
    private @Nullable ServerPlayer planner;
    private boolean sent;
    private boolean recount;

    PlanWork(ServerLevel level, Ride ride, RideRun run) {
        this.level = level;
        this.ride = ride;
        this.run = run;
    }

    /** A line on the action bar. */
    public static void say(ServerPlayer player, String key, Object... args) {
        player.sendOverlayMessage(Component.translatable("nerocoasters.designer." + key, args));
    }

    // ---- which ride -------------------------------------------------------------------------------------------

    /** Gives a designer without a ride the one with the nearest station that has no designer, if the player may. */
    public static void bind(ServerLevel level, BlockPos pos, ServerPlayer player) {
        RideStore store = RideStore.get(level);
        if (store.designedAt(pos) == null) {
            Ride best = null;
            double nearest = REACH * REACH + 0.01;
            for (Ride ride : store.rides()) {
                if (ride.show() || designed(level, ride) || !TrackWork.mayEdit(player, ride)) {
                    continue;
                }
                RidePlan plan = ride.works().plan();
                for (TrackNode node : ride.nodes().isEmpty() && plan != null ? plan.nodes() : ride.nodes()) {
                    double d = Ride.at(node).distSqr(pos);
                    if (node.section() == Section.STATION && d < nearest) {
                        nearest = d;
                        best = ride;
                    }
                }
            }
            if (best != null) {
                store.setWorks(best, best.works().withDesigner(pos.immutable()));
            }
        }
        look(level, pos);
    }

    /** Whether a designer works on {@code ride}. One that went without a word no longer counts. */
    static boolean designed(ServerLevel level, Ride ride) {
        BlockPos at = ride.works().designer();
        return at != null && (!level.isLoaded(at) || level.getBlockState(at).is(ModBlocks.RIDE_DESIGNER.get()));
    }

    private static void look(ServerLevel level, BlockPos pos) {
        if (level.getBlockEntity(pos) instanceof RideDesignerBlockEntity designer) {
            designer.look(level);
        }
    }

    /**
     * Puts {@code plan} on the ride of the designer at {@code pos}: a change to its plan, or a new ride of the player's
     * when it has none.
     */
    public static boolean start(ServerLevel level, BlockPos pos, RidePlan plan, ServerPlayer player) {
        RideStore store = RideStore.get(level);
        Ride ride = store.designedAt(pos);
        if (ride != null) {
            return RideServer.runNow(level, ride).plan().edit(plan, player);
        }
        if (!sound(plan, player)) {
            return false;
        }
        ride = store.add(player.getUUID(), List.of(), false, false);
        store.setWorks(ride, Works.NONE.withDesigner(pos.immutable()).withPlan(plan));
        RideServer.runNow(level, ride).plan().planner = player;
        look(level, pos);
        return true;
    }

    /**
     * Draws a plan that takes a while in the background and hands it to {@code then} on the server thread. Nothing
     * happens when it does not work out, or while another is drawn for the same player.
     */
    public static void draw(ServerLevel level, ServerPlayer player, Supplier<@Nullable RidePlan> drawing,
            Consumer<@Nullable RidePlan> then) {
        UUID id = player.getUUID();
        if (!DRAWING.add(id)) {
            say(player, "working");
            return;
        }
        CompletableFuture.supplyAsync(drawing, Util.backgroundExecutor()).whenCompleteAsync((plan, failed) -> {
            DRAWING.remove(id);
            if (failed != null) {
                NeroCoastersTelemetry.captureHandledException(failed, "designer", "draw");
            } else if (!player.isRemoved() && player.level() == level) {
                then.accept(plan);
            }
        }, level.getServer());
    }

    static void clear() {
        DRAWING.clear();
    }

    /** Where a new station starts for the designer at {@code pos}, and which way it runs: across, in front of it. */
    public static Vec stationAt(BlockState state, BlockPos pos, int length) {
        Direction front = state.getValue(RideDesignerBlock.FACING);
        Direction along = front.getClockWise();
        return Ride.cell(pos.relative(front, 4).relative(along, -length / 2)).middle();
    }

    public static float stationYaw(BlockState state) {
        return state.getValue(RideDesignerBlock.FACING).getClockWise().toYRot();
    }

    // ---- changing it ------------------------------------------------------------------------------------------

    /** The plan as it is, or the track as it stands. */
    public RidePlan current() {
        RidePlan plan = ride.works().plan();
        return plan == null ? standing() : plan;
    }

    RidePlan standing() {
        int cars = Math.max(RidePlan.FEWEST_CARS, ride.cars());
        if (built != null && built.nodes().equals(ride.nodes()) && built.closed() == ride.closed()) {
            return built.withLivery(ride.livery()).withCars(cars).withTrains(ride.trains());
        }
        return RidePlan.of(ride.nodes(), ride.closed(), cars, ride.livery()).withSupports(!ride.works().supports().isEmpty())
                .withTrains(ride.trains());
    }

    public boolean canUndo() {
        return !undo.isEmpty() && (undo.peek().isPresent() || !ride.nodes().isEmpty());
    }

    public boolean canRedo() {
        return !redo.isEmpty();
    }

    /** Whether {@code player} may change the plan; tells them when not. */
    private boolean refused(ServerPlayer player) {
        if (!TrackWork.mayEdit(player, ride)) {
            TrackWork.say(player, "not_yours");
            return true;
        }
        return false;
    }

    /** Whether a plan can be worked with at all: not endless, and no two nodes in one block. */
    private static boolean sound(RidePlan plan, ServerPlayer player) {
        if (plan.nodes().size() > MOST_NODES) {
            TrackWork.say(player, "too_long", (int) TrackWork.LONGEST_RIDE);
            return false;
        }
        Set<Cell> cells = new HashSet<>();
        for (TrackNode node : plan.nodes()) {
            if (!cells.add(Cell.of(node.pos()))) {
                say(player, "nodes_meet");
                return false;
            }
        }
        return true;
    }

    /** Changes the plan. {@code next} is null when the change does not fit. */
    public boolean edit(@Nullable RidePlan next, ServerPlayer player) {
        if (refused(player)) {
            return false;
        }
        if (next == null || next.nodes().isEmpty()) {
            say(player, "does_not_fit");
            return false;
        }
        if (next.equals(current()) || !sound(next, player)) {
            return false;
        }
        push(undo, ride.works().plan());
        redo.clear();
        set(next, player);
        return true;
    }

    public boolean undo(ServerPlayer player) {
        return !refused(player) && canUndo() && back(undo, redo, player);
    }

    public boolean redo(ServerPlayer player) {
        return !refused(player) && canRedo() && back(redo, undo, player);
    }

    private boolean back(Deque<Optional<RidePlan>> from, Deque<Optional<RidePlan>> to, ServerPlayer player) {
        RidePlan next = from.pop().orElse(null);
        push(to, ride.works().plan());
        set(next, player);
        return true;
    }

    /** Throws the plan away. A ride that is nothing but a plan goes with it. */
    public boolean discard(ServerPlayer player) {
        if (ride.works().plan() == null || refused(player)) {
            return false;
        }
        if (ride.nodes().isEmpty()) {
            BuildRun.release(level, ride);
            BlockPos designer = ride.works().designer();
            RideStore.get(level).remove(ride);
            if (!ride.show()) {
                // Of a ride that was built once: its cars outlived its track.
                TrackWork.giveBack(player, ModItems.carOf(ride.livery().family()), ride.carItems());
            }
            if (designer != null && level.isLoaded(designer)) {
                look(level, designer);
            }
            return true;
        }
        push(undo, ride.works().plan());
        redo.clear();
        set(null, player);
        return true;
    }

    private static void push(Deque<Optional<RidePlan>> stack, @Nullable RidePlan plan) {
        stack.push(Optional.ofNullable(plan));
        while (stack.size() > DEEP) {
            stack.removeLast();
        }
    }

    private void set(@Nullable RidePlan plan, ServerPlayer player) {
        RidePlan next = plan != null && !ride.nodes().isEmpty() && plan.equals(standing()) ? null : plan;
        RideStore.get(level).setWorks(ride, ride.works().withPlan(next));
        planner = player;
        stale = true;
        run.planChanged();
    }

    /** The plan was built: undo brings the old track back as a plan. */
    void committed(RidePlan old, RidePlan now) {
        redo.clear();
        if (old.nodes().isEmpty()) {
            undo.clear();
        } else {
            push(undo, old);
        }
        built = now;
        stale = true;
    }

    // ---- working it out ---------------------------------------------------------------------------------------

    /** The track, the ground or what stands changed. */
    void changed() {
        stale = true;
    }

    /** The ride was painted, and its plan with it. */
    void painted() {
        stale = true;
    }

    /** Blocks were laid or broke: only the counts are out of date. */
    void brokenChanged() {
        recount = true;
    }

    /** What is known of the plan or of the track; null until it is worked out. Keeps the sums wanted. */
    public @Nullable Known known() {
        wanted = level.getGameTime();
        return known;
    }

    /** Whether the numbers belong to an older plan. */
    public boolean working() {
        return stale || working != null || sums != null || known == null;
    }

    /** Whether there is a plan to show: one whose designer is gone waits unseen for the next designer. */
    boolean shown() {
        return ride.works().plan() != null && ride.works().designer() != null;
    }

    void tick() {
        if (sent && !shown()) {
            sent = false;
            send(run.viewers(), nothing());
        }
        if (working != null && working.isDone()) {
            Sums next = working.isCompletedExceptionally() ? null : working.join();
            working = null;
            if (!stale && next != null) {
                begin(next);
            }
        }
        boolean needed = shown() && run.watched() || level.getGameTime() - wanted < LINGER;
        if (stale && working == null && needed) {
            RidePlan plan = current();
            stale = false;
            sums = null;
            unsure = null;
            subject = plan;
            if (plan.nodes().isEmpty()) {
                known = null;
                return;
            }
            double gravity = run.gravity();
            working = CompletableFuture.supplyAsync(() -> work(plan, gravity), Util.backgroundExecutor());
        }
        if (sums != null && !stale) {
            look(sums);
        } else if (unsure != null && !stale && needed && level.getGameTime() % LOOK_AGAIN == 0
                && unseen.values().stream().anyMatch(level::isLoaded)) {
            begin(unsure);
        } else if (recount && needed && known != null && level.getGameTime() % COUNT_EVERY == 0) {
            known = count(RideStore.get(level), known.plan(), known.report(), known.order(), known.supports(),
                    known.problems());
        }
    }

    /** Starts to look at the land with what the background found. */
    private void begin(Sums next) {
        sums = next;
        unsure = null;
        looked = 0;
        roomed = 0;
        freed = 0;
        placer = null;
        blocked.clear();
        found.clear();
        unseen.clear();
    }

    private static Sums work(RidePlan plan, double gravity) {
        PlanReport report = null;
        try {
            report = PlanReport.of(plan, gravity);
        } catch (RuntimeException e) {
            // The blocks of the plan are known without it; the screen shows no numbers.
            NeroCoastersTelemetry.captureHandledException(e, "designer", "report");
        }
        TrackPath path = report == null ? null : report.path();
        return new Sums(report, BuildOrder.of(plan.nodes(), plan.closed(), List.of()),
                plan.supports() && path != null ? Supports.trains(path, plan.livery().family()) : null,
                path == null ? List.of() : Supports.room(path, plan.livery().family()),
                path == null ? List.of() : Supports.swept(path), path == null ? List.of() : Supports.crossed(path));
    }

    /** Looks at the next blocks of the plan, and finishes the report after the last. */
    private void look(Sums on) {
        RidePlan plan = subject;
        List<Step> steps = on.order.steps();
        RideStore store = RideStore.get(level);
        boolean planned = ride.works().plan() != null;
        int end = Math.min(steps.size(), looked + BLOCKS_A_TICK);
        for (; planned && looked < end; looked++) {
            Step step = steps.get(looked);
            Problem problem = problem(store, Ride.pos(step.cell()));
            if (problem == Problem.NONE) {
                continue;
            }
            double at = step.at() + on.order.start();
            stop(problem, Ride.pos(step.cell()), at >= on.order.length() ? at - on.order.length() : at);
        }
        if (planned && looked < steps.size()) {
            return;
        }
        if (planned && !freed(store, on)) {
            return;
        }
        for (int i = 0; planned && i < BLOCKS_A_TICK && roomed < on.room.size(); i++) {
            Supports.Spot spot = on.room.get(roomed++);
            BlockPos pos = Ride.pos(spot.cell());
            if (store.at(pos) == null && level.isLoaded(pos)
                    && level.getBlockState(pos).isFaceSturdy(level, pos, Direction.UP)) {
                found.add(new Found(Problem.NO_ROOM, spot.at(), 0));
                roomed = on.room.size();
            }
        }
        if (planned && roomed < on.room.size()) {
            return;
        }
        if (planned && !supported(store, on)) {
            return;
        }
        List<Support> supports = !planned ? ride.works().supports() : placer == null ? List.of() : placer.supports();
        List<Found> problems = new ArrayList<>(found);
        if (!unseen.isEmpty()) {
            problems.add(new Found(Problem.NOT_LOADED, 0, 0));
            unsure = on;
        }
        if (on.report != null) {
            problems.addAll(on.report.problems());
        } else if (on.order.length() > TrackWork.LONGEST_RIDE) {
            problems.add(new Found(Problem.TOO_LONG, 0, on.order.length()));
        }
        problems.sort(Comparator.comparingInt((Found f) -> -f.problem().weight()));
        known = count(store, plan, on.report, on.order, supports, problems);
        sums = null;
        placer = null;
        if (planned) {
            sync(run.viewers());
        }
    }

    /** Looks at the way of the pieces of track that move. Whether that was all of it. */
    private boolean freed(RideStore store, Sums on) {
        if (freed == 0) {
            on.crossed.forEach(spot -> stop(Problem.BLOCKED, Ride.pos(spot.cell()), spot.at()));
        }
        int end = Math.min(on.swept.size(), freed + BLOCKS_A_TICK);
        for (; freed < end; freed++) {
            Supports.Spot spot = on.swept.get(freed);
            BlockPos pos = Ride.pos(spot.cell());
            // Track of the ride there is where the piece joins on, or comes up with the plan.
            Problem problem = store.at(pos) == ride ? Problem.NONE : problem(store, pos);
            if (problem != Problem.NONE) {
                stop(problem, pos, spot.at());
            }
        }
        return freed == on.swept.size();
    }

    private void stop(Problem problem, BlockPos pos, double at) {
        if (problem == Problem.BLOCKED && blocked.size() < MOST_SHOWN) {
            blocked.add(pos);
        }
        if (found.stream().noneMatch(f -> f.problem() == problem)) {
            found.add(new Found(problem, at, 0));
        }
    }

    /** Remembers that nobody could see what is at {@code pos}. */
    private void unseen(BlockPos pos) {
        if (level.isInWorldBounds(pos)) {
            unseen.putIfAbsent((long) (pos.getX() >> 4) << 32 | (pos.getZ() >> 4) & 0xFFFFFFFFL, pos);
        }
    }

    /** What is wrong with putting track to {@code pos}. A block that is not loaded is looked at again when it is. */
    private Problem problem(RideStore store, BlockPos pos) {
        if (!level.isInWorldBounds(pos)) {
            return Problem.OUT_OF_WORLD;
        }
        Ride there = store.at(pos);
        if (there == ride && !ride.broken().contains(pos)) {
            return Problem.NONE;
        }
        if (there != null && there != ride || store.passed(pos, ride)) {
            return Problem.BLOCKED;
        }
        if (planner != null && !planner.isRemoved() && !ClaimChecks.mayInteract(planner, level, pos)) {
            return Problem.PROTECTED;
        }
        if (!level.isLoaded(pos)) {
            unseen(pos);
            return Problem.NONE;
        }
        // Loose track is taken into the ride. All track is the same block, so any material does here.
        return RideBlock.TRACK.fits(level, pos, Material.STEEL)
                || RideBlock.NODE.is(level.getBlockState(pos), Material.STEEL) ? Problem.NONE
                : Problem.BLOCKED;
    }

    /** Places the next few supports. Whether all of them have their place. */
    private boolean supported(RideStore store, Sums on) {
        if (on.trains == null || on.report == null) {
            return true;
        }
        try {
            if (placer == null) {
                Set<Cell> track = new HashSet<>();
                on.order.steps().forEach(step -> track.add(step.cell()));
                Family family = subject.livery().family();
                placer = new Supports.Placer(on.report.path(), family, on.trains, cell -> {
                    Ride there = store.at(Ride.pos(cell));
                    return track.contains(cell) || there != null && there != ride;
                }, new Ground(level, store, ride, family.material(), planner, this::unseen));
            }
            return placer.place(POSTS_A_TICK);
        } catch (RuntimeException e) {
            NeroCoastersTelemetry.captureHandledException(e, "designer", "supports");
            placer = null;
            return true;
        }
    }

    /**
     * The land as it is without {@code ride}, which is to stand on posts of {@code material}, for a planner who may not build everywhere; null may. {@code unseen} hears
     * of the blocks that are not loaded.
     */
    record Ground(ServerLevel level, RideStore store, Ride ride, Material material, @Nullable ServerPlayer planner,
            Consumer<BlockPos> unseen) implements Supports.Ground {

        @Override
        public boolean solid(Cell cell) {
            BlockPos pos = Ride.pos(cell);
            if (!level.isLoaded(pos)) {
                unseen.accept(pos);
                return false;
            }
            return store.at(pos) == null
                    && level.getBlockState(pos).isFaceSturdy(level, pos, Direction.UP);
        }

        @Override
        public boolean open(Cell cell) {
            BlockPos pos = Ride.pos(cell);
            if (!level.isLoaded(pos)) {
                return false;
            }
            return store.at(pos) == ride && !ride.broken().contains(pos)
                    || RideBlock.SUPPORT.fits(level, pos, material) && !store.passed(pos, ride)
                    && (planner == null || planner.isRemoved() || ClaimChecks.mayInteract(planner, level, pos));
        }

        @Override
        public int floor() {
            return level.getMinY();
        }
    }

    private Known count(RideStore store, RidePlan plan, @Nullable PlanReport report, BuildOrder order,
            List<Support> supports, List<Found> problems) {
        recount = false;
        Material was = ride.livery().family().material();
        Material will = plan.livery().family().material();
        Set<Cell> nodes = new HashSet<>();
        plan.nodes().forEach(node -> nodes.add(Cell.of(node.pos())));
        Set<Cell> all = new LinkedHashSet<>();
        int[] need = new int[RideBlock.values().length];
        int left = 0;
        for (Step step : order.steps()) {
            all.add(step.cell());
            RideBlock kind = nodes.contains(step.cell()) ? RideBlock.NODE : RideBlock.TRACK;
            need[kind.ordinal()]++;
            left += stands(store, step.cell(), kind, will) ? 0 : 1;
        }
        for (Support support : supports) {
            for (Cell cell : support.cells()) {
                if (all.add(cell)) {
                    need[RideBlock.SUPPORT.ordinal()]++;
                    left += stands(store, cell, RideBlock.SUPPORT, will) ? 0 : 1;
                }
            }
        }
        // What stands now is used again, wherever it goes.
        RideBlock.all(store, ride).forEach((pos, kind) -> {
            if (!ride.broken().contains(pos) && kind.item(was) == kind.item(will)) {
                need[kind.ordinal()]--;
            }
        });
        for (int i = 0; i < need.length; i++) {
            need[i] = Math.max(0, need[i]);
        }
        return new Known(plan, report, order, supports, List.copyOf(problems), List.copyOf(blocked), need,
                all.size(), left);
    }

    private boolean stands(RideStore store, Cell cell, RideBlock kind, Material will) {
        BlockPos pos = Ride.pos(cell);
        return !ride.broken().contains(pos) && RideBlock.of(store, ride, pos) == kind
                && kind.item(ride.livery().family().material()) == kind.item(will);
    }

    // ---- who is shown it --------------------------------------------------------------------------------------

    /** Sends the ghost train round the plan. */
    public boolean test(ServerPlayer player) {
        if (refused(player) || ride.works().plan() == null) {
            return false;
        }
        if (working() || known.report() == null || known.report().run() == null) {
            say(player, working() ? "working" : "no_test");
            return false;
        }
        send(run.viewers(), new RidePayloads.PlanTest(ride.id()));
        return true;
    }

    /** Sends the plan to players who have just come near. */
    void greet(Iterable<ServerPlayer> fresh) {
        if (shown()) {
            sync(fresh);
        }
    }

    private void sync(Iterable<ServerPlayer> to) {
        Known now = known;
        if (now == null || !shown() || !now.plan().equals(ride.works().plan())) {
            return;
        }
        PlanReport report = now.report();
        double stalled = report == null || report.run() == null || report.run().finished() ? Double.NaN
                : report.run().stalledAt();
        sent = true;
        send(to, new RidePayloads.PlanSync(ride.id(), now.plan().closed(), now.plan().nodes(),
                report == null ? new short[0] : report.lean(), now.supports(), report == null ? new short[0] : report.seat(),
                stalled, now.blocked(), now.plan().cars(), (float) run.gravity(), now.plan().livery()));
    }

    private RidePayloads.PlanSync nothing() {
        return new RidePayloads.PlanSync(ride.id(), false, List.of(), new short[0], List.of(), new short[0], Double.NaN,
                List.of(), 1, 1, Livery.PLAIN);
    }

    private static void send(Iterable<ServerPlayer> to,
            net.minecraft.network.protocol.common.custom.CustomPacketPayload payload) {
        for (ServerPlayer player : to) {
            CoasterNetwork.send(player, payload);
        }
    }
}
