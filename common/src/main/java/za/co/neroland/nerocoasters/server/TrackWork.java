package za.co.neroland.nerocoasters.server;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

import net.minecraft.core.BlockPos;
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

import za.co.neroland.nerocoasters.block.TrackNodeBlock;
import za.co.neroland.nerocoasters.block.TrackPieceBlock;
import za.co.neroland.nerocoasters.registry.ModBlocks;
import za.co.neroland.nerocoasters.registry.ModItems;
import za.co.neroland.nerocoasters.ride.Dispatch;
import za.co.neroland.nerocoasters.ride.Ride;
import za.co.neroland.nerocoasters.ride.RideStore;
import za.co.neroland.nerocoasters.ride.RideTrack;
import za.co.neroland.nerocoasters.track.Section;
import za.co.neroland.nerocoasters.track.TrackChain;
import za.co.neroland.nerocoasters.track.TrackNode;
import za.co.neroland.nerocoasters.track.TrackPath;
import za.co.neroland.nerocoasters.track.TrackShape;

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

    /** Whether {@code player} may change {@code ride}: its owner, an operator, or anybody when it belongs to nobody. */
    public static boolean mayEdit(ServerPlayer player, Ride ride) {
        return ride.owner() == null || ride.owner().equals(player.getUUID())
                || player.level().getServer().getPlayerList().isOp(player.nameAndId());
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
        return false;
    }

    /** A line on the action bar. */
    public static void say(ServerPlayer player, String key, Object... args) {
        player.sendOverlayMessage(Component.translatable("nerocoasters.track." + key, args));
    }

    // ---- nodes ------------------------------------------------------------------------------------------------

    /** A player placed a Track Node: a ride of one node, theirs. */
    public static void placed(ServerLevel level, BlockPos pos, @Nullable ServerPlayer player) {
        RideStore store = RideStore.get(level);
        if (store.at(pos) == null) {
            store.add(player == null ? null : player.getUUID(), List.of(TrackNode.free(Ride.cell(pos).middle(), Section.TRACK)),
                    false, false);
        }
    }

    /** The ride of the node block at {@code pos}. A node the store has no word of (from a structure, say) joins it now. */
    public static Ride rideOf(ServerLevel level, BlockPos pos) {
        RideStore store = RideStore.get(level);
        Ride ride = store.at(pos);
        if (ride == null || ride.indexOf(pos) < 0) {
            ride = store.add(null, List.of(TrackNode.free(Ride.cell(pos).middle(), Section.TRACK)), false, false);
        }
        return ride;
    }

    /** The Track Wrench on a node: the first picks it up, the second lays track from the first to here. */
    public static void wrench(ServerLevel level, BlockPos pos, ServerPlayer player) {
        Ride ride = rideOf(level, pos);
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
        if (refused(player, level, first) || refused(player, level, second)) {
            return;
        }
        if (!a.closerThan(b, LONGEST_STRETCH)) {
            say(player, "too_far", LONGEST_STRETCH);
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
        return !refused(player, level, ride) && lay(level, ride, null, ride.with(index, node), ride.closed(), player);
    }

    /** Turns the ride round, so trains run the other way. */
    public static boolean reverse(ServerLevel level, Ride ride, ServerPlayer player) {
        return !refused(player, level, ride)
                && lay(level, ride, null, TrackChain.reversed(ride.nodes(), ride.closed()), ride.closed(), player);
    }

    /**
     * Gives {@code ride} (and {@code other}, which ends) the track through {@code nodes}: checks every new block, takes
     * the Steel Track, then changes the store and the world.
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
        Set<BlockPos> missing = new LinkedHashSet<>(ride.broken());
        if (other != null) {
            old.addAll(store.pieces(other));
            missing.addAll(other.broken());
        }
        Set<BlockPos> next = RideStore.piecesOf(nodes, closed);
        List<BlockPos> fresh = new ArrayList<>();
        for (BlockPos pos : next) {
            if (old.contains(pos)) {
                continue;
            }
            String problem = problem(level, store, pos, player);
            if (problem != null) {
                say(player, problem, pos.getX(), pos.getY(), pos.getZ());
                return false;
            }
            fresh.add(pos);
        }
        List<BlockPos> gone = new ArrayList<>();
        int back = 0;
        for (BlockPos pos : old) {
            if (!next.contains(pos)) {
                gone.add(pos);
                back += missing.contains(pos) ? 0 : 1;
            }
        }
        if (!pay(player, fresh.size() - back)) {
            say(player, "need_track", fresh.size() - back);
            return false;
        }
        if (other != null) {
            store.remove(other);
        }
        store.setTrack(ride, nodes, closed);
        missing.retainAll(next);
        missing.forEach(pos -> store.setBroken(ride, pos, true));
        sweep(level, store, gone);
        for (BlockPos pos : fresh) {
            level.setBlock(pos, piece(level, pos), Block.UPDATE_ALL);
        }
        dress(level, ride);
        RideServer.changed(level, ride);
        return true;
    }

    /** Why a piece of track cannot go to {@code pos}; null when it can. */
    private static @Nullable String problem(ServerLevel level, RideStore store, BlockPos pos, ServerPlayer player) {
        if (!level.isLoaded(pos)) {
            return "far_away";
        }
        if (!level.isInWorldBounds(pos)) {
            return "out_of_world";
        }
        BlockState state = level.getBlockState(pos);
        if (store.at(pos) != null || !state.canBeReplaced() || state.hasBlockEntity()) {
            return "in_the_way";
        }
        return ClaimChecks.mayInteract(player, level, pos) ? null : "protected";
    }

    private static BlockState piece(ServerLevel level, BlockPos pos) {
        return TrackPieceBlock.at(level, pos);
    }

    /** Takes away the track blocks no ride needs any more. */
    private static void sweep(ServerLevel level, RideStore store, Iterable<BlockPos> gone) {
        for (BlockPos pos : gone) {
            if (store.at(pos) == null && level.getBlockState(pos).is(ModBlocks.TRACK_PIECE.get())) {
                level.setBlock(pos, level.getFluidState(pos).createLegacyBlock(), Block.UPDATE_ALL);
            }
        }
    }

    /** Shows each node as a joint of the track or as a loose node. */
    private static void dress(ServerLevel level, Ride ride) {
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
     * The node block at {@code pos} is gone, however it went. The track beside it comes up with it and drops as Steel
     * Track; what is left of the ride stays, in one or two rows.
     */
    public static void nodeGone(ServerLevel level, BlockPos pos) {
        RideStore store = RideStore.get(level);
        Ride ride = store.at(pos);
        int index = ride == null ? -1 : ride.indexOf(pos);
        if (index < 0) {
            return;
        }
        Set<BlockPos> old = new LinkedHashSet<>(store.pieces(ride));
        Set<BlockPos> missing = new LinkedHashSet<>(ride.broken());
        List<List<TrackNode>> rows = TrackChain.without(ride.nodes(), ride.closed(), index);
        List<Ride> left = new ArrayList<>();
        if (rows.isEmpty()) {
            store.remove(ride);
        } else {
            rows.sort((a, b) -> b.size() - a.size());
            store.setTrack(ride, rows.get(0), false);
            left.add(ride);
            if (rows.size() > 1) {
                left.add(store.add(ride.owner(), rows.get(1), false, ride.show()));
            }
        }
        int back = 0;
        for (Ride row : left) {
            for (BlockPos piece : List.copyOf(store.pieces(row))) {
                if (old.contains(piece)) {
                    store.setBroken(row, piece, missing.contains(piece));
                } else if (level.isLoaded(piece) && level.getBlockState(piece).canBeReplaced()
                        && !level.getBlockState(piece).hasBlockEntity()) {
                    // The track settles into its new shape where there is room.
                    level.setBlock(piece, piece(level, piece), Block.UPDATE_ALL);
                    back--;
                } else {
                    store.setBroken(row, piece, true);
                }
            }
            dress(level, row);
            RideServer.changed(level, row);
        }
        List<BlockPos> gone = new ArrayList<>();
        for (BlockPos piece : old) {
            if (store.at(piece) == null) {
                gone.add(piece);
                back += missing.contains(piece) ? 0 : 1;
            }
        }
        sweep(level, store, gone);
        if (!ride.show()) {
            drop(level, pos, back);
        }
    }

    private static void drop(ServerLevel level, BlockPos pos, int count) {
        for (int left = count; left > 0; left -= 64) {
            Block.popResource(level, pos, new ItemStack(ModItems.STEEL_TRACK.get(), Math.min(64, left)));
        }
    }

    // ---- breaking and repairing -------------------------------------------------------------------------------

    /** The piece of track at {@code pos} is gone, however it went. The ride stands still until it is repaired. */
    public static void pieceGone(ServerLevel level, BlockPos pos) {
        RideStore store = RideStore.get(level);
        Ride ride = store.at(pos);
        if (ride != null && store.pieces(ride).contains(pos)) {
            store.setBroken(ride, pos, true);
            RideServer.brokenChanged(level, ride);
        }
    }

    /** Steel Track used near a break: mends the nearest missing pieces, one item each. Whether it was for that. */
    public static boolean repair(ServerLevel level, BlockPos at, ServerPlayer player, ItemStack stack) {
        RideStore store = RideStore.get(level);
        Ride best = null;
        BlockPos nearest = null;
        double close = REPAIR_REACH * REPAIR_REACH + 0.01;
        for (Ride ride : store.rides()) {
            for (BlockPos pos : ride.broken()) {
                double d = pos.distSqr(at);
                if (d < close) {
                    close = d;
                    best = ride;
                    nearest = pos;
                }
            }
        }
        if (best == null) {
            return false;
        }
        if (!level.getBlockState(nearest).canBeReplaced()) {
            say(player, "in_the_way", nearest.getX(), nearest.getY(), nearest.getZ());
            return true;
        }
        if (!ClaimChecks.mayInteract(player, level, nearest)) {
            say(player, "protected");
            return true;
        }
        mend(level, best, nearest);
        if (!player.hasInfiniteMaterials()) {
            stack.shrink(1);
        }
        int left = best.broken().size();
        if (left == 0) {
            say(player, "repaired");
        } else {
            say(player, "repairs_left", left);
        }
        return true;
    }

    private static void mend(ServerLevel level, Ride ride, BlockPos pos) {
        level.setBlock(pos, piece(level, pos), Block.UPDATE_ALL);
        RideStore.get(level).setBroken(ride, pos, false);
        level.playSound(null, pos, SoundEvents.ANVIL_USE, SoundSource.BLOCKS, 0.4F, 1.6F);
        RideServer.brokenChanged(level, ride);
    }

    // ---- cars -------------------------------------------------------------------------------------------------

    /** Puts one more car on the train of the ride whose station is at {@code pos}. Whether the item was used. */
    public static boolean addCar(ServerLevel level, BlockPos pos, ServerPlayer player) {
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
            say(player, ride.closed() ? "no_station_here" : "no_circuit");
            return false;
        }
        if (ride.cars() >= track.longest()) {
            say(player, "station_full", track.longest());
            return false;
        }
        RideStore.get(level).setCars(ride, ride.cars() + 1);
        RideServer.changed(level, ride);
        say(player, "car_added", ride.cars(), track.longest());
        level.playSound(null, pos, SoundEvents.ANVIL_LAND, SoundSource.BLOCKS, 0.4F, 1.3F);
        return true;
    }

    /** Takes the last car off and gives it back. */
    public static boolean removeCar(ServerLevel level, Ride ride, ServerPlayer player) {
        if (ride.cars() == 0 || refused(player, level, ride)) {
            return false;
        }
        RideStore.get(level).setCars(ride, ride.cars() - 1);
        RideServer.changed(level, ride);
        give(player, new ItemStack(ModItems.STEEL_CAR.get()));
        return true;
    }

    // ---- what it costs ----------------------------------------------------------------------------------------

    /** Takes {@code count} Steel Track from the player, or gives {@code -count} back. False when there is not enough. */
    private static boolean pay(ServerPlayer player, int count) {
        if (player.hasInfiniteMaterials() || count == 0) {
            return true;
        }
        Item track = ModItems.STEEL_TRACK.get();
        Inventory inventory = player.getInventory();
        if (count < 0) {
            for (int left = -count; left > 0; left -= 64) {
                give(player, new ItemStack(track, Math.min(64, left)));
            }
            return true;
        }
        if (inventory.countItem(track) < count) {
            return false;
        }
        int left = count;
        for (int slot = 0; slot < inventory.getContainerSize() && left > 0; slot++) {
            ItemStack stack = inventory.getItem(slot);
            if (stack.is(track)) {
                int taken = Math.min(left, stack.getCount());
                stack.shrink(taken);
                left -= taken;
            }
        }
        inventory.setChanged();
        return true;
    }

    private static void give(Player player, ItemStack stack) {
        if (player.hasInfiniteMaterials()) {
            return;
        }
        //? if >=26.3 {
        player.getInventory().placeItemBackInInventory(stack, net.minecraft.util.Prediction.SERVER_ONLY);
        //?} else {
        /*player.getInventory().placeItemBackInInventory(stack);
        *///?}
    }

    // ---- for the gallery --------------------------------------------------------------------------------------

    /** Builds a finished show ride: free, ownerless and without need of power. Places nothing over other blocks. */
    public static Ride buildShow(ServerLevel level, List<TrackNode> nodes, int cars) {
        RideStore store = RideStore.get(level);
        for (TrackNode node : nodes) {
            level.setBlock(Ride.at(node), ModBlocks.TRACK_NODE.get().defaultBlockState()
                    .setValue(TrackNodeBlock.LINKED, true), Block.UPDATE_ALL);
        }
        Ride ride = store.add(null, nodes, true, true);
        for (BlockPos pos : List.copyOf(store.pieces(ride))) {
            if (level.getBlockState(pos).canBeReplaced()) {
                level.setBlock(pos, piece(level, pos), Block.UPDATE_ALL);
            } else {
                store.setBroken(ride, pos, true);
            }
        }
        store.setCars(ride, cars);
        store.setDispatch(ride, Dispatch.NON_STOP);
        return ride;
    }

    /** Takes a whole ride away without dropping anything. */
    public static void removeShow(ServerLevel level, Ride ride) {
        RideStore store = RideStore.get(level);
        List<BlockPos> gone = new ArrayList<>(store.pieces(ride));
        List<TrackNode> nodes = ride.nodes();
        store.remove(ride);
        sweep(level, store, gone);
        for (TrackNode node : nodes) {
            BlockPos pos = Ride.at(node);
            if (level.getBlockState(pos).is(ModBlocks.TRACK_NODE.get())) {
                level.setBlock(pos, Blocks.AIR.defaultBlockState(), Block.UPDATE_ALL);
            }
        }
    }
}
