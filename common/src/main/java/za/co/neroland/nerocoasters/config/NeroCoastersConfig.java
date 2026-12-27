package za.co.neroland.nerocoasters.config;

import za.co.neroland.nerolandcore.config.ConfigManager;
import za.co.neroland.nerolandcore.config.ConfigSchema;
import za.co.neroland.nerolandcore.config.ConfigValue;

import za.co.neroland.nerocoasters.NeroCoastersCommon;
import za.co.neroland.nerocoasters.ride.Park;

/**
 * NeroCoasters config schema, built on Neroland Core's config framework (file {@code config/nerocoasters.properties},
 * hot-reloadable via {@code /neroland config reload}). Registered once from {@link NeroCoastersCommon#init()},
 * before anything else; every other subsystem reads it, including telemetry's opt-out flag.
 *
 * <p><b>POPIA/GDPR:</b> {@code telemetryEnabled} is deliberately <b>not</b> server-authoritative: anonymous
 * crash reporting is a per-client opt-out that a server must never force on or off.
 */
public final class NeroCoastersConfig {

    public static final ConfigSchema SCHEMA =
            ConfigSchema.create(NeroCoastersCommon.MOD_ID, "NeroCoasters configuration.");

    private static final ConfigValue<Boolean> TELEMETRY = SCHEMA.bool(
            "telemetryEnabled", true, false,
            "send anonymous, NeroCoasters-only crash reports (Sentry, EU servers) - ON by default. Sends the "
                    + "stack trace, mod/MC/loader/OS/Java versions and your other installed mods' ids "
                    + "and versions; never your IP, username, UUID, position, world data or chat; file paths "
                    + "are scrubbed of your account name. Set false to opt out of all of it (takes effect "
                    + "on restart). See PRIVACY.md");

    private static final ConfigValue<Integer> BUILDER_SPEED = SCHEMA.intRange(
            "builderBlocksPerSecond", 4, 1, 40, true,
            "how many blocks a Builder Cart lays in a second");

    private static final ConfigValue<Integer> MOST_TRAINS = SCHEMA.intRange(
            "mostTrains", 8, 1, 8, true,
            "the most trains one ride may have");

    private static final ConfigValue<Integer> MOST_CARS = SCHEMA.intRange(
            "mostCars", 8, 1, 8, true,
            "the most cars one train may have; some kinds of coaster allow fewer");

    private static final ConfigValue<Boolean> TICKETS = SCHEMA.bool(
            "ticketsEnabled", true, true,
            "whether a ride's owner can ask credits for a seat; needs a mod that keeps credits");

    private static final ConfigValue<Integer> MAX_TICKET_PRICE = SCHEMA.intRange(
            "maxTicketPrice", 1000, 0, Park.HIGHEST_PRICE, true,
            "the most credits a seat may cost");

    private static final ConfigValue<Boolean> MOB_RIDERS = SCHEMA.bool(
            "mobRiders", true, true,
            "whether villagers and small animals can ride");

    private static final ConfigValue<Boolean> LINK_MODULE = SCHEMA.bool(
            "linkModuleEnabled", true, true,
            "whether the NeroLink companion app may show players their own rides and open and close them");

    private NeroCoastersConfig() {
    }

    /**
     * Whether anonymous NeroCoasters-only crash reporting is on (default true, opt-out). Read once at bootstrap by
     * {@code NeroCoastersTelemetry.init()}; changes take effect on restart.
     */
    public static boolean isTelemetryEnabled() {
        return TELEMETRY.get();
    }

    /** How many blocks a Builder Cart lays in a second. */
    public static int builderBlocksPerSecond() {
        return BUILDER_SPEED.get();
    }

    /** The most trains one ride may have. */
    public static int mostTrains() {
        return MOST_TRAINS.get();
    }

    /** The most cars one train may have. */
    public static int mostCars() {
        return MOST_CARS.get();
    }

    /** Whether a seat can cost anything at all. */
    public static boolean ticketsEnabled() {
        return TICKETS.get();
    }

    /** The most credits a seat may cost. */
    public static int maxTicketPrice() {
        return MAX_TICKET_PRICE.get();
    }

    /** Whether villagers and small animals can ride. */
    public static boolean mobRiders() {
        return MOB_RIDERS.get();
    }

    /** Whether the companion app sees rides at all. */
    public static boolean linkModuleEnabled() {
        return LINK_MODULE.get();
    }

    /** Registers the schema with Core's ConfigManager. Called once from common init. */
    public static void init() {
        ConfigManager.register(SCHEMA);
    }
}
