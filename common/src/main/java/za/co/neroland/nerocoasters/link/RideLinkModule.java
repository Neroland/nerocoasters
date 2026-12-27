package za.co.neroland.nerocoasters.link;

import java.util.List;
import java.util.UUID;

import org.jetbrains.annotations.Nullable;

import za.co.neroland.nerolandcore.link.LinkModuleInfo;
import za.co.neroland.nerolandcore.link.NeroLinkRegistry;

import za.co.neroland.nerocoasters.NeroCoastersCommon;
import za.co.neroland.nerocoasters.platform.Services;
import za.co.neroland.nerocoasters.telemetry.NeroCoastersTelemetry;

/**
 * NeroCoasters in the companion app, through Neroland Core's link API; the contract is {@code USING-NEROLINK.md}. A
 * player gets the rides they own or operate, can open and close them, and hears when one of their own breaks down, is
 * repaired or is built. No place, no other player and no guest is ever sent, and nothing is stored.
 *
 * <p>Raise {@link #SCHEMA_VERSION} whenever a section changes its shape.
 */
public final class RideLinkModule {

    public static final String MODULE_ID = NeroCoastersCommon.MOD_ID;
    public static final int SCHEMA_VERSION = 1;

    public static final String SECTION_RIDES = "rides";
    public static final List<String> SECTIONS = List.of(SECTION_RIDES);

    public static final String ACTION_OPEN = "open";
    public static final String ACTION_CLOSE = "close";
    public static final List<String> ACTIONS = List.of(ACTION_OPEN, ACTION_CLOSE);

    /** A ride's handle: which ride an action is for, and the one ride a section should answer about. */
    public static final String PARAM_RIDE = "ride";

    public static final String TOPIC_BROKEN = "ride_broken";
    public static final String TOPIC_REPAIRED = "ride_repaired";
    public static final String TOPIC_BUILT = "ride_built";

    private static volatile @Nullable RideLinkActions actions;

    private RideLinkModule() {
    }

    /** Common init step 7, the last one. Never throws. */
    public static void init() {
        try {
            RideLinkSource source = new ServerRideLinkSource();
            RideLinkActions handler = new RideLinkActions(source, System::currentTimeMillis);
            LinkModuleInfo info = new LinkModuleInfo(MODULE_ID, Services.PLATFORM.getModVersion(), SCHEMA_VERSION,
                    SECTIONS, ACTIONS);
            NeroLinkRegistry.registerSnapshotProvider(new RideLinkSnapshots(source), info);
            NeroLinkRegistry.registerActionHandler(handler, info);
            actions = handler;
        } catch (RuntimeException | LinkageError e) {
            NeroCoastersCommon.LOGGER.warn("[NeroCoasters] The companion app will not see rides ({}). Rides are not affected.",
                    e.getClass().getSimpleName());
            NeroCoastersTelemetry.captureHandledException(e, "link-module", "register");
        }
    }

    public static void forget(UUID player) {
        RideLinkActions handler = actions;
        if (handler != null) {
            handler.forget(player);
        }
    }

    public static void clear() {
        RideLinkActions handler = actions;
        if (handler != null) {
            handler.clear();
        }
    }
}
