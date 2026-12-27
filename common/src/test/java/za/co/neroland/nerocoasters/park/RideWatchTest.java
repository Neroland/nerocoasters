package za.co.neroland.nerocoasters.park;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import org.junit.jupiter.api.Test;

class RideWatchTest {

    private final List<String> heard = new ArrayList<>();
    private final RideWatch watch = new RideWatch();
    private final RideWatch.News news = new RideWatch.News() {
        @Override
        public void brokeDown(UUID owner, RideWatch.State ride) {
            assertEquals(Rides.OWNER, owner);
            heard.add("broke " + ride.id());
        }

        @Override
        public void repaired(UUID owner, RideWatch.State ride) {
            heard.add("repaired " + ride.id());
        }

        @Override
        public void built(UUID owner, RideWatch.State ride) {
            heard.add("built " + ride.id());
        }

        @Override
        public void allWell(UUID owner) {
            assertEquals(Rides.OWNER, owner);
            heard.add("well");
        }
    };

    private static RideWatch.State ride(int id, int missing, boolean building) {
        return new RideWatch.State(Rides.WORLD, id, Rides.OWNER, missing, building);
    }

    private List<String> look(RideWatch.State... rides) {
        heard.clear();
        watch.look(List.of(rides), news);
        return List.copyOf(heard);
    }

    @Test
    void theFirstLookTellsNothing() {
        assertEquals(List.of(), look(ride(1, 3, false)));
        assertEquals(List.of(), look(ride(1, 5, false)), "still the same trouble");
        watch.reset();
        assertEquals(List.of(), look(ride(1, 0, false)));
    }

    @Test
    void aRideBreaksAndIsRepaired() {
        look(ride(1, 0, false));
        assertEquals(List.of("broke 1"), look(ride(1, 2, false)));
        assertEquals(List.of("repaired 1", "well"), look(ride(1, 0, false)));
    }

    @Test
    void allIsWellOnlyOnceEveryRideIs() {
        look(ride(1, 0, false), ride(2, 0, false));
        look(ride(1, 1, false), ride(2, 1, false));
        assertEquals(List.of("repaired 1"), look(ride(1, 0, false), ride(2, 1, false)));
        assertEquals(List.of("well"), look(ride(1, 0, false)), "the other one was taken down");
    }

    @Test
    void aNewRideIsBuiltNotRepaired() {
        look();
        assertEquals(List.of(), look(ride(1, 90, true)));
        assertEquals(List.of("built 1"), look(ride(1, 0, false)));
    }

    @Test
    void aCancelledBuildIsNoNews() {
        look(ride(1, 90, true));
        assertEquals(List.of(), look(ride(1, 40, false)));
    }

    @Test
    void aRideOfNobodyIsNobodysNews() {
        look(new RideWatch.State(Rides.WORLD, 1, null, 0, false));
        assertEquals(List.of(), look(new RideWatch.State(Rides.WORLD, 1, null, 4, false)));
    }

    @Test
    void anErasedOwnerIsForgotten() {
        look(ride(1, 2, false));
        assertTrue(watch.mentions(Rides.OWNER));
        watch.forget(Rides.OWNER);
        assertFalse(watch.mentions(Rides.OWNER));
        assertEquals(List.of(), look(new RideWatch.State(Rides.WORLD, 1, null, 0, false)));
    }
}
