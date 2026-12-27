package za.co.neroland.nerocoasters.server;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

import org.jetbrains.annotations.Nullable;

import za.co.neroland.nerolandcore.protection.ClaimChecks;
import za.co.neroland.nerolandcore.repair.FieldRepairable;

import za.co.neroland.nerocoasters.block.PartsBlockEntity;
import za.co.neroland.nerocoasters.block.RideDesignerBlock;
import za.co.neroland.nerocoasters.block.RideDesignerBlockEntity;
import za.co.neroland.nerocoasters.block.TrackNodeBlock;
import za.co.neroland.nerocoasters.config.NeroCoastersConfig;
import za.co.neroland.nerocoasters.design.PlanReport;
import za.co.neroland.nerocoasters.design.RidePlan;
import za.co.neroland.nerocoasters.design.Supports;
import za.co.neroland.nerocoasters.physics.RideForces;
import za.co.neroland.nerocoasters.physics.TrainMotion;
import za.co.neroland.nerocoasters.progression.CoasterMilestones;
import za.co.neroland.nerocoasters.registry.ModBlocks;
import za.co.neroland.nerocoasters.registry.ModItems;
import za.co.neroland.nerocoasters.ride.Dispatch;
import za.co.neroland.nerocoasters.ride.Family;
import za.co.neroland.nerocoasters.ride.Livery;
import za.co.neroland.nerocoasters.ride.Material;
import za.co.neroland.nerocoasters.ride.Ride;
import za.co.neroland.nerocoasters.ride.RideStore;
import za.co.neroland.nerocoasters.ride.RideTrack;
import za.co.neroland.nerocoasters.ride.Traffic;
import za.co.neroland.nerocoasters.ride.Works;
import za.co.neroland.nerocoasters.track.Cell;
import za.co.neroland.nerocoasters.track.Mover;
import za.co.neroland.nerocoasters.track.Section;
import za.co.neroland.nerocoasters.track.Spur;
import za.co.neroland.nerocoasters.track.Support;
import za.co.neroland.nerocoasters.track.TrackCells;
import za.co.neroland.nerocoasters.track.TrackChain;
import za.co.neroland.nerocoasters.track.TrackNode;
import za.co.neroland.nerocoasters.track.TrackPath;
import za.co.neroland.nerocoasters.track.TrackShape;
import za.co.neroland.nerocoasters.track.Vec;

/**
 * Every change to a ride's track: placing and joining nodes, steering them, breaking and repairing. A piece of track
 * costs one Steel Track, a change only the difference, and creative players pay nothing. Server thread only; which node
 * a player picked with the Track Wrench is session memory.
 */
public final class TrackWork {

    /** The furthest apart two joined nodes may be, in blocks. */
    public static final int LONGEST_STRETCH = 64;
    public static final double LONGEST_RIDE = 4000;
    private static final int REPAIR_REACH = 6;
    /** The steepest a turntable may lie. */
    private static final double LEVEL = 0.02;

    /** The node a player's wrench holds. */
    private record Picked(ServerLevel level, BlockPos pos) { }

    private static final Map<UUID, Picked> PICKED = new HashMap<>();

    private TrackWork() {
    }

    static void clear() {
        PICKED.clear();
    }

    /** Forgets the session memory of one player. */
    public static void forget(UUID player) {
        PICKED.remove(player);
    }

    /** Whether {@code player} may run it: who may change it, and its operators. */
    public static boolean mayRun(ServerPlayer player, Ride ride) {
        return mayEdit(player, ride) || ride.park().operators().contains(player.getUUID());
    }

    /** Whether {@code player} may change {@code ride}: its owner, an operator of the server, or anybody when it belongs to nobody. */
    public static boolean mayEdit(ServerPlayer player, Ride ride) {
        return ride.owner() == null || ride.owner().equals(player.getUUID())
                || player.level().getServer().getPlayerList().isOp(player.nameAndId());
    }

    /**
     * Whether {@code player} may break the block at {@code pos}: a ride's nodes, track, supports, Ride Designer and base
     * belong to its owner. Tells a player who may not.
     */
    public static boolean mayBreak(ServerPlayer player, BlockPos pos) {
        ServerLevel level = player.level();
        RideStore store = RideStore.get(level);
        Ride ride = store.at(pos);
        if (ride == null) {
            ride = store.designedAt(pos);
        }
        if (ride == null || mayEdit(player, ride)) {
            return true;
        }
        say(player, "not_yours");
        return false;
    }

    /** Opens or closes {@code ride} because a player said so: no test lap opens it later. */
    public static void setOpen(ServerLevel level, Ride ride, boolean open) {
        RideStore store = RideStore.get(level);
        store.setOpen(ride, open);
        store.setWorks(ride, ride.works().withReopen(false));
    }

    private static boolean refused(ServerPlayer player, ServerLevel level, Ride ride) {
        if (!mayEdit(player, ride)) {
            say(player, "not_yours");
            return true;
        }
        RideRun run = RideServer.run(level, ride);
        if (run != null && run.busy()) {
            say(player, "riders");
            return true;
        }
        if (BuildRun.building(ride)) {
            say(player, "building");
            return true;
        }
        return false;
    }

    /** A line on the action bar. */
    public static void say(ServerPlayer player, String key, Object... args) {
        player.sendOverlayMessage(Component.translatable("nerocoasters.track." + key, args));
    }

    // ---- nodes ------------------------------------------------------------------------------------------------

    /**
     * A player placed a Track Node or a support. Where a ride misses just that block it is a repair; elsewhere a
     * node is a ride of one node, theirs.
     */
    public static void placed(ServerLevel level, BlockPos pos, @Nullable ServerPlayer player) {
        RideStore store = RideStore.get(level);
        Ride ride = store.at(pos);
        RideBlock kind = ride == null ? null : RideBlock.of(store, ride, pos);
        if (kind != null && ride.broken().contains(pos) && kind.is(level.getBlockState(pos), material(ride))) {
            mend(level, ride, pos);
            if (player != null) {
                CoasterMilestones.record(level.getServer(), player.getUUID(), CoasterMilestones.FIRST_REPAIR);
            }
        } else if (ride == null && player != null && ModBlocks.isSupport(level.getBlockState(pos))) {
            holdFrom(level, store, pos, player);
        } else if (ride == null && RideBlock.NODE.is(level.getBlockState(pos), Material.STEEL)) {
            store.add(player == null ? null : player.getUUID(), List.of(TrackNode.free(Ride.cell(pos).middle(), Section.TRACK)),
                    false, false);
        }
    }

    /**
     * A post that somebody put up block by block beside hanging track, and that now ends as high as one of the ride's own
     * does, becomes one of them: it reaches over and holds the track.
     */
    private static void holdFrom(ServerLevel level, RideStore store, BlockPos pos, ServerPlayer player) {
        Vec post = Ride.cell(pos).middle();
        for (Ride ride : store.rides()) {
            RideRun run = RideServer.run(level, ride);
            RideTrack track = run == null || !ride.livery().family().hangs() ? null : run.track();
            if (track == null || !mayEdit(player, ride) || run.busy() || BuildRun.building(ride)
                    || !RideBlock.SUPPORT.is(level.getBlockState(pos), material(ride))) {
                continue;
            }
            TrackPath path = track.path();
            Vec best = null;
            double near = Supports.REACH + 0.5;
            for (int i = 0; i < path.size(); i++) {
                Vec at = path.origin().plus(path.localOf(i));
                double off = Math.hypot(at.x() - post.x(), at.z() - post.z());
                if (off < near && Math.floor(at.y()) + Support.RISE == pos.getY() && path.upOf(i).y() > 0) {
                    near = off;
                    best = at;
                }
            }
            if (best == null || near < ride.livery().family().room().beside()) {
                continue;
            }
            BlockPos foot = pos;
            while (level.isInWorldBounds(foot.below()) && store.at(foot.below()) == null
                    && RideBlock.SUPPORT.is(level.getBlockState(foot.below()), material(ride))) {
                foot = foot.below();
            }
            List<Support> supports = new ArrayList<>(ride.works().supports());
            supports.add(new Support(post.x(), post.z(), foot.getY(), best.y(), best.x(), best.z()));
            store.setWorks(ride, ride.works().withSupports(supports));
            for (BlockPos cell : BlockPos.betweenClosed(foot, pos)) {
                RideBlock.SUPPORT.put(level, cell.immutable(), material(ride));
            }
            RideServer.changed(level, ride);
            say(player, "post_holds");
            return;
        }
    }

    /**
     * The ride of the node block at {@code pos}. A node the store has no word of (from a structure, say) joins it now.
     * Null for a node that stands where a ride has track or a support: that place is taken.
     */
    public static @Nullable Ride rideOf(ServerLevel level, BlockPos pos) {
        RideStore store = RideStore.get(level);
        Ride ride = store.at(pos);
        if (ride != null) {
            return ride.indexOf(pos) < 0 ? null : ride;
        }
        return store.add(null, List.of(TrackNode.free(Ride.cell(pos).middle(), Section.TRACK)), false, false);
    }

    /** The Track Wrench on a node: the first picks it up, the second lays track from the first to here. */
    public static void wrench(ServerLevel level, BlockPos pos, ServerPlayer player) {
        Ride ride = rideOf(level, pos);
        if (ride == null) {
            say(player, "stray");
            return;
        }
        if (!mayEdit(player, ride)) {
            say(player, "not_yours");
            return;
        }
        Picked from = PICKED.remove(player.getUUID());
        if (from != null && from.level == level && !from.pos.equals(pos)
                && level.getBlockState(from.pos).is(ModBlocks.TRACK_NODE.get())) {
            join(level, from.pos, pos, player);
            return;
        }
        if (from != null && from.pos.equals(pos)) {
            say(player, "let_go");
            return;
        }
        PICKED.put(player.getUUID(), new Picked(level, pos.immutable()));
        say(player, "picked");
        level.playSound(null, pos, SoundEvents.LEVER_CLICK, SoundSource.BLOCKS, 0.6F, 1.4F);
    }

    /** Lays track from the node at {@code a} to the node at {@code b}. */
    private static void join(ServerLevel level, BlockPos a, BlockPos b, ServerPlayer player) {
        RideStore store = RideStore.get(level);
        Ride first = rideOf(level, a);
        Ride second = rideOf(level, b);
        if (first == null || second == null) {
            say(player, "stray");
            return;
        }
        if (refused(player, level, first) || refused(player, level, second)) {
            return;
        }
        if (!a.closerThan(b, LONGEST_STRETCH)) {
            say(player, "too_far", LONGEST_STRETCH);
            return;
        }
        if (first != second && first.works().designer() != null && second.works().designer() != null) {
            say(player, "two_designers");
            return;
        }
        if (first != second && !bare(store, first) && !bare(store, second)
                && material(first) != material(second)) {
            say(player, "other_material");
            return;
        }
        if (first.closed() || second.closed()) {
            say(player, "circuit_done");
            return;
        }
        int from = first.indexOf(a);
        int to = second.indexOf(b);
        if (first == second) {
            int last = first.nodes().size() - 1;
            if (last < 2 || Math.min(from, to) != 0 || Math.max(from, to) != last) {
                say(player, "not_an_end");
                return;
            }
            // Whichever end was picked first, the track keeps running the way it does.
            if (lay(level, first, null, first.nodes(), true, player)) {
                done(level, b, player, "circuit");
            }
            return;
        }
        boolean endOfFirst = from == first.nodes().size() - 1;
        boolean startOfSecond = to == 0;
        if (!endOfFirst && from != 0 || !startOfSecond && to != second.nodes().size() - 1) {
            say(player, "not_an_end");
            return;
        }
        List<TrackNode> nodes = new ArrayList<>(endOfFirst ? first.nodes() : TrackChain.reversed(first.nodes(), false));
        nodes.addAll(startOfSecond ? second.nodes() : TrackChain.reversed(second.nodes(), false));
        // The longer row keeps its name, cars and settings.
        Ride keep = second.nodes().size() > first.nodes().size() ? second : first;
        if (lay(level, keep, keep == first ? second : first, nodes, false, player)) {
            done(level, b, player, "joined");
        }
    }

    private static void done(ServerLevel level, BlockPos pos, ServerPlayer player, String key) {
        say(player, key);
        level.playSound(null, pos, SoundEvents.SMITHING_TABLE_USE, SoundSource.BLOCKS, 0.4F, 1.5F);
    }

    /** Changes one node of a ride. False, and the reason on the player's screen, when the track cannot be laid so. */
    public static boolean change(ServerLevel level, Ride ride, int index, TrackNode node, ServerPlayer player) {
        if (refused(player, level, ride)) {
            return false;
        }
        List<TrackNode> nodes = ride.with(index, node);
        TrackNode was = ride.nodes().get(index);
        if ((node.section() != was.section() || node.value() != was.value())
                && !works(player, ride, nodes, index)) {
            return false;
        }
        return lay(level, ride, null, nodes, ride.closed(), player);
    }

    /** Whether a train could use the section that starts at node {@code index} as it is now; tells the player why not. */
    private static boolean works(ServerPlayer player, Ride ride, List<TrackNode> nodes, int index) {
        Section kind = nodes.get(index).section();
        if (!kind.moves() && kind != Section.SPUR && kind != Section.BLOCK) {
            return true;
        }
        Component name = Component.translatable("nerocoasters.section." + kind.id());
        RideForces forces = ride.forces(1);
        TrackPath path = TrackShape.of(nodes, ride.closed());
        if (kind == Section.SPUR) {
            Spur spur = path == null ? null
                    : path.spurs().stream().filter(s -> s.node() == index).findFirst().orElse(null);
            if (spur == null) {
                say(player, "spur_no_place", name);
                return false;
            }
            return roomy(player, name, spur.end() - spur.enter() - TrainMotion.BUFFER, forces);
        }
        if (kind.moves()) {
            Mover mover = path == null ? null
                    : path.movers().stream().filter(m -> m.node() == index).findFirst().orElse(null);
            if (mover == null) {
                say(player, "piece_no_end", name);
                return false;
            }
            if (!roomy(player, name, mover.to() - mover.from(), forces)) {
                return false;
            }
            if (kind == Section.TURNTABLE && Math.abs(path.directionOf(path.index(
                    (mover.from() + mover.to()) / 2)).y()) > LEVEL) {
                say(player, "piece_level", name);
                return false;
            }
        }
        RideTrack track = ride.closed() ? RideTrack.of(nodes, true, forces) : null;
        if (track != null) {
            double at = track.path().nodeAt(index);
            if (track.weak().stream().anyMatch(hold -> hold.kind() == kind && hold.from() <= at + 1 && hold.to() > at)) {
                say(player, "piece_weak", name);
                return false;
            }
        }
        return true;
    }

    /** Whether a train fits on {@code length} blocks of track. */
    private static boolean roomy(ServerPlayer player, Component name, double length, RideForces forces) {
        double train = forces.reach() + forces.spacing();
        if (length < train - 1.0E-3) {
            say(player, "piece_short", name, (int) Math.floor(length), (int) Math.ceil(train));
            return false;
        }
        return true;
    }

    /** Turns the ride round, so trains run the other way. */
    public static boolean reverse(ServerLevel level, Ride ride, ServerPlayer player) {
        return !refused(player, level, ride)
                && lay(level, ride, null, TrackChain.reversed(ride.nodes(), ride.closed()), ride.closed(), player);
    }

    /**
     * Gives {@code ride} (and {@code other}, which ends) the track through {@code nodes}: checks every new block, takes
     * the track, then changes the store and the world.
     */
    private static boolean lay(ServerLevel level, Ride ride, @Nullable Ride other, List<TrackNode> nodes, boolean closed,
            ServerPlayer player) {
        TrackPath path = TrackShape.of(nodes, closed);
        if (path != null && path.length() > LONGEST_RIDE) {
            say(player, "too_long", (int) LONGEST_RIDE);
            return false;
        }
        RideStore store = RideStore.get(level);
        Set<BlockPos> old = new LinkedHashSet<>(store.pieces(ride));
        Set<BlockPos> posts = new LinkedHashSet<>(store.supports(ride));
        Set<BlockPos> missing = new LinkedHashSet<>(ride.broken());
        List<Support> supports = new ArrayList<>(ride.works().supports());
        Works works = ride.works();
        if (other != null) {
            old.addAll(store.pieces(other));
            posts.addAll(store.supports(other));
            missing.addAll(other.broken());
            supports.addAll(other.works().supports());
            works = merged(works, other.works());
        }
        Set<BlockPos> next = RideStore.piecesOf(nodes, closed);
        List<BlockPos> fresh = new ArrayList<>();
        for (BlockPos pos : next) {
            if (old.contains(pos)) {
                continue;
            }
            // The track may go where a support of its own is; the support makes room.
            String problem = problem(level, store, ride, pos, player, posts.contains(pos));
            if (problem != null) {
                say(player, problem, pos.getX(), pos.getY(), pos.getZ());
                return false;
            }
            fresh.add(pos);
        }
        Set<BlockPos> swept = RideStore.at(TrackCells.swept(path));
        Set<BlockPos> own = new HashSet<>(old);
        own.addAll(next);
        nodes.forEach(node -> own.add(Ride.at(node)));
        for (TrackNode node : nodes) {
            BlockPos pos = Ride.at(node);
            if (store.passed(pos, ride) && (other == null || store.passed(pos, other))) {
                say(player, "piece_passes", pos.getX(), pos.getY(), pos.getZ());
                return false;
            }
        }
        if (!swept.isEmpty() && !free(level, store, ride, path, swept, own, posts, player)) {
            return false;
        }
        supports.removeIf(support -> !holds(support, nodes, next)
                || support.cells().stream().anyMatch(cell -> swept.contains(Ride.pos(cell))));
        Set<BlockPos> kept = cells(supports);
        List<BlockPos> gone = new ArrayList<>();
        int back = 0;
        for (BlockPos pos : old) {
            if (!next.contains(pos)) {
                gone.add(pos);
                back += missing.contains(pos) ? 0 : 1;
            }
        }
        Livery livery = old.isEmpty() && posts.isEmpty() ? livery(player, ride, fresh.size())
                : other != null && bare(store, ride) ? other.livery() : ride.livery();
        Material material = livery.family().material();
        Item track = ModItems.trackOf(material);
        int needed = ride.show() ? Math.max(0, fresh.size() - back) : fresh.size() - back;
        if (!pay(player, track, needed)) {
            say(player, "need_track", needed, track.getName(new ItemStack(track)));
            return false;
        }
        int loose = 0;
        for (BlockPos pos : posts) {
            if (!kept.contains(pos)) {
                loose += !missing.contains(pos) && RideBlock.SUPPORT.takeUp(level, pos, material) ? 1 : 0;
            }
        }
        if (other != null) {
            store.remove(other);
            if (!other.show()) {
                giveBack(player, ModItems.carOf(other.livery().family()), other.carItems());
            }
        }
        if (livery.family() != ride.livery().family() && ride.cars() > 0) {
            // Cars of another kind do not fit this track.
            if (!ride.show()) {
                giveBack(player, ModItems.carOf(ride.livery().family()), ride.carItems());
            }
            store.setCars(ride, 0);
            store.setTrains(ride, 1);
        }
        store.setTrack(ride, nodes, closed);
        store.setWorks(ride, works.withSupports(supports));
        store.setLivery(ride, livery);
        fresh.forEach(missing::remove);
        missing.forEach(pos -> store.setBroken(ride, pos, true));
        sweep(level, store, gone);
        for (BlockPos pos : fresh) {
            RideBlock.TRACK.put(level, pos, material(ride));
        }
        if (!ride.show()) {
            giveBack(player, ModItems.supportOf(material), loose);
        }
        dress(level, ride);
        RideServer.changed(level, ride);
        return true;
    }

    /** Whether nothing yet says what a ride is made of. */
    private static boolean bare(RideStore store, Ride ride) {
        return store.pieces(ride).isEmpty() && store.supports(ride).isEmpty();
    }

    static Material material(Ride ride) {
        return ride.livery().family().material();
    }

    /** What the first track of a ride is laid with: what the player holds, else the first kind they carry enough of, or else any of. */
    private static Livery livery(ServerPlayer player, Ride ride, int count) {
        Material some = null;
        Inventory inventory = player.getInventory();
        for (Material material : Material.values()) {
            Item track = ModItems.trackOf(material);
            if ((player.getMainHandItem().is(track) || player.getOffhandItem().is(track))
                    && (player.hasInfiniteMaterials() || inventory.countItem(track) >= count)) {
                return ride.livery().with(material == material(ride) ? ride.livery().family() : material.first());
            }
        }
        for (int slot = 0; slot < inventory.getContainerSize(); slot++) {
            for (Material material : Material.values()) {
                Item track = ModItems.trackOf(material);
                if (inventory.getItem(slot).is(track)) {
                    if (player.hasInfiniteMaterials() || inventory.countItem(track) >= count) {
                        return ride.livery().family().material() == material ? ride.livery()
                                : ride.livery().with(material.first());
                    }
                    some = some == null ? material : some;
                }
            }
        }
        return some == null || some == material(ride) ? ride.livery() : ride.livery().with(some.first());
    }

    /** The works of two rides that become one. Only one of them has a designer. */
    private static Works merged(Works keep, Works other) {
        Works from = keep.designer() == null && other.designer() != null ? other : keep;
        return new Works(from.plan() != null ? from.plan() : from == keep ? other.plan() : keep.plan(), List.of(), false,
                false, from.designer(), from.cart(), from.repairs(), keep.reopen() || other.reopen());
    }

    /** Whether {@code support} still has track of {@code nodes} and {@code pieces} on it and none through it. */
    private static boolean holds(Support support, List<TrackNode> nodes, Set<BlockPos> pieces) {
        Set<BlockPos> track = new HashSet<>(pieces);
        nodes.forEach(node -> track.add(Ride.at(node)));
        if (support.cells().stream().anyMatch(cell -> track.contains(Ride.pos(cell)))) {
            return false;
        }
        BlockPos top = BlockPos.containing(support.toX(), support.top(), support.toZ());
        for (BlockPos pos : BlockPos.betweenClosed(top.offset(-1, -1, -1), top.offset(1, 1, 1))) {
            if (track.contains(pos)) {
                return true;
            }
        }
        return false;
    }

    private static Set<BlockPos> cells(List<Support> supports) {
        Set<BlockPos> out = new HashSet<>();
        supports.forEach(support -> support.cells().forEach(cell -> out.add(Ride.pos(cell))));
        return out;
    }

    /** Why a piece of track cannot go to {@code pos}; null when it can. */
    private static @Nullable String problem(ServerLevel level, RideStore store, Ride ride, BlockPos pos,
            ServerPlayer player, boolean own) {
        if (!level.isLoaded(pos)) {
            return "far_away";
        }
        if (!level.isInWorldBounds(pos)) {
            return "out_of_world";
        }
        // Something else may stand where a support of the ride is missing.
        if (own ? !ModBlocks.isSupport(level.getBlockState(pos)) && !replaceable(level, pos)
                : store.at(pos) != null || !replaceable(level, pos)) {
            return "in_the_way";
        }
        if (store.passed(pos, ride)) {
            return "piece_passes";
        }
        return ClaimChecks.mayInteract(player, level, pos) ? null : "protected";
    }

    /** Whether the pieces of {@code path} that move have all of their way free; tells the player what is in it. */
    private static boolean free(ServerLevel level, RideStore store, Ride ride, TrackPath path, Set<BlockPos> swept,
            Set<BlockPos> own, Set<BlockPos> posts, ServerPlayer player) {
        for (Mover mover : path.movers()) {
            for (Cell cell : TrackCells.crossed(path, mover)) {
                say(player, "piece_crosses", cell.x(), cell.y(), cell.z());
                return false;
            }
        }
        Set<BlockPos> before = store.swept(ride);
        for (BlockPos pos : swept) {
            // Its own track there is where the moving piece joins on, or comes up with this change.
            if (before.contains(pos) || own.contains(pos)) {
                continue;
            }
            String problem = problem(level, store, ride, pos, player, posts.contains(pos));
            if (problem != null) {
                say(player, problem.equals("in_the_way") ? "piece_in_the_way" : problem, pos.getX(), pos.getY(), pos.getZ());
                return false;
            }
        }
        return true;
    }

    private static boolean replaceable(ServerLevel level, BlockPos pos) {
        BlockState state = level.getBlockState(pos);
        return state.canBeReplaced() && !state.hasBlockEntity();
    }

    /** Takes away the track no ride needs any more. What else stands in its place is left alone. */
    private static void sweep(ServerLevel level, RideStore store, Iterable<BlockPos> gone) {
        for (BlockPos pos : gone) {
            if (store.at(pos) == null) {
                // All track is the same block.
                RideBlock.TRACK.takeUp(level, pos, Material.STEEL);
            }
        }
    }

    /** Shows each node as a joint of the track or as a loose node. */
    static void dress(ServerLevel level, Ride ride) {
        boolean linked = ride.nodes().size() > 1;
        for (TrackNode node : ride.nodes()) {
            BlockPos pos = Ride.at(node);
            if (!level.isLoaded(pos)) {
                continue;
            }
            BlockState state = level.getBlockState(pos);
            if (state.is(ModBlocks.TRACK_NODE.get()) && state.getValue(TrackNodeBlock.LINKED) != linked) {
                level.setBlock(pos, state.setValue(TrackNodeBlock.LINKED, linked), Block.UPDATE_ALL);
            }
        }
    }

    /**
     * The node block at {@code pos} is gone, however it went. On a ride with a designer that is a break like any other.
     * On a ride laid by hand the track beside it comes up with it and drops; what is left of the ride stays, in one or
     * two rows.
     */
    public static void nodeGone(ServerLevel level, BlockPos pos) {
        RideStore store = RideStore.get(level);
        Ride ride = store.at(pos);
        int index = ride == null || RideBlock.own() ? -1 : ride.indexOf(pos);
        if (index < 0) {
            return;
        }
        if (PlanWork.designed(level, ride) || BuildRun.building(ride)) {
            broke(level, store, ride, pos);
            return;
        }
        Set<BlockPos> old = new LinkedHashSet<>(store.pieces(ride));
        Set<BlockPos> posts = new LinkedHashSet<>(store.supports(ride));
        Set<BlockPos> missing = new LinkedHashSet<>(ride.broken());
        List<Support> supports = ride.works().supports();
        List<List<TrackNode>> rows = new ArrayList<>();
        for (List<TrackNode> row : TrackChain.without(ride.nodes(), ride.closed(), index)) {
            List<TrackNode> standing = standing(row, missing);
            if (!standing.isEmpty()) {
                rows.add(standing);
            }
        }
        List<Ride> left = new ArrayList<>();
        if (rows.isEmpty()) {
            if (ride.works().plan() == null) {
                store.remove(ride);
                if (!ride.show()) {
                    drop(level, pos, ModItems.carOf(ride.livery().family()), ride.carItems());
                }
            } else {
                // Its plan waits for the next designer.
                store.setTrack(ride, List.of(), false);
                store.setWorks(ride, ride.works().withSupports(List.of()));
                RideServer.changed(level, ride);
            }
        } else {
            rows.sort((a, b) -> b.size() - a.size());
            store.setTrack(ride, rows.get(0), false);
            left.add(ride);
            if (rows.size() > 1) {
                Ride second = store.add(ride.owner(), rows.get(1), false, ride.show());
                store.setLivery(second, ride.livery());
                left.add(second);
            }
        }
        for (Ride row : left) {
            store.setWorks(row, row.works().withSupports(supports.stream()
                    .filter(support -> holds(support, row.nodes(), store.pieces(row))).toList()));
        }
        List<BlockPos> gone = new ArrayList<>();
        int back = 0;
        for (BlockPos piece : old) {
            if (store.at(piece) == null) {
                gone.add(piece);
                back += missing.contains(piece) ? 0 : 1;
            }
        }
        for (Ride row : left) {
            for (BlockPos lost : missing) {
                store.setBroken(row, lost, true);
            }
            for (BlockPos piece : List.copyOf(store.pieces(row))) {
                if (old.contains(piece)) {
                    store.setBroken(row, piece, missing.contains(piece));
                } else if ((back > 0 || ride.show()) && level.isLoaded(piece) && replaceable(level, piece)) {
                    // The track settles into its new shape where there is room, with what comes up elsewhere.
                    RideBlock.TRACK.put(level, piece, material(ride));
                    store.setBroken(row, piece, false);
                    back--;
                } else {
                    store.setBroken(row, piece, true);
                }
            }
            dress(level, row);
            RideServer.changed(level, row);
        }
        sweep(level, store, gone);
        int loose = 0;
        for (BlockPos post : posts) {
            loose += store.at(post) == null && RideBlock.SUPPORT.takeUp(level, post, material(ride)) ? 1 : 0;
        }
        if (!ride.show()) {
            drop(level, pos, ModItems.trackOf(material(ride)), back);
            drop(level, pos, ModItems.supportOf(material(ride)), loose);
        }
    }

    /** A row without the nodes at its ends that were never built or are broken. */
    private static List<TrackNode> standing(List<TrackNode> row, Set<BlockPos> missing) {
        int from = 0;
        int to = row.size();
        while (from < to && missing.contains(Ride.at(row.get(from)))) {
            from++;
        }
        while (to > from && missing.contains(Ride.at(row.get(to - 1)))) {
            to--;
        }
        return row.subList(from, to);
    }

    private static void drop(ServerLevel level, BlockPos pos, Item item, int count) {
        for (int left = count; left > 0; left -= 64) {
            Block.popResource(level, pos, new ItemStack(item, Math.min(64, left)));
        }
    }

    // ---- breaking and repairing -------------------------------------------------------------------------------

    /** The piece of track or the support at {@code pos} is gone, however it went. */
    public static void pieceGone(ServerLevel level, BlockPos pos) {
        RideStore store = RideStore.get(level);
        Ride ride = store.at(pos);
        if (ride != null && !RideBlock.own() && ride.indexOf(pos) < 0) {
            broke(level, store, ride, pos);
        }
    }

    /** The ride stands still until the block at {@code pos} is there again. */
    private static void broke(ServerLevel level, RideStore store, Ride ride, BlockPos pos) {
        boolean whole = ride.broken().isEmpty();
        store.breakOff(ride, pos);
        if (whole && ride.open() && ride.works().repairs() && !ride.works().building()) {
            store.setWorks(ride, ride.works().withReopen(true));
            store.setOpen(ride, false);
        }
        RideServer.brokenChanged(level, ride);
    }

    /** A missing block of a ride. */
    private record Break(Ride ride, BlockPos pos) { }

    /** The nearest break to {@code at} within reach, of one ride and one that {@code part} mends where they are given. */
    private static @Nullable Break nearest(ServerLevel level, BlockPos at, @Nullable Ride only, @Nullable ItemStack part) {
        RideStore store = RideStore.get(level);
        Break best = null;
        double close = REPAIR_REACH * REPAIR_REACH + 0.01;
        for (Ride ride : store.rides()) {
            if (only != null && ride != only) {
                continue;
            }
            RideBlock kind = part == null ? null : RideBlock.of(part, material(ride));
            if (part != null && kind == null) {
                continue;
            }
            for (BlockPos pos : ride.broken()) {
                double d = pos.distSqr(at);
                if (d < close && (kind == null || RideBlock.of(store, ride, pos) == kind)) {
                    close = d;
                    best = new Break(ride, pos);
                }
            }
        }
        return best;
    }

    /** Whether something keeps {@code player} from mending {@code found}; tells them what. */
    private static boolean kept(ServerLevel level, Break found, ServerPlayer player) {
        BlockPos pos = found.pos;
        RideBlock kind = RideBlock.of(RideStore.get(level), found.ride, pos);
        if (kind != null && !kind.fits(level, pos, material(found.ride))) {
            say(player, "in_the_way", pos.getX(), pos.getY(), pos.getZ());
            return true;
        }
        if (!ClaimChecks.mayInteract(player, level, pos)) {
            say(player, "protected");
            return true;
        }
        return false;
    }

    /**
     * Track, a Track Node or a support used near a break: mends the nearest that lacks just that, one item
     * each. Whether it was for that.
     */
    public static boolean repair(ServerLevel level, BlockPos at, ServerPlayer player, ItemStack stack) {
        Break found = nearest(level, at, null, stack);
        if (found == null) {
            return false;
        }
        if (kept(level, found, player)) {
            return true;
        }
        mend(level, found.ride, found.pos);
        CoasterMilestones.record(level.getServer(), player.getUUID(), CoasterMilestones.FIRST_REPAIR);
        if (!player.hasInfiniteMaterials()) {
            stack.shrink(1);
        }
        told(found.ride, player);
        return true;
    }

    /** Neroland Core's Field Repair Kit used on a block of a ride: mends its nearest break, whatever is missing there. */
    public static FieldRepairable.Result fieldRepair(ServerLevel level, BlockPos at, ServerPlayer player) {
        Ride ride = RideStore.get(level).at(at);
        // A kit mends; it does not build a ride that was never there.
        Break found = ride == null || BuildRun.building(ride) ? null : nearest(level, at, ride, null);
        if (found == null) {
            return FieldRepairable.Result.NOT_NEEDED;
        }
        if (kept(level, found, player)) {
            return FieldRepairable.Result.REFUSED;
        }
        mend(level, ride, found.pos);
        CoasterMilestones.record(level.getServer(), player.getUUID(), CoasterMilestones.FIRST_REPAIR);
        told(ride, player);
        return FieldRepairable.Result.REPAIRED;
    }

    private static void told(Ride ride, ServerPlayer player) {
        int left = ride.broken().size();
        if (left == 0) {
            say(player, "repaired");
        } else {
            say(player, "repairs_left", left);
        }
    }

    private static void mend(ServerLevel level, Ride ride, BlockPos pos) {
        RideStore store = RideStore.get(level);
        RideBlock kind = RideBlock.of(store, ride, pos);
        if (kind != null) {
            kind.put(level, pos, material(ride));
        }
        store.setBroken(ride, pos, false);
        level.playSound(null, pos, SoundEvents.ANVIL_USE, SoundSource.BLOCKS, 0.4F, 1.6F);
        RideServer.brokenChanged(level, ride);
    }

    // ---- cars -------------------------------------------------------------------------------------------------

    /**
     * Puts one more car on every train of the ride whose station is at {@code pos}, for one item each. The first car says
     * what kind of coaster the ride is.
     */
    public static boolean addCar(ServerLevel level, BlockPos pos, Family family, ServerPlayer player) {
        Ride ride = RideStore.get(level).at(pos);
        if (ride == null) {
            ride = RidePower.rideNear(level, pos);
        }
        if (ride == null) {
            say(player, "no_station_here");
            return false;
        }
        if (refused(player, level, ride)) {
            return false;
        }
        RideRun run = RideServer.run(level, ride);
        RideTrack track = run == null ? null : run.track();
        if (!ride.closed() || track == null || track.longest() == 0) {
            say(player, ride.closed() || ride.flat() != null ? "no_station_here" : "no_circuit");
            return false;
        }
        if (family.material() != material(ride) || ride.cars() > 0 && family != ride.livery().family()) {
            say(player, ride.cars() > 0 ? "other_car" : "wrong_car");
            return false;
        }
        String unfit = unfit(ride, track.path(), family);
        if (unfit != null) {
            say(player, unfit);
            return false;
        }
        int most = Math.min(track.longest(), Math.min(family.mostCars(), NeroCoastersConfig.mostCars()));
        if (ride.cars() >= most) {
            say(player, "station_full", most);
            return false;
        }
        if (!pay(player, ModItems.carOf(family), ride.trains())) {
            say(player, "need_cars", ride.trains());
            return false;
        }
        RideStore.get(level).setLivery(ride, ride.livery().with(family));
        RideStore.get(level).setCars(ride, ride.cars() + 1);
        RideServer.changed(level, ride);
        say(player, "car_added", ride.cars(), most);
        level.playSound(null, pos, SoundEvents.ANVIL_LAND, SoundSource.BLOCKS, 0.4F, 1.3F);
        return true;
    }

    /** Why cars of {@code family} cannot run on the track of {@code ride}, though it is of their material; null when they can. */
    private static @Nullable String unfit(Ride ride, TrackPath path, Family family) {
        if (family == ride.livery().family()) {
            return null;
        }
        if (ride.works().supports().stream().anyMatch(support -> support.reaches() != family.hangs())) {
            return "car_posts";
        }
        double low = Double.MAX_VALUE;
        double high = -Double.MAX_VALUE;
        for (int i = 0; i < path.size(); i++) {
            if (path.upOf(i).y() < PlanReport.OVER && !family.limits().inverts()) {
                return "car_not_over";
            }
            low = Math.min(low, path.localOf(i).y());
            high = Math.max(high, path.localOf(i).y());
        }
        return high - low > family.limits().tallest() + 1 ? "car_too_tall" : null;
    }

    /** Takes the last car off every train and gives them back. */
    public static boolean removeCar(ServerLevel level, Ride ride, ServerPlayer player) {
        if (ride.cars() == 0 || refused(player, level, ride)) {
            return false;
        }
        int trains = ride.trains();
        RideStore.get(level).setCars(ride, ride.cars() - 1);
        if (ride.cars() == 0) {
            RideStore.get(level).setTrains(ride, 1);
        }
        RideServer.changed(level, ride);
        if (!ride.show()) {
            giveBack(player, ModItems.carOf(ride.livery().family()), trains);
        }
        return true;
    }

    /** Puts one more train on a ride. It takes as many car items as the others have cars. */
    public static boolean addTrain(ServerLevel level, Ride ride, ServerPlayer player) {
        if (refused(player, level, ride)) {
            return false;
        }
        RideRun run = RideServer.run(level, ride);
        RideTrack track = run == null ? null : run.track();
        if (track == null || ride.cars() == 0) {
            say(player, "no_trains");
            return false;
        }
        int most = Math.min(track.mostTrains(), NeroCoastersConfig.mostTrains());
        if (ride.trains() >= most) {
            say(player, "trains_full", most);
            return false;
        }
        if (!pay(player, ModItems.carOf(ride.livery().family()), ride.cars())) {
            say(player, "need_cars", ride.cars());
            return false;
        }
        RideStore.get(level).setTrains(ride, ride.trains() + 1);
        RideServer.changed(level, ride);
        say(player, "train_added", ride.trains(), most);
        return true;
    }

    /** Takes one train off a ride and gives its cars back. The last one stays. */
    public static boolean removeTrain(ServerLevel level, Ride ride, ServerPlayer player) {
        if (refused(player, level, ride)) {
            return false;
        }
        if (ride.trains() <= 1) {
            say(player, "last_train");
            return false;
        }
        RideRun run = RideServer.run(level, ride);
        if (run != null && run.riders() > 0) {
            say(player, "riders");
            return false;
        }
        RideStore.get(level).setTrains(ride, ride.trains() - 1);
        RideServer.changed(level, ride);
        if (!ride.show()) {
            giveBack(player, ModItems.carOf(ride.livery().family()), ride.cars());
        }
        say(player, "train_removed", ride.trains());
        return true;
    }

    /** Sends the next empty train that comes to a transfer track off the ride, or calls that off. */
    public static boolean store(ServerLevel level, Ride ride, ServerPlayer player) {
        Traffic traffic = traffic(level, ride, player);
        if (traffic == null) {
            return false;
        }
        boolean waited = traffic.storing();
        if (!RideServer.run(level, ride).store()) {
            boolean sled = traffic.movers().stream().anyMatch(moving -> moving.mover().kind() == Section.TRANSFER);
            say(player, !sled ? "no_transfer" : traffic.trains().size() < 2 ? "last_train" : "transfer_full");
            return false;
        }
        say(player, waited ? "store_off" : "store_on");
        return true;
    }

    /** Puts a train that stands on a transfer track back on the ride. */
    public static boolean bringBack(ServerLevel level, Ride ride, ServerPlayer player) {
        Traffic traffic = traffic(level, ride, player);
        if (traffic == null) {
            return false;
        }
        if (traffic.away().isEmpty()) {
            say(player, "none_stored");
            return false;
        }
        if (!RideServer.run(level, ride).bringBack()) {
            say(player, "transfer_busy");
            return false;
        }
        say(player, "brought_back");
        return true;
    }

    /** The running trains of a ride for somebody who may run it; tells them when there are none. */
    private static @Nullable Traffic traffic(ServerLevel level, Ride ride, ServerPlayer player) {
        if (!mayRun(player, ride)) {
            say(player, "not_yours");
            return null;
        }
        if (BuildRun.building(ride)) {
            say(player, "building");
            return null;
        }
        RideRun run = RideServer.run(level, ride);
        Traffic traffic = run == null ? null : run.traffic();
        if (traffic == null) {
            say(player, "no_trains");
        }
        return traffic;
    }

    /** The track has room for {@code most} trains only: the cars of the others drop at the designer or the station. */
    static void fewerTrains(ServerLevel level, Ride ride, int most) {
        int over = ride.trains() - Math.max(1, most);
        BlockPos at = ride.works().designer() != null ? ride.works().designer().above()
                : ride.nodes().stream().filter(node -> node.section() == Section.STATION).map(Ride::at).findFirst()
                        .orElse(null);
        if (over <= 0 || at == null || !level.isLoaded(at)) {
            return;
        }
        RideStore.get(level).setTrains(ride, ride.trains() - over);
        if (!ride.show()) {
            drop(level, at, ModItems.carOf(ride.livery().family()), over * ride.cars());
        }
    }

    /** Paints what stands, for free. Only paint: another family is another ride. */
    public static boolean paint(ServerLevel level, Ride ride, Livery livery, ServerPlayer player) {
        if (livery.equals(ride.livery()) || livery.family() != ride.livery().family()) {
            return false;
        }
        if (!mayEdit(player, ride)) {
            say(player, "not_yours");
            return false;
        }
        RideStore store = RideStore.get(level);
        store.setLivery(ride, livery);
        RidePlan plan = ride.works().plan();
        if (plan != null) {
            // What is planned for the ride keeps its new paint.
            store.setWorks(ride, ride.works().withPlan(plan.withLivery(livery.with(plan.livery().family()))));
        }
        RideServer.painted(level, ride);
        return true;
    }

    // ---- what it costs ----------------------------------------------------------------------------------------

    /** Takes {@code count} of {@code track} from the player, or gives {@code -count} back. False when there is not enough. */
    private static boolean pay(ServerPlayer player, Item track, int count) {
        if (player.hasInfiniteMaterials() || count == 0) {
            return true;
        }
        if (count < 0) {
            giveBack(player, track, -count);
            return true;
        }
        if (player.getInventory().countItem(track) < count) {
            return false;
        }
        take(player, track, count);
        return true;
    }

    /** Takes up to {@code count} of an item from the player's inventory. How many there were. */
    static int take(ServerPlayer player, Item item, int count) {
        Inventory inventory = player.getInventory();
        int left = count;
        for (int slot = 0; slot < inventory.getContainerSize() && left > 0; slot++) {
            ItemStack stack = inventory.getItem(slot);
            if (stack.is(item)) {
                int taken = Math.min(left, stack.getCount());
                stack.shrink(taken);
                left -= taken;
            }
        }
        inventory.setChanged();
        return count - left;
    }

    static void giveBack(ServerPlayer player, Item item, int count) {
        for (int left = count; left > 0; left -= 64) {
            give(player, new ItemStack(item, Math.min(64, left)));
        }
    }

    static void give(Player player, ItemStack stack) {
        if (player.hasInfiniteMaterials()) {
            return;
        }
        //? if >=26.3 {
        player.getInventory().placeItemBackInInventory(stack, net.minecraft.util.Prediction.SERVER_ONLY);
        //?} else {
        /*player.getInventory().placeItemBackInInventory(stack);
        *///?}
    }

    /** What a piece of track at {@code pos} drops: the ride's own kind of track; nothing on a show ride, which was free. */
    public static ItemStack trackAt(ServerLevel level, BlockPos pos) {
        Ride ride = RideStore.get(level).at(pos);
        return ride == null ? new ItemStack(ModItems.trackOf(Material.STEEL))
                : ride.show() ? ItemStack.EMPTY : new ItemStack(ModItems.trackOf(material(ride)));
    }

    // ---- for the gallery --------------------------------------------------------------------------------------

    /** A finished steel show ride. */
    public static Ride buildShow(ServerLevel level, List<TrackNode> nodes, int cars) {
        return buildShow(level, nodes, cars, Livery.PLAIN);
    }

    /** Builds a finished show ride: free, ownerless and without need of power. Places nothing over other blocks. */
    public static Ride buildShow(ServerLevel level, List<TrackNode> nodes, int cars, Livery livery) {
        return buildShow(level, nodes, cars, livery, 1);
    }

    /** The same with several trains. */
    public static Ride buildShow(ServerLevel level, List<TrackNode> nodes, int cars, Livery livery, int trains) {
        RideStore store = RideStore.get(level);
        for (TrackNode node : nodes) {
            level.setBlock(Ride.at(node), ModBlocks.TRACK_NODE.get().defaultBlockState()
                    .setValue(TrackNodeBlock.LINKED, true), Block.UPDATE_ALL);
        }
        Ride ride = store.add(null, nodes, true, true);
        store.setLivery(ride, livery);
        for (BlockPos pos : List.copyOf(store.pieces(ride))) {
            if (level.getBlockState(pos).canBeReplaced()) {
                RideBlock.TRACK.put(level, pos, material(ride));
            } else {
                store.setBroken(ride, pos, true);
            }
        }
        prop(level, store, ride, cars);
        store.setCars(ride, cars);
        store.setTrains(ride, trains);
        store.setDispatch(ride, Dispatch.NON_STOP);
        return ride;
    }

    /** Puts supports under a show ride where they fit. */
    private static void prop(ServerLevel level, RideStore store, Ride ride, int cars) {
        TrackPath path = PlanReport.of(RidePlan.of(ride.nodes(), true, cars, ride.livery()),
                WorldGravity.at(level, Ride.at(ride.nodes().get(0)))).path();
        if (path == null) {
            return;
        }
        List<Support> supports = Supports.under(path, ride.livery().family(), cell -> store.at(Ride.pos(cell)) != null,
                new PlanWork.Ground(level, store, ride, material(ride), null, pos -> { }));
        store.setWorks(ride, ride.works().withSupports(supports));
        for (BlockPos pos : List.copyOf(store.supports(ride))) {
            if (RideBlock.SUPPORT.fits(level, pos, material(ride))) {
                RideBlock.SUPPORT.put(level, pos, material(ride));
            } else {
                store.setBroken(ride, pos, true);
            }
        }
    }

    /** Puts a Ride Designer beside a show ride, facing {@code front}. */
    public static void showDesigner(ServerLevel level, Ride ride, BlockPos pos, Direction front) {
        level.setBlock(pos, ModBlocks.RIDE_DESIGNER.get().defaultBlockState()
                .setValue(RideDesignerBlock.FACING, front), Block.UPDATE_ALL);
        RideStore.get(level).setWorks(ride, ride.works().withDesigner(pos.immutable()));
        if (level.getBlockEntity(pos) instanceof RideDesignerBlockEntity designer) {
            designer.look(level);
        }
    }

    /** A show ride that is only a plan yet, with a designer facing {@code front} and a Builder Cart ready to build it. */
    public static Ride planShow(ServerLevel level, RidePlan plan, BlockPos designer, Direction front) {
        RideStore store = RideStore.get(level);
        Ride ride = store.add(null, List.of(), false, true);
        store.setWorks(ride, Works.NONE.withPlan(plan).withCart(true, true));
        store.setDispatch(ride, Dispatch.NON_STOP);
        showDesigner(level, ride, designer, front);
        return ride;
    }

    /** Takes a whole show ride away without dropping anything. */
    public static void removeShow(ServerLevel level, Ride ride) {
        RideStore store = RideStore.get(level);
        List<BlockPos> gone = new ArrayList<>(store.pieces(ride));
        List<BlockPos> posts = List.copyOf(store.supports(ride));
        List<TrackNode> nodes = ride.nodes();
        BlockPos designer = ride.works().designer();
        store.remove(ride);
        sweep(level, store, gone);
        posts.forEach(pos -> RideBlock.SUPPORT.takeUp(level, pos, material(ride)));
        if (designer != null && level.getBlockEntity(designer) instanceof PartsBlockEntity table) {
            table.clearContent();
            level.setBlock(designer, Blocks.AIR.defaultBlockState(), Block.UPDATE_ALL);
        }
        for (TrackNode node : nodes) {
            BlockPos pos = Ride.at(node);
            if (level.getBlockState(pos).is(ModBlocks.TRACK_NODE.get())) {
                level.setBlock(pos, Blocks.AIR.defaultBlockState(), Block.UPDATE_ALL);
            }
        }
    }
}
