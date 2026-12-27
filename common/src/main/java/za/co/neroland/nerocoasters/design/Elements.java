package za.co.neroland.nerocoasters.design;

import org.jspecify.annotations.Nullable;

import za.co.neroland.nerocoasters.track.Vec;

/** Turns the cards of a Ride Designer into nodes. Plain Java. */
public final class Elements {

    private Elements() {
    }

    /** A plan of only a station, {@code length} blocks long, that starts at {@code at} and runs towards {@code yaw}. */
    public static RidePlan station(Vec at, float yaw, int length, int cars) {
        throw new UnsupportedOperationException();
    }

    /**
     * {@code plan} with {@code part} behind its last node; null when it does not fit there (the plan is closed, or a
     * station would not be level). {@link Part#FINISH} lays the way back to the first node and closes the plan.
     *
     * @param left which way a part that can go either way goes
     */
    public static @Nullable RidePlan add(RidePlan plan, Part part, int size, boolean left) {
        throw new UnsupportedOperationException();
    }

    /** {@code plan} without its last part, or opened again when it is closed; null when only the station is left. */
    public static @Nullable RidePlan removeLast(RidePlan plan) {
        throw new UnsupportedOperationException();
    }

    /** The smallest, the usual and the biggest size of a card, in blocks: a height, a radius or a length. */
    public static int[] sizes(Part part) {
        throw new UnsupportedOperationException();
    }

    /** The size at which a train that arrives at {@code speed} blocks a second is pressed into its seats just right. */
    public static int fitting(Part part, double speed, double gravity) {
        throw new UnsupportedOperationException();
    }
}
