package za.co.neroland.nerocoasters.music;

/**
 * Follows a clock that somebody else keeps and says which of its ticks have to be played now, so that nothing is played
 * twice or left out when the clock is set by a few ticks. Plain Java.
 */
public final class Beat {

    /** A clock that is off by more than this is another one. */
    private static final int FAR = 10;

    private long last = Long.MIN_VALUE;

    /** The first tick to play up to {@code now}, both included; more than {@code now} when there is none. */
    public long first(long now) {
        long from = last + 1;
        if (last == Long.MIN_VALUE || Math.abs(now - last) > FAR) {
            // Just begun: from the first tick. Come by later: from here.
            from = now <= FAR / 2 ? 0 : now;
        }
        if (from <= now) {
            last = now;
        }
        return from;
    }

    /** Silence: whatever comes next begins anew. */
    public void rest() {
        last = Long.MIN_VALUE;
    }
}
