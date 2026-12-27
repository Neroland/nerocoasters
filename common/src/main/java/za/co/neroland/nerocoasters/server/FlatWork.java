package za.co.neroland.nerocoasters.server;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;

import org.jetbrains.annotations.Nullable;

import za.co.neroland.nerolandcore.protection.ClaimChecks;

import za.co.neroland.nerocoasters.block.FlatBaseBlock;
import za.co.neroland.nerocoasters.block.PartsBlockEntity;
import za.co.neroland.nerocoasters.flat.Flat;
import za.co.neroland.nerocoasters.flat.FlatKind;
import za.co.neroland.nerocoasters.registry.ModBlocks;
import za.co.neroland.nerocoasters.registry.ModItems;
import za.co.neroland.nerocoasters.ride.Material;
import za.co.neroland.nerocoasters.ride.Ride;
import za.co.neroland.nerocoasters.ride.RideStore;

/** What players do to flat rides: placing the base, picking a size, and taking all of it away again. */
public final class FlatWork {

    private FlatWork() {
    }

    /** A base was put down. Its ride starts at the smallest size, when there is room for that behind it. */
    public static void placed(ServerLevel level, BlockPos pos, @Nullable ServerPlayer player) {
        if (!(level.getBlockState(pos).getBlock() instanceof FlatBaseBlock base)
                || RideStore.get(level).designedAt(pos) != null) {
            return;
        }
        Flat flat = new Flat(base.kind(), 0, Ride.cell(pos), front(level.getBlockState(pos)));
        if (!room(level, flat, null, player)) {
            return;
        }
        RideStore.get(level).add(player == null ? null : player.getUUID(), flat, false);
        look(level, pos);
    }

    /** Before the base at {@code pos} is opened: one that had no room when it was placed tries again. */
    public static void standsFor(ServerLevel level, BlockPos pos, ServerPlayer viewer) {
        if (RideStore.get(level).designedAt(pos) == null) {
            placed(level, pos, viewer);
        }
    }

    /** Gives {@code ride} another size. What the new frame has no use for goes back into the base. */
    public static boolean size(ServerLevel level, Ride ride, ServerPlayer player, int size) {
        Flat flat = ride.flat();
        if (flat == null || flat.sized(size).equals(flat)) {
            return false;
        }
        if (!TrackWork.mayEdit(player, ride)) {
            TrackWork.say(player, "not_yours");
            return false;
        }
        RideRun run = RideServer.runNow(level, ride);
        if (run.busy()) {
            TrackWork.say(player, "riders");
            return false;
        }
        Flat next = flat.sized(size);
        if (!room(level, next, ride, player)) {
            return false;
        }
        RideStore store = RideStore.get(level);
        Set<BlockPos> stood = new HashSet<>(store.supports(ride));
        stood.removeAll(ride.broken());
        store.setFlat(ride, next);
        stood.removeAll(store.supports(ride));
        takeUp(level, ride, stood);
        RideServer.changed(level, ride);
        return true;
    }

    /** The base at {@code pos} is gone, and the ride with it. Its frame comes down into a heap where the base was. */
    public static void baseGone(ServerLevel level, BlockPos pos) {
        RideStore store = RideStore.get(level);
        Ride ride = store.designedAt(pos);
        if (ride == null || ride.flat() == null) {
            return;
        }
        BuildRun.release(level, ride);
        Set<BlockPos> stood = new HashSet<>(store.supports(ride));
        stood.removeAll(ride.broken());
        store.remove(ride);
        takeUp(level, ride, stood);
    }

    private static void takeUp(ServerLevel level, Ride ride, Set<BlockPos> blocks) {
        Material material = TrackWork.material(ride);
        int count = 0;
        for (BlockPos pos : blocks) {
            if (RideBlock.SUPPORT.takeUp(level, pos, material)) {
                count++;
            }
        }
        if (count > 0 && !ride.show() && ride.works().designer() != null) {
            Stock.give(level, ride.works().designer(), ModItems.supportOf(material), count);
        }
    }

    // ---- room for it ------------------------------------------------------------------------------------------

    /** Whether {@code flat} fits where it is. The player is told what is in the way. */
    private static boolean room(ServerLevel level, Flat flat, @Nullable Ride own, @Nullable ServerPlayer player) {
        RideStore store = RideStore.get(level);
        Material material = Flat.FAMILY.material();
        Set<BlockPos> frame = RideStore.at(flat.frame());
        for (BlockPos pos : frame) {
            Ride there = store.at(pos);
            if (there != own && there != null || store.passed(pos, own)
                    || there == null && !fits(level, pos, material)) {
                return refuse(player, "in_the_way", pos);
            }
        }
        BlockPos base = Ride.pos(flat.base());
        Set<Long> columns = new HashSet<>();
        for (BlockPos pos : RideStore.at(flat.swept())) {
            if (level.isOutsideBuildHeight(pos)) {
                return refuse(player, "too_high", pos);
            }
            if (columns.add((long) pos.getX() << 32 | pos.getZ() & 0xFFFFFFFFL)) {
                if (!level.getWorldBorder().isWithinBounds(pos)) {
                    return refuse(player, "past_border", pos);
                }
                if (!level.isLoaded(pos)) {
                    return refuse(player, "not_loaded", pos);
                }
                if (player != null && !ClaimChecks.mayInteract(player, level, pos)) {
                    return refuse(player, "protected", pos);
                }
            }
            Ride there = store.at(pos);
            if (pos.equals(base) || there != null && there == own) {
                continue;
            }
            if (there != null || store.passed(pos, own) || !frame.contains(pos) && !clear(level, pos)) {
                return refuse(player, "in_the_way", pos);
            }
        }
        return true;
    }

    private static boolean fits(ServerLevel level, BlockPos pos, Material material) {
        return !level.isOutsideBuildHeight(pos) && level.isLoaded(pos)
                && RideBlock.SUPPORT.fits(level, pos, material);
    }

    private static boolean clear(ServerLevel level, BlockPos pos) {
        BlockState state = level.getBlockState(pos);
        return state.isAir() || state.getCollisionShape(level, pos).isEmpty();
    }

    private static boolean refuse(@Nullable ServerPlayer player, String key, BlockPos pos) {
        if (player != null) {
            TrackWork.say(player, key, pos.getX(), pos.getY(), pos.getZ());
        }
        return false;
    }

    private static int front(BlockState state) {
        return state.getValue(FlatBaseBlock.FACING).get2DDataValue();
    }

    private static void look(ServerLevel level, BlockPos pos) {
        if (level.getBlockEntity(pos) instanceof PartsBlockEntity base) {
            base.look(level);
        }
    }

    // ---- show rides -------------------------------------------------------------------------------------------

    /** A flat ride that stands at once and runs by itself, for the gallery and the demo world. */
    public static Ride show(ServerLevel level, FlatKind kind, int size, BlockPos pos, Direction front) {
        RideStore store = RideStore.get(level);
        Ride ride = store.add(null, new Flat(kind, size, Ride.cell(pos), front.get2DDataValue()), true);
        level.setBlock(pos, ModBlocks.flatBase(kind).get().defaultBlockState().setValue(FlatBaseBlock.FACING, front),
                Block.UPDATE_ALL);
        Material material = TrackWork.material(ride);
        for (BlockPos post : List.copyOf(ride.broken())) {
            RideBlock.SUPPORT.put(level, post, material);
            store.setBroken(ride, post, false);
        }
        store.setWorks(ride, ride.works().withBuilding(false, false));
        look(level, pos);
        RideServer.changed(level, ride);
        return ride;
    }
}
