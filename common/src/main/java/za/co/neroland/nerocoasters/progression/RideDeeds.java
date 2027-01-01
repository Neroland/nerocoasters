package za.co.neroland.nerocoasters.progression;

import java.util.List;

import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;

import za.co.neroland.nerocoasters.NeroCoastersCommon;
import za.co.neroland.nerocoasters.ride.Ride;
import za.co.neroland.nerolandcore.deed.Deeds;

/**
 * What NeroCoasters tells Neroland Core's deeds each time a player does it, so that another mod (NeroTrophies' Trophy
 * Seasons) can count it. Nothing is stored here and no player is logged. The ids are a public contract: never rename one.
 * The rides of the gallery and the demo world report nothing.
 */
public final class RideDeeds {

    /** Rode a coaster or a flat ride to its end. */
    public static final Identifier RIDE_FINISHED = id("ride_finished");
    /** Rode a coaster to its end that turned upside down on the way; reported besides {@link #RIDE_FINISHED}. */
    public static final Identifier LOOP_FINISHED = id("loop_finished");

    public static final List<Identifier> ALL = List.of(RIDE_FINISHED, LOOP_FINISHED);

    private RideDeeds() {
    }

    /** {@code player} rode {@code ride} to its end. */
    public static void finished(ServerPlayer player, Ride ride, boolean upsideDown) {
        if (ride.show()) {
            return;
        }
        Deeds.report(player, RIDE_FINISHED);
        if (upsideDown) {
            Deeds.report(player, LOOP_FINISHED);
        }
    }

    private static Identifier id(String path) {
        return Identifier.fromNamespaceAndPath(NeroCoastersCommon.MOD_ID, path);
    }
}
