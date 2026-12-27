package za.co.neroland.nerocoasters.ride;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

import za.co.neroland.nerocoasters.ride.Guide.State;

class GuideTest {

    @Test
    void ridersHearWhenItStarts() {
        assertLeaves(State.LEAVES, 10, Dispatch.WITH_RIDERS, 0, false);
        assertLeaves(State.LEAVES, 3, Dispatch.WITH_RIDERS, 0, true);
        assertLeaves(State.LEAVES, 1, Dispatch.WITH_RIDERS, Guide.WAIT - 1, false);
        assertLeaves(State.LEAVES, 0, Dispatch.WITH_RIDERS, Guide.WAIT + 40, false);
        assertLeaves(State.LEAVES, 25, Dispatch.TIMER, 100, true);
        assertLeaves(State.LEAVES_SENT, 0, Dispatch.BY_HAND, 0, true);
        assertLeaves(State.LEAVES_FULL, 0, Dispatch.WHEN_FULL, 30, false);
        assertLeaves(State.LEAVES, 3, Dispatch.WHEN_FULL, 0, true);
    }

    @Test
    void anUnknownStateSaysNothing() {
        assertEquals(State.NONE, State.byNumber(-1));
        assertEquals(State.NONE, State.byNumber(State.values().length));
        assertEquals(State.TROUBLE, State.byNumber(State.TROUBLE.ordinal()));
    }

    private static void assertLeaves(State state, int seconds, Dispatch when, int waited, boolean full) {
        Guide guide = Guide.leaves(when, waited, full, 30, false, false);
        assertEquals(state, guide.state());
        assertEquals(seconds, guide.seconds());
    }
}
