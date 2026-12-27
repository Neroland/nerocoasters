package za.co.neroland.nerocoasters.compat.nerospace;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;

import za.co.neroland.nerocoasters.NeroCoastersCommon;
import za.co.neroland.nerocoasters.platform.Services;
import za.co.neroland.nerocoasters.server.WorldGravity;

/**
 * Nerospace, when it is installed: the gravity of its worlds. Every call is guarded, so a missing or changed Nerospace
 * only leaves every world with Earth's gravity.
 */
public final class NerospaceCompat {

    private static final String MOD_ID = "nerospace";

    private NerospaceCompat() {
    }

    /** Common init step 5. */
    public static void init() {
        if (!Services.PLATFORM.isModLoaded(MOD_ID)) {
            return;
        }
        try {
            NerospaceBridge.probe();
            WorldGravity.use(NerospaceCompat::gravity);
        } catch (RuntimeException | LinkageError failure) {
            failed(failure);
        }
    }

    private static double gravity(ServerLevel level, BlockPos pos) {
        try {
            return NerospaceBridge.gravity(level, pos);
        } catch (RuntimeException | LinkageError failure) {
            failed(failure);
            return 1;
        }
    }

    /** Off until the game starts again. */
    private static void failed(Throwable failure) {
        WorldGravity.use(null);
        NeroCoastersCommon.LOGGER.warn("Nerospace support is off: its API could not be used ({})",
                failure.getClass().getSimpleName());
    }
}
