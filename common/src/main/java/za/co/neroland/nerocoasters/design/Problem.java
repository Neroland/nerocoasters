package za.co.neroland.nerocoasters.design;

/** What is wrong with a plan. The order is sent to clients: only ever append. Ordered in the list by {@link #weight}. */
public enum Problem {

    NONE("none", 0),
    /** The track is not closed yet. */
    OPEN("open", 5),
    NO_STATION("no_station", 6),
    /** The train stops here; the value is not used. */
    STALLS("stalls", 9),
    /** Pressed too hard into the seat: a warning, the value is the force. */
    TOO_HEAVY("too_heavy", 3),
    /** Lifted too hard out of the seat: a warning. */
    TOO_LIGHT("too_light", 2),
    /** Pushed too hard to a side: a warning. */
    TOO_SIDEWAYS("too_sideways", 1),
    /** Something stands in the way. */
    BLOCKED("blocked", 8),
    /** The track runs into itself. */
    CROSSES("crosses", 8),
    TOO_LONG("too_long", 10),
    OUT_OF_WORLD("out_of_world", 10),
    /** Land the builder may not build on. */
    PROTECTED("protected", 10),
    /** The train is longer than the station. */
    STATION_TOO_SHORT("station_too_short", 7),
    /** Part of the land is not loaded, so nobody knows yet what is there: a warning. */
    NOT_LOADED("not_loaded", 4),
    /** The train of this family cannot go upside down. */
    NO_INVERSIONS("no_inversions", 8),
    /** Taller than track of this family may be; the value is the tallest it may be. */
    TOO_TALL("too_tall", 8),
    /** Riders beside or under the track would brush the ground or blocks: a warning. */
    NO_ROOM("no_room", 4);

    private static final Problem[] ALL = values();

    private final String id;
    private final int weight;

    Problem(String id, int weight) {
        this.id = id;
        this.weight = weight;
    }

    /** Its lang key is {@code nerocoasters.problem.<id>}. */
    public String id() {
        return id;
    }

    /** The heavier one is told first. */
    public int weight() {
        return weight;
    }

    /** Whether nothing can be built until it is put right; the others are warnings, or only keep the ride closed. */
    public boolean stopsBuilding() {
        return weight >= 8 && this != STALLS;
    }

    public static Problem byNumber(int number) {
        return number >= 0 && number < ALL.length ? ALL[number] : NONE;
    }
}
