package za.co.neroland.nerocoasters.link;

import java.util.UUID;

import com.google.gson.JsonObject;

import net.minecraft.server.MinecraftServer;

import za.co.neroland.nerolandcore.link.LinkAlert;
import za.co.neroland.nerolandcore.link.LinkAlerts;
import za.co.neroland.nerolandcore.link.LinkEvent;
import za.co.neroland.nerolandcore.link.NeroLinkRegistry;

import za.co.neroland.nerocoasters.config.NeroCoastersConfig;
import za.co.neroland.nerocoasters.park.RideHandles;
import za.co.neroland.nerocoasters.park.RideWatch;
import za.co.neroland.nerocoasters.telemetry.NeroCoastersTelemetry;

/**
 * Tells the owner of a ride, and nobody else, what became of it: an event with its handle and a count of blocks, and one
 * alert for as long as any ride of theirs is broken. The alert is saved by Core, so it names no ride: handles do not
 * outlive a restart, and its words may reach a lock screen.
 */
public final class RideLinkEvents implements RideWatch.News {

    static final String ALERT = "ride_broken";
    static final String ALERT_TEXT = "One of your rides is broken and stands still.";

    private final MinecraftServer server;

    public RideLinkEvents(MinecraftServer server) {
        this.server = server;
    }

    @Override
    public void brokeDown(UUID owner, RideWatch.State ride) {
        publish(owner, RideLinkModule.TOPIC_BROKEN, ride);
        if (NeroCoastersConfig.linkModuleEnabled()) {
            safely(() -> LinkAlerts.get(server).raise(server, owner, LinkAlert.raise(ALERT, RideLinkModule.MODULE_ID,
                    LinkAlert.Severity.WARN, ALERT_TEXT)));
        }
    }

    @Override
    public void repaired(UUID owner, RideWatch.State ride) {
        publish(owner, RideLinkModule.TOPIC_REPAIRED, ride);
    }

    @Override
    public void built(UUID owner, RideWatch.State ride) {
        publish(owner, RideLinkModule.TOPIC_BUILT, ride);
    }

    @Override
    public void allWell(UUID owner) {
        safely(() -> LinkAlerts.get(server).dismiss(owner, ALERT));
    }

    static JsonObject payload(RideWatch.State ride) {
        JsonObject out = new JsonObject();
        out.addProperty("ride", RideHandles.of(ride.dimension(), ride.id()));
        out.addProperty("missing_blocks", ride.missing());
        return out;
    }

    private static void publish(UUID owner, String topic, RideWatch.State ride) {
        if (NeroCoastersConfig.linkModuleEnabled()) {
            safely(() -> NeroLinkRegistry.eventBus().publish(LinkEvent.forPlayer(RideLinkModule.MODULE_ID, topic, owner,
                    payload(ride))));
        }
    }

    private static void safely(Runnable work) {
        try {
            work.run();
        } catch (RuntimeException | LinkageError e) {
            NeroCoastersTelemetry.captureHandledException(e, "link-module", "publish");
        }
    }
}
