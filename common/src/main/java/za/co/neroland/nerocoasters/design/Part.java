package za.co.neroland.nerocoasters.design;

/**
 * What a stretch of a plan is, and the cards a Ride Designer offers. The order is saved in worlds and sent to clients:
 * only ever append.
 */
public enum Part {

    /** Laid by hand, or plain straight track. */
    STRAIGHT("straight", false),
    STATION("station", false),
    /** Up a chain lift and level again at the top. */
    LIFT_HILL("lift_hill", false),
    /** Down, and level again at the bottom. */
    DROP("drop", false),
    /** A quarter turn. */
    TURN("turn", true),
    /** A half turn that leans past upright. */
    OVERBANK("overbank", true),
    /** An airtime hill. */
    HILL("hill", false),
    LOOP("loop", true),
    CORKSCREW("corkscrew", true),
    /** A hill with a full roll over its top. */
    ZERO_G_ROLL("zero_g_roll", true),
    /** A full roll about the rider's heart on level track. */
    HEARTLINE_ROLL("heartline_roll", true),
    /** Half a loop up, half a roll out: back the way it came, higher. */
    IMMELMANN("immelmann", true),
    /** Half a roll, half a loop down: back the way it came, lower. */
    DIVE_LOOP("dive_loop", true),
    COBRA_ROLL("cobra_roll", true),
    /** Turns downwards. */
    HELIX("helix", true),
    TOP_HAT("top_hat", false),
    BRAKES("brakes", false),
    /** The way back to the first node. */
    FINISH("finish", false);

    private static final Part[] ALL = values();

    private final String id;
    private final boolean sided;

    Part(String id, boolean sided) {
        this.id = id;
        this.sided = sided;
    }

    /** Its lang keys are {@code nerocoasters.part.<id>}. */
    public String id() {
        return id;
    }

    /** Whether it can go left or right. */
    public boolean sided() {
        return sided;
    }

    public static Part byNumber(int number) {
        return number >= 0 && number < ALL.length ? ALL[number] : STRAIGHT;
    }
}
