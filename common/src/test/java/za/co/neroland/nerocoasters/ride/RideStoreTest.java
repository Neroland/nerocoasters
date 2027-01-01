package za.co.neroland.nerocoasters.ride;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import com.mojang.serialization.JsonOps;

import net.minecraft.core.BlockPos;

import org.junit.jupiter.api.Test;

import za.co.neroland.nerocoasters.music.Music;
import za.co.neroland.nerocoasters.music.Song;
import za.co.neroland.nerocoasters.track.TestTracks;

class RideStoreTest {

    @Test
    void trainsAndStoredTrainsAreSaved() {
        RideStore store = new RideStore();
        Ride ride = store.add(null, TestTracks.transferRide(), true, false);
        store.setCars(ride, 3);
        store.setTrains(ride, 2);
        store.setAway(ride, 1);
        assertEquals(6, ride.carItems());
        RideStore again = RideStore.CODEC.parse(JsonOps.INSTANCE,
                RideStore.CODEC.encodeStart(JsonOps.INSTANCE, store).result().orElseThrow()).result().orElseThrow();
        Ride loaded = again.ride(ride.id());
        assertEquals(2, loaded.trains());
        assertEquals(1, loaded.away());
        assertEquals(store.swept(ride), again.swept(loaded));
    }

    @Test
    void howARideIsRunIsSavedAndForgetsAnOperator() {
        RideStore store = new RideStore();
        Ride ride = store.add(null, TestTracks.familyRide(), true, false);
        UUID operator = new UUID(1, 2);
        store.setPark(ride, Park.NEW.withOperator(operator, true).withPrice(5).withEvery(90).withMobs(true).withRun(3)
                .withPhotoPrice(7).withPaid(40).withPaid(2));
        store.setDispatch(ride, Dispatch.TIMER);
        RideStore again = RideStore.CODEC.parse(JsonOps.INSTANCE,
                RideStore.CODEC.encodeStart(JsonOps.INSTANCE, store).result().orElseThrow()).result().orElseThrow();
        Ride loaded = again.ride(ride.id());
        assertEquals(ride.park(), loaded.park());
        assertEquals(Dispatch.TIMER, loaded.dispatch());
        assertEquals(1, again.operatedBy(operator).size());
        assertEquals(1, again.erase(operator));
        assertEquals(new Park(List.of(), 5, 90, true, 1, 3, 7, 42, Optional.empty()), loaded.park());
        assertEquals(0, again.erase(operator));
    }

    @Test
    void theCompanyThatIsPaidIsSavedAndGoesWithTheOwner() {
        RideStore store = new RideStore();
        UUID owner = new UUID(1, 4);
        UUID company = new UUID(7, 8);
        Ride ride = store.add(owner, TestTracks.familyRide(), true, false);
        assertEquals(Optional.empty(), ride.park().company());
        store.setPark(ride, Park.NEW.withCompany(company).withPrice(5).withPaid(5));
        RideStore again = RideStore.CODEC.parse(JsonOps.INSTANCE,
                RideStore.CODEC.encodeStart(JsonOps.INSTANCE, store).result().orElseThrow()).result().orElseThrow();
        Ride loaded = again.ride(ride.id());
        assertEquals(Optional.of(company), loaded.park().company());
        again.erase(owner);
        assertEquals(Optional.empty(), loaded.park().company());
        assertEquals(Optional.empty(), ride.park().withCompany(null).company());
    }

    @Test
    void theMusicOfARideIsSaved() {
        RideStore store = new RideStore();
        Ride ride = store.add(null, TestTracks.familyRide(), true, false);
        assertEquals(Music.NONE, ride.music());
        store.setMusic(ride, Music.NONE.with(Song.of(new int[] {5 << 15 | 60 << 8}, 0, 40)));
        RideStore again = RideStore.CODEC.parse(JsonOps.INSTANCE,
                RideStore.CODEC.encodeStart(JsonOps.INSTANCE, store).result().orElseThrow()).result().orElseThrow();
        assertEquals(ride.music(), again.ride(ride.id()).music());
        assertEquals(Music.SONG, again.ride(ride.id()).music().choice());
    }

    @Test
    void theWayOfMovingTrackIsKeptFree() {
        RideStore store = new RideStore();
        Ride ride = store.add(null, TestTracks.turntableRide(), true, false);
        BlockPos way = store.swept(ride).stream().filter(pos -> store.at(pos) == null).findFirst().orElseThrow();
        assertTrue(store.passed(way, null));
        assertFalse(store.passed(way, ride), "a ride is not in its own way");
        store.setTrack(ride, TestTracks.familyRide(), true);
        assertFalse(store.passed(way, null));
        store.setTrack(ride, TestTracks.turntableRide(), true);
        store.remove(ride);
        assertFalse(store.passed(way, null));
    }

    @Test
    void aRideWithoutMovingTrackKeepsNothingFree() {
        RideStore store = new RideStore();
        assertEquals(List.of(), List.copyOf(store.swept(store.add(null, TestTracks.familyRide(), true, false))));
    }

    @Test
    void theTakingsGoWithTheirOwner() {
        RideStore store = new RideStore();
        UUID owner = new UUID(1, 3);
        Ride ride = store.add(owner, TestTracks.familyRide(), true, false);
        store.setPark(ride, Park.NEW.withPhotoPrice(7).withPaid(40));
        store.erase(owner);
        assertEquals(0, ride.park().takings());
        assertEquals(7, ride.park().photoPrice());
        assertEquals(Park.HIGHEST_PRICE, Park.NEW.withPhotoPrice(Integer.MAX_VALUE).photoPrice());
        assertEquals(0, Park.NEW.withPhotoPrice(-1).withPaid(-5).takings());
    }
}
