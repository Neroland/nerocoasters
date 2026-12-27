package za.co.neroland.nerocoasters.park;

import java.util.ArrayList;
import java.util.List;

import net.minecraft.core.BlockPos;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;

import org.jetbrains.annotations.Nullable;

import za.co.neroland.nerocoasters.physics.Rating;
import za.co.neroland.nerocoasters.ride.Ride;
import za.co.neroland.nerocoasters.ride.RideStatus;
import za.co.neroland.nerocoasters.ride.RideStore;
import za.co.neroland.nerocoasters.server.BuildRun;
import za.co.neroland.nerocoasters.server.RidePower;
import za.co.neroland.nerocoasters.server.RideRun;
import za.co.neroland.nerocoasters.server.RideServer;
import za.co.neroland.nerocoasters.server.Tickets;

/** Reads the rides of the running server for the map and the companion app. Server thread only; loads no chunk. */
public final class ServerRides {

    /** Waiting times are told in steps of this many seconds. */
    private static final int WAIT_STEP = 5;

    private static volatile @Nullable MinecraftServer server;

    private ServerRides() {
    }

    /** The running server, or null. */
    public static @Nullable MinecraftServer server() {
        return server;
    }

    static void started(MinecraftServer now) {
        server = now;
        RideHandles.rotate();
    }

    static void stopped() {
        server = null;
    }

    /** Every ride of every world of {@code on}. */
    public static List<RideView> views(@Nullable MinecraftServer on) {
        List<RideView> out = new ArrayList<>();
        if (on != null) {
            for (ServerLevel level : on.getAllLevels()) {
                out.addAll(views(level));
            }
        }
        return out;
    }

    /** Every ride of {@code level}. */
    public static List<RideView> views(ServerLevel level) {
        String dimension = level.dimension().identifier().toString();
        List<RideView> out = new ArrayList<>();
        for (Ride ride : RideStore.get(level).rides()) {
            out.add(view(dimension, ride, RideServer.run(level, ride)));
        }
        return out;
    }

    static RideView view(String dimension, Ride ride, @Nullable RideRun run) {
        boolean building = BuildRun.building(ride);
        BlockPos at = RidePower.home(ride);
        if (at == null && !ride.nodes().isEmpty()) {
            at = Ride.at(ride.nodes().get(0));
        }
        return new RideView(dimension, ride.id(), ride.owner(), ride.park().operators(), ride.name(),
                ride.livery().family(), ride.flat() == null ? null : ride.flat().kind(), status(ride, run), ride.open(),
                run != null ? run.rating() : ride.flat() != null ? ride.flat().kind().rating(ride.flat().size()) : Rating.NONE,
                Tickets.price(ride), run == null ? 0 : run.wait(WAIT_STEP), ride.dispatch(), ride.trains(), ride.cars(),
                ride.park().runs(), ride.park().guests(), ride.park().takings(), run == null ? -1 : run.energy(),
                ride.broken().size(), building, at == null ? null : Ride.cell(at));
    }

    private static @Nullable RideStatus status(Ride ride, @Nullable RideRun run) {
        if (run != null) {
            return run.signStatus();
        }
        if (!ride.broken().isEmpty()) {
            return BuildRun.building(ride) ? RideStatus.BUILDING : RideStatus.BROKEN;
        }
        return ride.open() ? null : RideStatus.CLOSED;
    }

    static List<RideWatch.State> states(MinecraftServer on) {
        List<RideWatch.State> out = new ArrayList<>();
        for (ServerLevel level : on.getAllLevels()) {
            String dimension = level.dimension().identifier().toString();
            for (Ride ride : RideStore.get(level).rides()) {
                out.add(new RideWatch.State(dimension, ride.id(), ride.owner(), ride.broken().size(), BuildRun.building(ride)));
            }
        }
        return out;
    }

    /** The world with this id, or null. */
    public static @Nullable ServerLevel level(@Nullable MinecraftServer on, String dimension) {
        if (on != null) {
            for (ServerLevel level : on.getAllLevels()) {
                if (level.dimension().identifier().toString().equals(dimension)) {
                    return level;
                }
            }
        }
        return null;
    }
}
