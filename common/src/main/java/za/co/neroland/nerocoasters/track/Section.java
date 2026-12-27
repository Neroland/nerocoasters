package za.co.neroland.nerocoasters.track;

/** What a stretch of track does to a train. The order is saved in worlds and sent to clients: only ever append. */
public enum Section {

    /** Plain track: the train coasts. */
    TRACK("track", 0, 0, 0),
    /** Where trains stop for riders. Always straight. */
    STATION("station", 0, 0, 0),
    /** A chain lift: pulls the train along and never lets it roll back. Always straight. */
    LIFT("lift", 0, 0, 0),
    /** Brakes: slow the train to a speed, a crawl unless set, and hold it when there is no power. */
    BRAKE("brake", 2, 40, 0),
    /** A cable lift: as a chain lift, but fast. */
    CABLE("cable", 6, 20, 12),
    /** A magnetic launch: throws the train forward up to its speed. */
    LAUNCH("launch", 8, 60, 24),
    /** Drive wheels: keep a slow train going at their speed. */
    BOOSTER("booster", 3, 25, 8),
    /** A block brake: lets a train through, or stops it while there is another one on the track ahead. */
    BLOCK("block", 0, 0, 0),
    /** A holding brake: stops every train at its end for some seconds. */
    PAUSE("pause", 1, 30, 3),
    /** A piece of track that sinks with the train on it, to where the track goes on that many blocks below. */
    DROP("drop", 2, 30, 6),
    /** A piece of track that turns with the train on it, by that many degrees. */
    TURNTABLE("turntable", -135, 135, 90),
    /** A piece of track on a sled that takes trains off the ride and puts them back. */
    TRANSFER("transfer", 0, 0, 0),
    /**
     * Marks a node as the end of a spur. The train runs up to it, comes back to the node before, where the track
     * switches, and goes on from there to the next node with its last car in front.
     */
    SPUR("spur", 0, 0, 0);

    /** Where the platform of a transfer track slides to, in blocks. */
    public static final int LANE = 4;
    private static final Section[] ALL = values();

    private final String id;
    private final int least;
    private final int most;
    private final int usual;

    Section(String id, int least, int most, int usual) {
        this.id = id;
        this.least = least;
        this.most = most;
        this.usual = usual;
    }

    public String id() {
        return id;
    }

    /** Whether the track through this section runs straight from node to node. */
    public boolean straight() {
        return lifts() || this == STATION || moves();
    }

    /** Whether this section drives or holds a train, so it needs power and catches a train when the power fails. */
    public boolean powered() {
        return this != TRACK && this != SPUR;
    }

    /** Whether it pulls trains up a hill. */
    public boolean lifts() {
        return this == LIFT || this == CABLE;
    }

    /** Whether a train can be made to wait here for as long as it takes. */
    public boolean stops() {
        return this == STATION || this == BLOCK || this == PAUSE || moves();
    }

    /** Whether the track itself moves here. */
    public boolean moves() {
        return this == DROP || this == TURNTABLE || this == TRANSFER;
    }

    /** Whether the track goes on somewhere else than where this section ends. */
    public boolean cuts() {
        return this == DROP || this == TURNTABLE;
    }

    /** Whether the track never leans here. */
    public boolean level() {
        return straight() || this == PAUSE;
    }

    /** Whether it has a number to set: a speed, a time, a depth or an angle. */
    public boolean adjustable() {
        return most > least;
    }

    public int least() {
        return least;
    }

    public int most() {
        return most;
    }

    /** The number it works with when a node is set to {@code value}; 0 means the usual one, or the train's own. */
    public int setting(int value) {
        return value == 0 || !adjustable() ? usual : Math.max(least, Math.min(most, value));
    }

    public Section next() {
        return ALL[(ordinal() + 1) % ALL.length];
    }

    /** The section with this number; plain track for a number this version does not know. */
    public static Section byNumber(int number) {
        return number >= 0 && number < ALL.length ? ALL[number] : TRACK;
    }
}
