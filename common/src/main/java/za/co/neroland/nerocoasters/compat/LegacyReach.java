package za.co.neroland.nerocoasters.compat;

// Before 1.20.5 a player has no canInteractWithBlock(pos, buffer). On those lines the build points every such call at
// this class (see the renames in stonecutter.gradle.kts), so the 1.20.5 rule holds everywhere: survival reach 4.5
// blocks (creative 5) plus a buffer, from the eyes to the nearest point of the block. Compiled only below 1.20.5.
//? if <1.20.5 {
/*import net.minecraft.core.BlockPos;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.AABB;

public final class LegacyReach {

    private LegacyReach() {
    }

    public static boolean canInteractWithBlock(Player player, BlockPos pos, double buffer) {
        double range = (player.isCreative() ? 5.0 : 4.5) + buffer;
        return new AABB(pos).distanceToSqr(player.getEyePosition()) < Mth.square(range);
    }
}
*///?}
