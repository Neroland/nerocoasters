package za.co.neroland.nerocoasters.server;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;

/**
 * How hard a world pulls, as a share of Earth's gravity: 1 everywhere until a mod with worlds of its own says otherwise.
 * Server thread only.
 */
public final class WorldGravity {

    /** Below the least a train would hang on a hill for minutes; above the most no rider could bear a dip. */
    public static final double LEAST = 0.05;
    public static final double MOST = 3;

    /** Who knows the gravity at a place. */
    @FunctionalInterface
    public interface Source {

        double at(ServerLevel level, BlockPos pos);
    }

    private static final Source EARTH = (level, pos) -> 1;
    private static Source source = EARTH;

    private WorldGravity() {
    }

    /** Asks {@code next} from now on; null for Earth everywhere. */
    public static void use(Source next) {
        source = next == null ? EARTH : next;
    }

    public static double at(ServerLevel level, BlockPos pos) {
        return clamp(source.at(level, pos));
    }

    /** What a ride runs with where the world says {@code share}. */
    static double clamp(double share) {
        return Double.isFinite(share) ? Math.max(LEAST, Math.min(MOST, share)) : 1;
    }
}
