package za.co.neroland.nerocoasters.map;

import java.util.List;

import net.minecraft.server.MinecraftServer;

import org.jetbrains.annotations.Nullable;

import za.co.neroland.nerocoasters.park.RideView;

/** Where the map layers read the rides: the running server, or made-up ones in a test. */
public interface NeroCoastersMapSource {

    /** Every ride of a world. */
    List<RideView> rides(@Nullable MinecraftServer server, String dimension);

    /** The track of {@code ride} from above, see {@link TrackLine}; empty for a flat ride. */
    List<int[]> track(@Nullable MinecraftServer server, RideView ride);

    /** The ground a flat ride covers as lowest x and z, then highest x and z; null for a coaster. */
    int @Nullable [] ground(@Nullable MinecraftServer server, RideView ride);
}
