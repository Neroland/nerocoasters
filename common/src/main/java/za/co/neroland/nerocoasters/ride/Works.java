package za.co.neroland.nerocoasters.ride;

import java.util.List;
import java.util.Optional;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

import net.minecraft.core.BlockPos;

import org.jetbrains.annotations.Nullable;

import za.co.neroland.nerocoasters.design.Part;
import za.co.neroland.nerocoasters.design.RidePlan;
import za.co.neroland.nerocoasters.track.Support;

/**
 * What a Ride Designer adds to a ride, as it is saved: the plan being drawn, the supports that belong to the track, and
 * how it is built and kept whole. It holds no player data. Immutable.
 *
 * @param plan     the plan nobody has built yet; null when the track is as designed
 * @param supports the supports of the track as it is (built or still to be)
 * @param building whether the missing blocks are still to be built, not broken
 * @param free     whether the build takes no materials: a creative player started it
 * @param designer the Ride Designer that works on this ride; null without one
 * @param cart     whether a Builder Cart is docked at the ride
 * @param repairs  whether the cart repairs breaks by itself
 * @param reopen   whether the ride was open before it broke, and opens again after a test lap
 */
public record Works(@Nullable RidePlan plan, List<Support> supports, boolean building, boolean free,
        @Nullable BlockPos designer, boolean cart, boolean repairs, boolean reopen) {

    /** A ride no designer has touched. */
    public static final Works NONE = new Works(null, List.of(), false, false, null, false, false, false);

    private static final Codec<RidePlan> PLAN = RecordCodecBuilder.create(i -> i.group(
            Ride.NODE.listOf().fieldOf("nodes").forGetter(RidePlan::nodes),
            Codec.BOOL.optionalFieldOf("closed", false).forGetter(RidePlan::closed),
            Codec.INT.xmap(Part::byNumber, Part::ordinal).listOf().optionalFieldOf("parts", List.of())
                    .forGetter(RidePlan::parts),
            Codec.INT.optionalFieldOf("cars", RidePlan.FEWEST_CARS).forGetter(RidePlan::cars),
            Codec.BOOL.optionalFieldOf("supports", true).forGetter(RidePlan::supports),
            Ride.LIVERY.optionalFieldOf("livery", Livery.PLAIN).forGetter(RidePlan::livery),
            Codec.INT.optionalFieldOf("trains", 1).forGetter(RidePlan::trains))
            .apply(i, RidePlan::new));

    private static final Codec<Support> SUPPORT = RecordCodecBuilder.create(i -> i.group(
            Codec.DOUBLE.fieldOf("x").forGetter(Support::x),
            Codec.DOUBLE.fieldOf("z").forGetter(Support::z),
            Codec.INT.fieldOf("bottom").forGetter(Support::bottom),
            Codec.DOUBLE.fieldOf("top").forGetter(Support::top),
            Codec.DOUBLE.optionalFieldOf("to_x").forGetter(s -> s.reaches() ? Optional.of(s.toX()) : Optional.empty()),
            Codec.DOUBLE.optionalFieldOf("to_z").forGetter(s -> s.reaches() ? Optional.of(s.toZ()) : Optional.empty()))
            .apply(i, (x, z, bottom, top, toX, toZ) -> new Support(x, z, bottom, top, toX.orElse(x), toZ.orElse(z))));

    public static final Codec<Works> CODEC = RecordCodecBuilder.create(i -> i.group(
            PLAN.optionalFieldOf("plan").forGetter(w -> Optional.ofNullable(w.plan)),
            SUPPORT.listOf().optionalFieldOf("supports", List.of()).forGetter(Works::supports),
            Codec.BOOL.optionalFieldOf("building", false).forGetter(Works::building),
            Codec.BOOL.optionalFieldOf("free", false).forGetter(Works::free),
            BlockPos.CODEC.optionalFieldOf("designer").forGetter(w -> Optional.ofNullable(w.designer)),
            Codec.BOOL.optionalFieldOf("cart", false).forGetter(Works::cart),
            Codec.BOOL.optionalFieldOf("repairs", false).forGetter(Works::repairs),
            Codec.BOOL.optionalFieldOf("reopen", false).forGetter(Works::reopen))
            .apply(i, (plan, supports, building, free, designer, cart, repairs, reopen) -> new Works(plan.orElse(null), supports,
                    building, free, designer.orElse(null), cart, repairs, reopen)));

    public Works {
        supports = List.copyOf(supports);
    }

    public Works withPlan(@Nullable RidePlan next) {
        return new Works(next, supports, building, free, designer, cart, repairs, reopen);
    }

    public Works withSupports(List<Support> next) {
        return new Works(plan, next, building, free, designer, cart, repairs, reopen);
    }

    public Works withBuilding(boolean now, boolean forFree) {
        return new Works(plan, supports, now, forFree, designer, cart, repairs, reopen);
    }

    public Works withDesigner(@Nullable BlockPos next) {
        return new Works(plan, supports, building, free, next, cart, repairs, reopen);
    }

    public Works withCart(boolean docked, boolean repairing) {
        return new Works(plan, supports, building, free, designer, docked, repairing, reopen);
    }

    public Works withReopen(boolean later) {
        return new Works(plan, supports, building, free, designer, cart, repairs, later);
    }
}
