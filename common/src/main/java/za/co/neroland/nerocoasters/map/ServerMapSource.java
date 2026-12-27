package za.co.neroland.nerocoasters.map;

import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;

import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;

import org.jetbrains.annotations.Nullable;

import za.co.neroland.nerocoasters.park.RideView;
import za.co.neroland.nerocoasters.park.ServerRides;
import za.co.neroland.nerocoasters.ride.Ride;
import za.co.neroland.nerocoasters.ride.RideStore;
import za.co.neroland.nerocoasters.server.RideRun;
import za.co.neroland.nerocoasters.server.RideServer;
import za.co.neroland.nerocoasters.track.TrackPath;
import za.co.neroland.nerocoasters.track.Vec;

/** The rides of the running server. A track is thinned once and kept until it changes. */
final class ServerMapSource implements NeroCoastersMapSource {

    private final Map<TrackPath, List<int[]>> lines = new WeakHashMap<>();

    @Override
    public List<RideView> rides(@Nullable MinecraftServer server, String dimension) {
        ServerLevel level = ServerRides.level(server, dimension);
        return level == null ? List.of() : ServerRides.views(level);
    }

    @Override
    public List<int[]> track(@Nullable MinecraftServer server, RideView view) {
        ServerLevel level = ServerRides.level(server, view.dimension());
        Ride ride = level == null ? null : RideStore.get(level).ride(view.id());
        if (ride == null || ride.nodes().isEmpty()) {
            return List.of();
        }
        RideRun run = RideServer.run(level, ride);
        return run == null || run.track() == null ? TrackLine.of(ride.nodes(), ride.closed())
                : lines.computeIfAbsent(run.track().path(), TrackLine::of);
    }

    @Override
    public int @Nullable [] ground(@Nullable MinecraftServer server, RideView view) {
        ServerLevel level = ServerRides.level(server, view.dimension());
        Ride ride = level == null ? null : RideStore.get(level).ride(view.id());
        if (ride == null || ride.flat() == null) {
            return null;
        }
        Vec[] box = ride.flat().box();
        return new int[] {(int) Math.floor(box[0].x()), (int) Math.floor(box[0].z()),
            (int) Math.ceil(box[1].x()) - 1, (int) Math.ceil(box[1].z()) - 1};
    }
}
