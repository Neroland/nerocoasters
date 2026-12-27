package za.co.neroland.nerocoasters.data;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Optional;
import java.util.UUID;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

import za.co.neroland.nerolandcore.data.ErasureConformance;

import za.co.neroland.nerocoasters.park.RideIntegrations;
import za.co.neroland.nerocoasters.park.WatchMemory;
import za.co.neroland.nerocoasters.ride.Livery;
import za.co.neroland.nerocoasters.ride.Park;
import za.co.neroland.nerocoasters.ride.Photo;
import za.co.neroland.nerocoasters.ride.Ride;
import za.co.neroland.nerocoasters.ride.RideStore;
import za.co.neroland.nerocoasters.ride.TicketBook;
import za.co.neroland.nerocoasters.server.ParkMemory;
import za.co.neroland.nerocoasters.server.PhotoBook;
import za.co.neroland.nerocoasters.server.Tickets;
import za.co.neroland.nerocoasters.track.TestTracks;

/** Core's erasure conformance over everything that names a player. */
class CoasterDataErasureTest {

    private static final UUID PLAYER = new UUID(7, 1);
    private static final UUID OTHER = new UUID(7, 2);

    @AfterEach
    void clear() {
        CoasterData.useDetachedForTest(null);
        ParkMemory.clear();
        RideIntegrations.stopping();
    }

    private static void remember(UUID player) {
        ParkMemory.offer(player, new TicketBook.Ticket("minecraft:overworld", 1, 5));
        ParkMemory.photo(player, new Photo("", Livery.PLAIN, 0, 0, 1, 0, 10, 1, 5, 0, 0, 1, false, Optional.empty()));
    }

    @Test
    void anErasedPlayerIsNowhere() {
        RideStore store = new RideStore();
        Ride own = store.add(PLAYER, TestTracks.familyRide(), true, false);
        store.setPark(own, Park.NEW.withOperator(OTHER, true));
        store.setName(own, "Their words");
        Ride run = store.add(OTHER, TestTracks.familyRide(), true, false);
        store.setPark(run, Park.NEW.withOperator(PLAYER, true).withOperator(OTHER, true));
        remember(PLAYER);
        remember(OTHER);
        WatchMemory.remember(PLAYER, OTHER);
        CoasterData.useDetachedForTest(store);
        CoasterData.init();
        ErasureConformance.create()
                .probe("nerocoasters:rides_owned", player -> !store.ownedBy(player).isEmpty())
                .probe("nerocoasters:rides_operated", player -> !store.operatedBy(player).isEmpty())
                .probe("nerocoasters:tickets", Tickets::mentions)
                .probe("nerocoasters:photos", PhotoBook::mentions)
                .probe("nerocoasters:ride_watch", RideIntegrations::mentions)
                .verify(null, PLAYER);
        assertNull(own.owner());
        assertEquals("", own.name(), "a name is the words of the owner");
        assertEquals(1, store.ownedBy(OTHER).size(), "a bystander keeps their ride");
        assertEquals(2, store.operatedBy(OTHER).size());
        assertTrue(Tickets.mentions(OTHER) && PhotoBook.mentions(OTHER) && RideIntegrations.mentions(OTHER));
    }
}
