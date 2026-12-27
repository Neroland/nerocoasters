package za.co.neroland.nerocoasters.flat;

/**
 * How far a flat ride is into its program, on the server and on every client. A ride that is held or runs dry slows down
 * and one that goes on speeds up, over a couple of seconds; only a fall cannot be held up. Plain Java.
 */
public final class FlatClock {

    private static final double EASE = 0.025;

    /** Seconds into the program, and how much of a second passes in a second: 0 to 1. */
    public double time;
    public double rate;

    /** Starts the program from its beginning. */
    public void start() {
        time = 0;
        rate = 1;
    }

    /** Back to the beginning, with everything at rest. */
    public void rest() {
        time = 0;
        rate = 0;
    }

    /** One game tick; {@code going} is whether anything drives it. A wheel begins again after each turn. */
    public void tick(boolean going, FlatProgram program) {
        if (program.falling(time)) {
            rate = 1;
        } else {
            rate = going ? Math.min(1, rate + EASE) : Math.max(0, rate - EASE);
        }
        double next = time + rate / 20;
        double all = program.seconds();
        time = program.flat().kind().flows() ? next >= all ? next - all : next : Math.min(all, next);
    }
}
