package za.co.neroland.nerocoasters.park;

import java.util.List;
import java.util.UUID;

import net.minecraft.server.MinecraftServer;

import za.co.neroland.nerocoasters.link.RideLinkEvents;
import za.co.neroland.nerocoasters.link.RideLinkModule;
import za.co.neroland.nerocoasters.map.NeroCoastersMapLayers;
import za.co.neroland.nerocoasters.telemetry.NeroCoastersTelemetry;

/**
 * Shows the rides to map mods and to the companion app through Neroland Core. Nothing here is saved, and nothing that
 * goes wrong here reaches a ride.
 */
public final class RideIntegrations {

    /** How often the watch looks, in ticks. */
    private static final int LOOK_EVERY = 20;

    private static final RideWatch WATCH = new RideWatch();

    private RideIntegrations() {
    }

    /** Common init step 5. */
    public static void init() {
        NeroCoastersMapLayers.register();
    }

    public static void started(MinecraftServer server) {
        ServerRides.started(server);
        WATCH.reset();
    }

    public static void tick(MinecraftServer server) {
        if (server.getTickCount() % LOOK_EVERY == 0) {
            try {
                look(ServerRides.states(server), new RideLinkEvents(server));
            } catch (RuntimeException | LinkageError e) {
                NeroCoastersTelemetry.captureHandledException(e, "integrations", "tick");
            }
        }
    }

    static void look(List<RideWatch.State> rides, RideWatch.News news) {
        WATCH.look(rides, news);
    }

    public static void stopping() {
        WATCH.reset();
        RideLinkModule.clear();
        ServerRides.stopped();
    }

    /** Forgets what it remembers of {@code player}. */
    public static void forget(UUID player) {
        WATCH.forget(player);
        RideLinkModule.forget(player);
    }

    /** Whether it remembers anything of {@code player}. */
    public static boolean mentions(UUID player) {
        return WATCH.mentions(player);
    }
}
