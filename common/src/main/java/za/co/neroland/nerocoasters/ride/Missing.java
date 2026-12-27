package za.co.neroland.nerocoasters.ride;

import java.util.ArrayList;
import java.util.Collection;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

import net.minecraft.core.BlockPos;

/** What changed about a ride's missing blocks, so clients need not be sent all of them again for each block laid. */
public final class Missing {

    /**
     * @param laid   the blocks that were missing and stand now
     * @param broken the blocks that are missing now and stood before
     */
    public record Change(List<BlockPos> laid, List<BlockPos> broken) {

        public boolean nothing() {
            return laid.isEmpty() && broken.isEmpty();
        }
    }

    private Missing() {
    }

    public static Change between(Set<BlockPos> before, Set<BlockPos> now) {
        return new Change(before.stream().filter(pos -> !now.contains(pos)).toList(),
                now.stream().filter(pos -> !before.contains(pos)).toList());
    }

    /** The missing blocks after {@code change}. Hearing of a change twice does no harm. */
    public static List<BlockPos> after(Collection<BlockPos> before, Change change) {
        Set<BlockPos> out = new LinkedHashSet<>(before);
        change.laid.forEach(out::remove);
        out.addAll(change.broken);
        return new ArrayList<>(out);
    }
}
