package za.co.neroland.nerocoasters.ride;

/** What a ride's train is doing. The order is sent to clients: only ever append. */
public enum TrainState {

    /** There is no train: the track is no circuit, has no station, or no car was put on it. */
    NONE("none", false),
    /** In the station with the bars open. */
    BOARDING("boarding", false),
    /** Under way with the bars locked. */
    RUNNING("running", true),
    /** Held where it is because the ride has no power. */
    NO_POWER("no_power", false),
    /** Held where it is because a piece of track is broken or somebody pressed the emergency stop. */
    STOPPED("stopped", false),
    /** Come to rest where nothing drives it. */
    STALLED("stalled", false),
    /** Waiting for the track ahead, at a holding brake, or on a piece of track that moves. */
    WAITING("waiting", true),
    /** Off the ride, on a transfer track. */
    STORED("stored", true);

    private static final TrainState[] ALL = values();

    private final String id;
    private final boolean locked;

    TrainState(String id, boolean locked) {
        this.id = id;
        this.locked = locked;
    }

    public String id() {
        return id;
    }

    /** Whether the bars are down, so nobody can get in or out. */
    public boolean locked() {
        return locked;
    }

    public static TrainState byNumber(int number) {
        return number >= 0 && number < ALL.length ? ALL[number] : NONE;
    }
}
