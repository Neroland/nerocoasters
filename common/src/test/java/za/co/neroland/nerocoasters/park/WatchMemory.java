package za.co.neroland.nerocoasters.park;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/** Puts owners into the watch over the rides, for the tests of other packages. */
public final class WatchMemory {

    private WatchMemory() {
    }

    public static void remember(UUID... owners) {
        List<RideWatch.State> rides = new ArrayList<>();
        for (UUID owner : owners) {
            rides.add(new RideWatch.State(Rides.WORLD, rides.size() + 1, owner, 1, false));
        }
        RideIntegrations.look(rides, new RideWatch.News() {
            @Override
            public void brokeDown(UUID owner, RideWatch.State ride) {
            }

            @Override
            public void repaired(UUID owner, RideWatch.State ride) {
            }

            @Override
            public void built(UUID owner, RideWatch.State ride) {
            }

            @Override
            public void allWell(UUID owner) {
            }
        });
    }
}
