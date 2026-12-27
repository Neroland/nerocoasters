package za.co.neroland.nerocoasters.track;

/** What a stretch of track does to a train. The order is saved in worlds and sent to clients: only ever append. */
public enum Section {

    /** Plain track: the train coasts. */
    TRACK("track", false),
    /** Where trains stop for riders. Always straight. */
    STATION("station", true),
    /** A chain lift: pulls the train along and never lets it roll back. Always straight. */
    LIFT("lift", true),
    /** Brakes: slow the train to a crawl, and hold it when there is no power. */
    BRAKE("brake", false);

    private static final Section[] ALL = values();

    private final String id;
    private final boolean straight;

    Section(String id, boolean straight) {
        this.id = id;
        this.straight = straight;
    }

    public String id() {
        return id;
    }

    /** Whether the track through this section runs straight from node to node. */
    public boolean straight() {
        return straight;
    }

    /** Whether this section drives or holds a train, so it needs power and catches a train when the power fails. */
    public boolean powered() {
        return this != TRACK;
    }

    public Section next() {
        return ALL[(ordinal() + 1) % ALL.length];
    }

    /** The section with this number; plain track for a number this version does not know. */
    public static Section byNumber(int number) {
        return number >= 0 && number < ALL.length ? ALL[number] : TRACK;
    }
}
