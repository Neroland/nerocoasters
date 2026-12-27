package za.co.neroland.nerocoasters.ride;

/**
 * What somebody at a station, or in a seat there, needs to know to get on and away. Only they are told.
 *
 * @param state   what can be done now
 * @param price   what a seat still costs them; 0 when nothing
 * @param seconds how long that takes, for the states that say how long
 * @param status  what is wrong, for {@link State#TROUBLE}
 * @param seated  whether they sit in it already
 * @param flat    whether it is a flat ride
 * @param runs    whether they are one of those who run the ride, and can do something about it
 */
public record Guide(State state, int price, int seconds, RideStatus status, boolean seated,
        boolean flat, boolean runs) {

    /** The order is sent: only ever append. */
    public enum State {
        /** Nothing to say. */
        NONE,
        /** There is a free seat. */
        GET_ON,
        /** Every seat of the train that is in is taken. */
        FULL,
        /** The train is out and comes back. */
        BACK,
        /** It leaves by itself. */
        LEAVES,
        /** It leaves when every seat is taken. */
        LEAVES_FULL,
        /** It leaves when somebody sends it. */
        LEAVES_SENT,
        /** The ride does not run now. */
        TROUBLE;

        private static final State[] ALL = values();

        public static State byNumber(int number) {
            return number >= 0 && number < ALL.length ? ALL[number] : NONE;
        }
    }

    public static final Guide NONE = new Guide(State.NONE, 0, 0, RideStatus.BOARDING, false, false, false);

    /** Ticks between the first rider sitting down and the train leaving; fewer once every seat is taken. */
    public static final int WAIT = 200;
    public static final int WAIT_FULL = 60;

    /**
     * What a rider waits for in a station whose ride is open.
     *
     * @param waited how many ticks there has been a reason to leave
     * @param full   whether every seat is taken
     * @param every  the seconds between two trains on a timer
     */
    public static Guide leaves(Dispatch when, int waited, boolean full, int every, boolean flat,
            boolean runs) {
        State state = when == Dispatch.BY_HAND ? State.LEAVES_SENT
                : when == Dispatch.WHEN_FULL && !full ? State.LEAVES_FULL : State.LEAVES;
        int ticks = when == Dispatch.TIMER ? every * 20 : full ? WAIT_FULL : WAIT;
        return new Guide(state, 0, state == State.LEAVES ? seconds(ticks - waited) : 0, RideStatus.BOARDING, true, flat,
                runs);
    }

    /** The name of what is wrong. Its explanation has the same key with ".hint" after it. */
    public static String key(RideStatus status, boolean flat) {
        return (flat ? "nerocoasters.flat.status." : "nerocoasters.status.") + status.id();
    }

    /** Whole seconds, rounded up, never less than none. */
    public static int seconds(double ticks) {
        return (int) Math.ceil(Math.max(0, ticks) / 20);
    }
}
