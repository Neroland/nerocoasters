package za.co.neroland.nerocoasters.ride;

/** When a train leaves the station. The order is saved: only ever append. */
public enum Dispatch {

    /** Only when somebody sends it, from the Control Desk or with a redstone signal. */
    BY_HAND("by_hand"),
    /** A short while after the first rider sits down. */
    WITH_RIDERS("with_riders"),
    /** Round and round, with or without riders. */
    NON_STOP("non_stop"),
    /** Every so many seconds, with or without riders. */
    TIMER("timer"),
    /** Once every seat is taken. */
    WHEN_FULL("when_full");

    private static final Dispatch[] ALL = values();

    private final String id;

    Dispatch(String id) {
        this.id = id;
    }

    public String id() {
        return id;
    }

    public Dispatch next() {
        return ALL[(ordinal() + 1) % ALL.length];
    }

    public static Dispatch byNumber(int number) {
        return number >= 0 && number < ALL.length ? ALL[number] : WITH_RIDERS;
    }
}
