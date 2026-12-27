package za.co.neroland.nerocoasters.client;

/**
 * How bright a light or a flame is drawn, whatever its redstone does: it never changes more than three times a second,
 * and with reduced effects it changes slowly and stays dim. Plain Java.
 */
final class Steady {

    /** Ticks between two changes: more than a third of a second. */
    static final int HOLD = 7;
    static final int HOLD_REDUCED = 40;
    /** The brightest with reduced effects. */
    static final float DIM = 0.35F;
    private static final float FAST = 0.5F;
    private static final float SLOW = 0.04F;

    private boolean on;
    private int since = HOLD_REDUCED;
    private float before;
    private float level;

    /** One tick; {@code lit} is what the block says. */
    void tick(boolean lit, boolean reduced) {
        since = Math.min(HOLD_REDUCED, since + 1);
        if (lit != on && since >= (reduced ? HOLD_REDUCED : HOLD)) {
            on = lit;
            since = 0;
        }
        before = level;
        float to = !on ? 0 : reduced ? DIM : 1;
        float step = reduced ? SLOW : FAST;
        level += Math.max(-step, Math.min(step, to - level));
    }

    boolean on() {
        return on;
    }

    /** 0 for dark to 1 for full. */
    float level(float partial) {
        return before + (level - before) * partial;
    }
}
