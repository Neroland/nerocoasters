package za.co.neroland.nerocoasters.server;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

import net.minecraft.core.BlockPos;

class WorldGravityTest {

    @AfterEach
    void clear() {
        WorldGravity.use(null);
    }

    @Test
    void nobodyKnowingMeansEarth() {
        assertEquals(1, WorldGravity.at(null, BlockPos.ZERO));
    }

    @Test
    void whatAWorldSaysIsKeptInReason() {
        for (double[] pair : new double[][] {{0.4, 0.4}, {0, WorldGravity.LEAST}, {-1, WorldGravity.LEAST},
                {50, WorldGravity.MOST}, {Double.NaN, 1}, {Double.POSITIVE_INFINITY, 1}}) {
            WorldGravity.use((level, pos) -> pair[0]);
            assertEquals(pair[1], WorldGravity.at(null, BlockPos.ZERO));
        }
    }
}
