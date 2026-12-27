package za.co.neroland.nerocoasters.compat.nerospace;

import java.util.Objects;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;

import za.co.neroland.nerospace.api.NerospacePlanets;

/** The only class that names Nerospace; loaded only when it is installed. */
final class NerospaceBridge {

    private NerospaceBridge() {
    }

    /** Fails when Nerospace has not the API this was built against. */
    static void probe() {
        Objects.requireNonNull(NerospacePlanets.STATION);
    }

    /** The share of Earth's gravity at {@code pos}. */
    static double gravity(ServerLevel level, BlockPos pos) {
        return NerospacePlanets.gravityAt(level, pos);
    }
}
