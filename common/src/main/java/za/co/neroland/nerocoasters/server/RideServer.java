package za.co.neroland.nerocoasters.server;

import java.util.Collection;
import java.util.IdentityHashMap;
import java.util.Iterator;
import java.util.Map;
import java.util.TreeMap;

import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;

import org.jetbrains.annotations.Nullable;

import za.co.neroland.nerocoasters.ride.Ride;
import za.co.neroland.nerocoasters.ride.RideStore;

/** Runs every ride of every dimension, once a server tick. Server thread only. */
public final class RideServer {

    private static final Map<ServerLevel, Map<Integer, RideRun>> RUNS = new IdentityHashMap<>();

    private RideServer() {
    }

    public static void tick(MinecraftServer server) {
        Tickets.tick(server.getTickCount());
        PhotoBook.tick(server.getTickCount());
        MobRiders.tick(server.getTickCount());
        for (ServerLevel level : server.getAllLevels()) {
            RideStore store = RideStore.get(level);
            Map<Integer, RideRun> runs = RUNS.computeIfAbsent(level, l -> new TreeMap<>());
            for (Iterator<RideRun> i = runs.values().iterator(); i.hasNext();) {
                RideRun run = i.next();
                if (!run.current(store)) {
                    run.end();
                    i.remove();
                }
            }
            if (level.players().isEmpty() && runs.isEmpty()) {
                continue;
            }
            for (Ride ride : store.rides()) {
                runs.computeIfAbsent(ride.id(), id -> new RideRun(level, ride)).tick();
            }
        }
        Boarding.tick(server);
    }

    /** The running side of {@code ride}; null before its first tick. */
    public static @Nullable RideRun run(ServerLevel level, @Nullable Ride ride) {
        Map<Integer, RideRun> runs = ride == null ? null : RUNS.get(level);
        RideRun run = runs == null ? null : runs.get(ride.id());
        return run != null && run.ride() == ride ? run : null;
    }

    public static @Nullable RideRun run(ServerLevel level, int id) {
        return run(level, RideStore.get(level).ride(id));
    }

    /** The running side of {@code ride}, started now when it has not had a tick yet. */
    public static RideRun runNow(ServerLevel level, Ride ride) {
        Map<Integer, RideRun> runs = RUNS.computeIfAbsent(level, l -> new TreeMap<>());
        RideRun run = runs.get(ride.id());
        if (run == null || run.ride() != ride) {
            if (run != null) {
                run.end();
            }
            run = new RideRun(level, ride);
            runs.put(ride.id(), run);
        }
        return run;
    }

    /** Every running ride of {@code level}. */
    static Collection<RideRun> runs(ServerLevel level) {
        return RUNS.getOrDefault(level, Map.of()).values();
    }

    static void changed(ServerLevel level, Ride ride) {
        RideRun run = run(level, ride);
        if (run != null) {
            run.changed();
        }
    }

    /** Only the paint changed: the train runs on. */
    static void painted(ServerLevel level, Ride ride) {
        RideRun run = run(level, ride);
        if (run != null) {
            run.painted();
        }
    }

    static void brokenChanged(ServerLevel level, Ride ride) {
        RideRun run = run(level, ride);
        if (run != null) {
            run.brokenChanged();
        }
    }

    /** Riders are set down while the world is still there. */
    public static void stop() {
        for (Map<Integer, RideRun> runs : RUNS.values()) {
            runs.values().forEach(RideRun::end);
        }
        RUNS.clear();
        RidePower.clear();
        TrackWork.clear();
        PlanWork.clear();
        Tickets.clear();
        Boarding.clear();
        PhotoBook.clear();
        MobRiders.clear();
    }
}
