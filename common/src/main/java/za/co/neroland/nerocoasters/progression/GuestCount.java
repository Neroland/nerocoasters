package za.co.neroland.nerocoasters.progression;

import java.util.List;
import java.util.stream.LongStream;

import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;

import za.co.neroland.nerocoasters.NeroCoastersCommon;
import za.co.neroland.nerocoasters.ride.Ride;
import za.co.neroland.nerocoasters.ride.RideStore;
import za.co.neroland.nerocoasters.telemetry.NeroCoastersTelemetry;
import za.co.neroland.nerolandcore.event.ThresholdEvents;

/**
 * Tells Neroland Core's threshold bus when the rides of a dimension have carried a round number of guests: channel
 * {@code nerocoasters:guests_carried}, scope the dimension's id. It is a total; it names no ride and no player.
 */
public final class GuestCount {

    public static final Identifier CHANNEL =
            Identifier.fromNamespaceAndPath(NeroCoastersCommon.MOD_ID, "guests_carried");
    static final long[] THRESHOLDS = {1, 10, 50, 100, 250, 500, 1000, 5000, 10_000};

    private GuestCount() {
    }

    /** The thresholds that lie above {@code before} and not above {@code after}. */
    static List<Long> crossed(long before, long after) {
        return LongStream.of(THRESHOLDS).filter(t -> before < t && after >= t).boxed().toList();
    }

    /** {@code guests} more left on a ride of {@code level}, and its park counts them already. */
    public static void left(ServerLevel level, int guests) {
        long now = RideStore.get(level).rides().stream().map(Ride::park).mapToLong(park -> park.guests()).sum();
        for (long threshold : crossed(now - guests, now)) {
            try {
                ThresholdEvents.fire(NeroCoastersCommon.MOD_ID, new ThresholdEvents.ThresholdCrossing(CHANNEL,
                        level.dimension().identifier().toString(), now, threshold, true));
            } catch (RuntimeException e) {
                NeroCoastersTelemetry.captureHandledException(e, "progression", "threshold");
            }
        }
    }
}
