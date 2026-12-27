package za.co.neroland.nerocoasters.ride;

/** What a ride is doing or what it still needs, for the Control Desk. The order is sent to clients: only ever append. */
public enum RideStatus {

    /** Its track is not a closed circuit yet. */
    NO_CIRCUIT("no_circuit", false),
    NO_STATION("no_station", false),
    NO_CARS("no_cars", false),
    /** Its shape is being worked out. */
    PLANNING("planning", true),
    /** A train would come to rest half way round. */
    TOO_SLOW("too_slow", false),
    BROKEN("broken", false),
    STOPPED("stopped", false),
    NO_POWER("no_power", false),
    STALLED("stalled", false),
    CLOSED("closed", true),
    BOARDING("boarding", true),
    RUNNING("running", true),
    /** A Builder Cart still has to lay some of its blocks. */
    BUILDING("building", true);

    private static final RideStatus[] ALL = values();

    private final String id;
    private final boolean well;

    RideStatus(String id, boolean well) {
        this.id = id;
        this.well = well;
    }

    public String id() {
        return id;
    }

    /** Whether nothing is wrong. */
    public boolean well() {
        return well;
    }

    public static RideStatus byNumber(int number) {
        return number >= 0 && number < ALL.length ? ALL[number] : NO_CIRCUIT;
    }
}
