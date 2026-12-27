package za.co.neroland.nerocoasters.ride;

/** What a Builder Cart is doing. The order is sent to clients: only ever append. */
public enum CartState {

    /** No cart at this ride. */
    NONE,
    /** Parked at the station. */
    DOCKED,
    /** Laying a new ride. */
    BUILDING,
    /** On its way to a break, or mending it. */
    REPAIRING,
    /** Driving back to the station. */
    RETURNING,
    /** Standing still for want of materials, or because something is in the way. */
    WAITING;

    private static final CartState[] ALL = values();

    public static CartState byNumber(int number) {
        return number >= 0 && number < ALL.length ? ALL[number] : NONE;
    }
}
