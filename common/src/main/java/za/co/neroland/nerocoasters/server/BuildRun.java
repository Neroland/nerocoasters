package za.co.neroland.nerocoasters.server;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.CompletableFuture;
import java.util.function.Predicate;

import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Util;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;

import org.jetbrains.annotations.Nullable;

import za.co.neroland.nerolandcore.protection.ClaimChecks;

import za.co.neroland.nerocoasters.block.FlatBaseBlock;
import za.co.neroland.nerocoasters.config.NeroCoastersConfig;
import za.co.neroland.nerocoasters.design.PlanReport.Found;
import za.co.neroland.nerocoasters.design.RidePlan;
import za.co.neroland.nerocoasters.network.CoasterNetwork;
import za.co.neroland.nerocoasters.network.RidePayloads;
import za.co.neroland.nerocoasters.progression.CoasterMilestones;
import za.co.neroland.nerocoasters.registry.ModBlocks;
import za.co.neroland.nerocoasters.registry.ModItems;
import za.co.neroland.nerocoasters.ride.BuildOrder;
import za.co.neroland.nerocoasters.ride.BuildOrder.Step;
import za.co.neroland.nerocoasters.ride.CartState;
import za.co.neroland.nerocoasters.ride.Family;
import za.co.neroland.nerocoasters.ride.Material;
import za.co.neroland.nerocoasters.ride.Ride;
import za.co.neroland.nerocoasters.ride.RideStore;
import za.co.neroland.nerocoasters.ride.Works;
import za.co.neroland.nerocoasters.track.Section;
import za.co.neroland.nerocoasters.track.TrackCells;
import za.co.neroland.nerocoasters.track.TrackNode;
import za.co.neroland.nerocoasters.track.TrackShape;

/**
 * The building of one ride: turning its plan into missing blocks, and the Builder Cart that lays them one after the
 * other. What is still to do is saved with the ride (the blocks that are missing, and whether they are to be built);
 * where the cart is, is memory only: after a restart it starts from the station again. It has no entity, so nothing
 * can hold it up and no chunk is loaded for it. Server thread only.
 */
public final class BuildRun {

    /** Why the cart stands still. */
    public enum Halt {
        NONE,
        /** A part it needs is not in stock. */
        MISSING,
        /** Something stands where the next block goes. */
        BLOCKED,
        /** The next block is in a place that is not loaded. */
        FAR
    }

    /** Blocks a second: how fast it drives at least while it works, and on its way home. */
    private static final double SLOWEST = 8;
    private static final double HOME = 12;
    /** From how far it lays a block, along the track. */
    private static final double ARM = 1;
    private static final int RETRY = 20;
    private static final int AT_ONCE = 200;

    private final ServerLevel level;
    private final Ride ride;
    private final RideRun run;

    private boolean stale = true;
    private @Nullable CompletableFuture<BuildOrder> working;
    private @Nullable BuildOrder order;
    /** The first step that may still be missing. */
    private int next;
    /** Where the cart is, in blocks from the station. */
    private double at;
    private double goal;
    private double credit;
    private int retry;
    private Halt halt = Halt.NONE;
    private boolean finishing;
    private CartState state = CartState.NONE;
    private double sentGoal;

    BuildRun(ServerLevel level, Ride ride, RideRun run) {
        this.level = level;
        this.ride = ride;
        this.run = run;
    }

    public CartState state() {
        return state;
    }

    public Halt halt() {
        return state == CartState.WAITING ? halt : Halt.NONE;
    }

    /** Whether blocks of the ride are still to be laid for the first time. */
    public static boolean building(Ride ride) {
        return ride.works().building() && !ride.broken().isEmpty();
    }

    // ---- the cart ---------------------------------------------------------------------------------------------

    /** A Builder Cart used on a designer or on the track of a ride. Whether it docked there. */
    public static boolean dock(ServerLevel level, BlockPos pos, ServerPlayer player) {
        RideStore store = RideStore.get(level);
        boolean table = level.getBlockState(pos).is(ModBlocks.RIDE_DESIGNER.get());
        boolean designer = table || level.getBlockState(pos).getBlock() instanceof FlatBaseBlock;
        if (table) {
            PlanWork.bind(level, pos, player);
        } else if (designer) {
            FlatWork.standsFor(level, pos, player);
        }
        Ride ride = designer ? store.designedAt(pos) : store.at(pos);
        if (ride == null && designer && !table) {
            // A base without a ride has no room, and the player has just been told what is in the way.
            return false;
        }
        if (ride == null || !designer && ride.flat() == null && ride.nodes().stream().noneMatch(n -> n.section() == Section.STATION)) {
            PlanWork.say(player, designer ? "no_ride" : "no_station");
            return false;
        }
        if (!TrackWork.mayEdit(player, ride)) {
            TrackWork.say(player, "not_yours");
            return false;
        }
        Works works = ride.works();
        if (works.designer() == null) {
            PlanWork.say(player, "no_designer");
            return false;
        }
        if (works.cart()) {
            PlanWork.say(player, "cart_there");
            return false;
        }
        store.setWorks(ride, works.withCart(true, true));
        BuildRun build = RideServer.runNow(level, ride).build();
        build.at = 0;
        build.halt = Halt.NONE;
        PlanWork.say(player, ride.flat() == null ? "cart_docked" : "cart_docked.flat");
        level.playSound(null, pos, SoundEvents.SMITHING_TABLE_USE, SoundSource.BLOCKS, 0.6F, 1.2F);
        return true;
    }

    /** Gives the cart back to {@code player}. What it has not laid stays missing. */
    public boolean takeCart(ServerPlayer player) {
        if (!ride.works().cart() || refused(player)) {
            return false;
        }
        RideStore.get(level).setWorks(ride, ride.works().withCart(false, false));
        if (!ride.show()) {
            TrackWork.give(player, new ItemStack(ModItems.BUILDER_CART.get()));
        }
        return true;
    }

    /** Lets the cart of {@code ride} go: it drops at the designer. */
    static void release(ServerLevel level, Ride ride) {
        Works works = ride.works();
        if (works.cart() && works.designer() != null) {
            RideStore.get(level).setWorks(ride, works.withCart(false, false));
            if (!ride.show() && level.isLoaded(works.designer())) {
                Block.popResource(level, works.designer(), new ItemStack(ModItems.BUILDER_CART.get()));
            }
        }
    }

    /**
     * The Ride Designer at {@code pos} is gone. The cart drops; the plan and what is built stay with the ride, for the
     * next designer near its station.
     */
    public static void designerGone(ServerLevel level, BlockPos pos) {
        RideStore store = RideStore.get(level);
        Ride ride = store.designedAt(pos);
        if (ride == null) {
            return;
        }
        release(level, ride);
        store.setWorks(ride, ride.works().withDesigner(null).withBuilding(false, false));
        RideServer.brokenChanged(level, ride);
    }

    // ---- what the buttons do ----------------------------------------------------------------------------------

    private boolean refused(ServerPlayer player) {
        return refused(player, TrackWork.mayEdit(player, ride));
    }

    private static boolean refused(ServerPlayer player, boolean may) {
        if (!may) {
            TrackWork.say(player, "not_yours");
        }
        return !may;
    }

    /**
     * Starts building: the plan if there is one, else what is missing, which an operator of the ride may ask for too.
     *
     * @param now lay everything that is loaded at once; for creative players only
     */
    public boolean start(ServerPlayer player, boolean now) {
        boolean may = ride.works().plan() == null ? TrackWork.mayRun(player, ride) : TrackWork.mayEdit(player, ride);
        if (refused(player, may) || now && !player.hasInfiniteMaterials()) {
            return false;
        }
        if (run.busy()) {
            TrackWork.say(player, "riders");
            return false;
        }
        Works works = ride.works();
        if (!now && !works.cart()) {
            PlanWork.say(player, ride.flat() == null ? "need_cart" : "need_cart.flat");
            return false;
        }
        RidePlan plan = works.plan();
        if (plan == null && ride.broken().isEmpty()) {
            PlanWork.say(player, "nothing_to_build");
            return false;
        }
        if (plan != null && !commit(plan, player)) {
            return false;
        }
        if (plan == null && !allowed(player)) {
            return false;
        }
        RideStore.get(level).clearOwed(ride);
        if (plan == null) {
            RideStore.get(level).setWorks(ride, works.withBuilding(true, player.hasInfiniteMaterials()));
            run.brokenChanged();
        }
        finishing = now;
        halt = Halt.NONE;
        retry = 0;
        return true;
    }

    /**
     * Whether {@code player} may build on every place a stopped build has left to do; tells them where not. Auto Repair
     * has no such check: it only puts back what stood there, and nobody may be there to ask for.
     */
    private boolean allowed(ServerPlayer player) {
        for (BlockPos pos : ride.broken()) {
            if (!ClaimChecks.mayInteract(player, level, pos)) {
                TrackWork.say(player, "protected");
                return false;
            }
        }
        return true;
    }

    /** Stops the cart. What is built stays, what is not stays missing. */
    public boolean stop(ServerPlayer player) {
        if (!building(ride) || refused(player)) {
            return false;
        }
        finishing = false;
        // Without this the cart would go on with the rest as if it were broken.
        RideStore.get(level).setWorks(ride, ride.works().withBuilding(false, false)
                .withCart(ride.works().cart(), false));
        run.brokenChanged();
        return true;
    }

    public boolean switchRepairs(ServerPlayer player) {
        Works works = ride.works();
        if (!works.cart() || refused(player, TrackWork.mayRun(player, ride))) {
            return false;
        }
        RideStore.get(level).setWorks(ride, works.withCart(true, !works.repairs()));
        return true;
    }

    /** Makes the plan the ride's track: old blocks it does not use are taken up, new ones count as missing. */
    private boolean commit(RidePlan plan, ServerPlayer player) {
        PlanWork.Known known = run.plan().known();
        if (run.plan().working() || known == null) {
            PlanWork.say(player, "working");
            return false;
        }
        Found stopper = known.stopper();
        if (stopper != null) {
            player.sendOverlayMessage(Component.translatable("nerocoasters.problem." + stopper.problem().id(),
                    known.nodeAt(stopper.at()) + 1, Math.round(stopper.value() * 10) / 10.0));
            return false;
        }
        RideStore store = RideStore.get(level);
        Map<BlockPos, RideBlock> old = RideBlock.all(store, ride);
        for (BlockPos pos : old.keySet()) {
            if (!level.isLoaded(pos)) {
                TrackWork.say(player, "far_away");
                return false;
            }
        }
        List<BlockPos> fresh = new ArrayList<>(RideStore.piecesOf(plan.nodes(), plan.closed()));
        plan.nodes().forEach(node -> fresh.add(Ride.at(node)));
        known.supports().forEach(support -> support.cells().forEach(cell -> fresh.add(Ride.pos(cell))));
        for (BlockPos pos : fresh) {
            if (old.containsKey(pos) && !ride.broken().contains(pos)) {
                continue;
            }
            Ride there = store.at(pos);
            String problem = there != null && there != ride ? "in_the_way"
                    : store.passed(pos, ride) ? "piece_passes"
                    : !level.isInWorldBounds(pos) ? "out_of_world"
                    : !ClaimChecks.mayInteract(player, level, pos) ? "protected" : null;
            if (problem != null) {
                TrackWork.say(player, problem, pos.getX(), pos.getY(), pos.getZ());
                return false;
            }
        }
        for (BlockPos pos : RideStore.at(TrackCells.swept(TrackShape.of(plan.nodes(), plan.closed())))) {
            Ride there = store.at(pos);
            if (there != null && there != ride) {
                TrackWork.say(player, "piece_in_the_way", pos.getX(), pos.getY(), pos.getZ());
                return false;
            }
        }
        RidePlan before = run.plan().standing();
        Set<BlockPos> missing = Set.copyOf(ride.broken());
        boolean free = player.hasInfiniteMaterials();
        store.setTrack(ride, plan.nodes(), plan.closed());
        store.setWorks(ride, ride.works().withPlan(null).withSupports(known.supports()).withBuilding(true, free));
        Map<BlockPos, RideBlock> now = RideBlock.all(store, ride);
        // Track of another material is taken up and laid anew.
        Material was = ride.livery().family().material();
        Material will = plan.livery().family().material();
        Predicate<RideBlock> same = kind -> kind.item(was) == kind.item(will);
        now.forEach((pos, kind) -> {
            boolean stands = old.get(pos) == kind && !missing.contains(pos) && same.test(kind);
            if (!stands && (same.test(kind) || !old.containsKey(pos)) && level.isLoaded(pos)
                    && kind.is(level.getBlockState(pos), will) && (kind != RideBlock.TRACK || will == Material.STEEL)) {
                // Somebody put the right block there already. A loose piece of track counts as steel.
                kind.put(level, pos, will);
                stands = true;
            }
            store.setBroken(ride, pos, !stands);
        });
        int[] back = new int[RideBlock.values().length];
        old.forEach((pos, kind) -> {
            if ((now.get(pos) != kind || !same.test(kind)) && kind.takeUp(level, pos, was)) {
                back[kind.ordinal()]++;
            }
        });
        for (RideBlock kind : RideBlock.values()) {
            if (!free && !ride.show() && back[kind.ordinal()] > 0) {
                Stock.give(level, ride.works().designer(), kind.item(was), back[kind.ordinal()]);
            }
        }
        TrackWork.dress(level, ride);
        trains(plan, player);
        store.setLivery(ride, plan.livery());
        run.plan().committed(before, plan);
        RideServer.changed(level, ride);
        return true;
    }

    /**
     * Gives the ride the trains of the plan. A survival player pays for their cars with cars of its kind, or gets them
     * back. With too few of them there are fewer trains, and then a shorter one.
     */
    private void trains(RidePlan plan, ServerPlayer player) {
        Family family = plan.livery().family();
        int cars = Math.min(plan.cars(), NeroCoastersConfig.mostCars());
        int trains = Math.min(plan.trains(), NeroCoastersConfig.mostTrains());
        int wanted = cars * trains;
        int have = ride.carItems();
        if (family != ride.livery().family()) {
            if (!ride.show()) {
                TrackWork.giveBack(player, ModItems.carOf(ride.livery().family()), have);
            }
            have = 0;
        }
        if (!player.hasInfiniteMaterials()) {
            if (wanted > have) {
                have += TrackWork.take(player, ModItems.carOf(family), wanted - have);
                if (have < wanted) {
                    PlanWork.say(player, "cars_short", wanted - have);
                    trains = Math.max(1, have / cars);
                    cars = Math.min(cars, have);
                }
            }
            if (!ride.show()) {
                TrackWork.giveBack(player, ModItems.carOf(family), have - cars * trains);
            }
        }
        RideStore.get(level).setCars(ride, cars);
        RideStore.get(level).setTrains(ride, trains);
    }

    // ---- one tick ---------------------------------------------------------------------------------------------

    /** The track changed. */
    void changed() {
        stale = true;
    }

    /** Something broke or was mended by hand. */
    void brokenChanged() {
        next = 0;
    }

    void tick() {
        sums();
        Works works = ride.works();
        if (finishing) {
            finish();
        }
        if (works.building() && ride.broken().isEmpty()) {
            done();
            works = ride.works();
        }
        if (!works.cart()) {
            show(CartState.NONE, 0, 0);
            return;
        }
        if (order == null) {
            show(CartState.DOCKED, 0, 0);
            return;
        }
        if (!ride.broken().isEmpty() && (works.building() || works.repairs())) {
            work(works);
        } else if (at > 0) {
            home();
        } else {
            show(CartState.DOCKED, 0, 0);
        }
    }

    /** Works out the order of the blocks in the background. */
    private void sums() {
        if (working != null && working.isDone()) {
            BuildOrder done = working.isCompletedExceptionally() ? null : working.join();
            working = null;
            if (!stale) {
                order = done;
                next = 0;
                at = done == null ? 0 : Math.min(at, done.length());
                // The place along the track means something else now.
                state = CartState.NONE;
            }
        }
        if (stale && working == null) {
            stale = false;
            List<TrackNode> nodes = ride.nodes();
            if (nodes.isEmpty() && ride.flat() == null) {
                order = null;
                return;
            }
            boolean closed = ride.closed();
            var supports = ride.works().supports();
            working = CompletableFuture.supplyAsync(() -> BuildOrder.of(nodes, closed, supports),
                    Util.backgroundExecutor());
        }
    }

    /**
     * The next missing block along the track. In a free build the blocks that take material and have none are left out,
     * so one block somebody broke does not hold up the rest; null when only such blocks are left.
     */
    private @Nullable Step target(boolean free) {
        List<Step> steps = order.steps();
        while (next < steps.size() && !ride.broken().contains(Ride.pos(steps.get(next).cell()))) {
            next++;
        }
        RideStore store = RideStore.get(level);
        int[] have = free && !ride.owed().isEmpty()
                ? Stock.count(level, ride.works().designer(), ride.livery().family().material()) : new int[0];
        Predicate<BlockPos> wanted = pos -> {
            if (!ride.broken().contains(pos)) {
                return false;
            }
            RideBlock kind = free && ride.owed().contains(pos) ? RideBlock.of(store, ride, pos) : null;
            return kind == null || have[kind.ordinal()] > 0;
        };
        Step step = order.next(next, cell -> wanted.test(Ride.pos(cell)));
        if (step != null) {
            return step;
        }
        // Never in the order, so there is no place for it: laid from where the cart is.
        return ride.broken().stream().filter(wanted).findFirst().map(pos -> new Step(Ride.cell(pos), at)).orElse(null);
    }

    private void work(Works works) {
        if (working != null || stale) {
            return;
        }
        double pace = NeroCoastersConfig.builderBlocksPerSecond() / 20.0;
        double drive = Math.max(SLOWEST, NeroCoastersConfig.builderBlocksPerSecond() * 1.5) / 20;
        if (retry > 0) {
            retry--;
            return;
        }
        credit = Math.min(credit + pace, Math.max(1, pace));
        boolean free = works.building() && works.free();
        Step target = target(free);
        if (target == null) {
            waits(Halt.MISSING);
            return;
        }
        double way = target.at() - at;
        at = Math.abs(way) <= drive ? target.at() : at + Math.copySign(drive, way);
        while (credit >= 1 && Math.abs(target.at() - at) <= ARM) {
            BlockPos pos = Ride.pos(target.cell());
            Halt why = lay(pos, free && !ride.owed().contains(pos));
            if (why != Halt.NONE) {
                waits(why);
                return;
            }
            halt = Halt.NONE;
            credit--;
            if (ride.broken().isEmpty()) {
                return;
            }
            target = target(free);
            if (target == null) {
                return;
            }
        }
        // The goal is told once for a stretch, not for every block.
        if (!steady() || Math.abs(goal - at) < 0.01 || way < 0 != goal < at) {
            goal = stretch(target.at());
        }
        show(works.building() ? CartState.BUILDING : CartState.REPAIRING, goal, Math.min(drive, speed(pace)) * 20);
    }

    /** Stands where it is for a second, then tries again. */
    private void waits(Halt why) {
        halt = why;
        retry = RETRY;
        show(CartState.WAITING, at, 0);
    }

    private boolean steady() {
        return state == CartState.BUILDING || state == CartState.REPAIRING;
    }

    /** How far the missing blocks go on from {@code from} without a gap a cart would hurry over. */
    private double stretch(double from) {
        List<Step> steps = order.steps();
        double end = from;
        for (int i = next; i < steps.size() && steps.get(i).at() - end < 4 && end - from < 16; i++) {
            if (ride.broken().contains(Ride.pos(steps.get(i).cell()))) {
                end = steps.get(i).at();
            }
        }
        return end;
    }

    /** Blocks of track a tick it gets on with, laying {@code pace} blocks a tick up to its goal. */
    private double speed(double pace) {
        List<Step> steps = order.steps();
        int left = 0;
        for (int i = next; i < steps.size() && steps.get(i).at() <= goal; i++) {
            left += ride.broken().contains(Ride.pos(steps.get(i).cell())) ? 1 : 0;
        }
        return left <= 1 ? Double.MAX_VALUE : Math.abs(goal - at) * pace / left;
    }

    /** Lays one block, from stock unless it is free. */
    private Halt lay(BlockPos pos, boolean free) {
        RideStore store = RideStore.get(level);
        RideBlock kind = RideBlock.of(store, ride, pos);
        if (kind == null) {
            store.setBroken(ride, pos, false);
            return Halt.NONE;
        }
        if (!level.isLoaded(pos)) {
            return Halt.FAR;
        }
        Material material = ride.livery().family().material();
        if (!kind.fits(level, pos, material)) {
            return Halt.BLOCKED;
        }
        if (!free && !kind.is(level.getBlockState(pos), material)
                && !Stock.take(level, ride.works().designer(), kind, material)) {
            return Halt.MISSING;
        }
        kind.put(level, pos, material);
        store.setBroken(ride, pos, false);
        run.laid();
        level.playSound(null, pos, SoundEvents.ANVIL_LAND, SoundSource.BLOCKS, 0.1F, 1.7F);
        return Halt.NONE;
    }

    /** Lays what it can of the rest, a few hundred blocks a tick. */
    private void finish() {
        RideStore store = RideStore.get(level);
        Material material = ride.livery().family().material();
        int laid = 0;
        for (BlockPos pos : List.copyOf(ride.broken())) {
            RideBlock kind = RideBlock.of(store, ride, pos);
            if (kind == null || level.isLoaded(pos) && kind.fits(level, pos, material)) {
                if (kind != null) {
                    kind.put(level, pos, material);
                }
                store.setBroken(ride, pos, false);
                if (++laid >= AT_ONCE) {
                    break;
                }
            }
        }
        if (laid > 0) {
            run.laid();
        }
        // The cart goes on with what could not be reached.
        finishing = laid >= AT_ONCE && !ride.broken().isEmpty();
    }

    private void done() {
        RideStore.get(level).setWorks(ride, ride.works().withBuilding(false, false));
        run.brokenChanged();
        if (!ride.show()) {
            CoasterMilestones.record(level.getServer(), ride.owner(), CoasterMilestones.CART_BUILT);
        }
        BlockPos home = RidePower.home(ride);
        if (home != null) {
            level.playSound(null, home, SoundEvents.UI_TOAST_CHALLENGE_COMPLETE, SoundSource.BLOCKS, 1, 1);
        }
        for (ServerPlayer player : run.viewers()) {
            CoasterNetwork.send(player, new RidePayloads.RideFinished(ride.id()));
        }
    }

    /** Back to the station, the shorter way when the track is whole. */
    private void home() {
        boolean on = order.closed() && ride.broken().isEmpty() && at > order.length() / 2;
        goal = on ? order.length() : 0;
        double way = goal - at;
        at = Math.abs(way) <= HOME / 20 ? 0 : at + Math.copySign(HOME / 20, way);
        show(at == 0 ? CartState.DOCKED : CartState.RETURNING, at == 0 ? 0 : goal, at == 0 ? 0 : HOME);
    }

    // ---- who is shown it --------------------------------------------------------------------------------------

    /** Tells the viewers, when the cart does something else or drives somewhere else. */
    private void show(CartState now, double to, double speed) {
        if (now == state && Math.abs(to - sentGoal) < 0.01) {
            return;
        }
        boolean nothing = now == CartState.NONE && state == CartState.NONE;
        state = now;
        sentGoal = to;
        if (!nothing) {
            send(run.viewers(), speed);
        }
    }

    void greet(Iterable<ServerPlayer> fresh) {
        if (state != CartState.NONE) {
            send(fresh, state == CartState.RETURNING ? HOME
                    : steady() ? Math.min(SLOWEST, NeroCoastersConfig.builderBlocksPerSecond()) : 0);
        }
    }

    private void send(Iterable<ServerPlayer> to, double speed) {
        double start = order == null ? 0 : order.start();
        RidePayloads.CartSync sync = new RidePayloads.CartSync(ride.id(), state, start + at, start + sentGoal, speed);
        for (ServerPlayer player : to) {
            CoasterNetwork.send(player, sync);
        }
    }

    /** How many of each {@link RideBlock} are in stock for the plan, or for the ride when there is no plan. */
    public int[] stock() {
        return Stock.count(level, ride.works().designer(), run.plan().current().livery().family().material());
    }
}
