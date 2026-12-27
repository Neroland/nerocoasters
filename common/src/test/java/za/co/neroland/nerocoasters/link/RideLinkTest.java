package za.co.neroland.nerocoasters.link;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;

import org.junit.jupiter.api.Test;

import za.co.neroland.nerolandcore.link.LinkActionResult;
import za.co.neroland.nerolandcore.link.LinkActionResult.Error;

import za.co.neroland.nerocoasters.park.RideHandles;
import za.co.neroland.nerocoasters.park.RideView;
import za.co.neroland.nerocoasters.park.RideWatch;
import za.co.neroland.nerocoasters.park.Rides;

/** A player gets their own rides and no others, and nothing that is sent names a player or a place. */
class RideLinkTest {

    private static final class Fake implements RideLinkSource {

        final Set<UUID> online = new HashSet<>(Set.of(Rides.OWNER, Rides.OPERATOR, Rides.STRANGER));
        final List<String> done = new ArrayList<>();
        boolean enabled = true;

        @Override
        public boolean enabled() {
            return enabled;
        }

        @Override
        public List<RideView> rides() {
            return Rides.all();
        }

        @Override
        public boolean online(UUID player) {
            return online.contains(player);
        }

        @Override
        public boolean setOpen(UUID player, RideView ride, boolean open) {
            done.add((open ? "open " : "close ") + ride.id());
            return true;
        }
    }

    private final Fake fake = new Fake();
    private final long[] now = {1_000_000};
    private final RideLinkSnapshots snapshots = new RideLinkSnapshots(fake);
    private final RideLinkActions actions = new RideLinkActions(fake, () -> now[0]);

    private static void clean(JsonObject json) {
        String text = json.toString().toLowerCase(java.util.Locale.ROOT);
        for (UUID id : List.of(Rides.OWNER, Rides.OPERATOR, Rides.THIRD, Rides.STRANGER)) {
            assertFalse(text.contains(id.toString()), text);
            assertFalse(text.contains(id.toString().replace("-", "")), text);
        }
        for (String word : List.of("minecraft:", "dimension", "\"x\"", "\"y\"", "\"z\"", "pos", "big wheel")) {
            assertFalse(text.contains(word), word + " in " + text);
        }
    }

    private JsonArray rides(UUID who, Map<String, String> params) {
        JsonObject json = snapshots.snapshot(who, "rides", params);
        clean(json);
        assertEquals(json.get("count").getAsInt(), json.getAsJsonArray("rides").size());
        return json.getAsJsonArray("rides");
    }

    private static JsonObject params(RideView ride, String request) {
        JsonObject out = new JsonObject();
        out.addProperty("ride", RideHandles.of(ride));
        if (request != null) {
            out.addProperty("requestId", request);
        }
        return out;
    }

    @Test
    void everyoneGetsTheirOwnRides() {
        assertEquals(2, rides(Rides.OWNER, Map.of()).size());
        assertEquals(0, rides(Rides.STRANGER, Map.of()).size());
        JsonArray operated = rides(Rides.OPERATOR, Map.of());
        assertEquals(1, operated.size());
        JsonObject row = operated.get(0).getAsJsonObject();
        assertEquals("operator", row.get("role").getAsString());
        assertEquals("Red Comet", row.get("name").getAsString());
        assertEquals("timber", row.get("kind").getAsString());
        assertEquals("boarding", row.get("status").getAsString());
        assertEquals(6.2, row.get("excitement").getAsDouble());
        assertEquals(42, row.get("guests").getAsLong());
    }

    @Test
    void oneRideCanBeAskedFor() {
        assertEquals(1, rides(Rides.OWNER, Map.of("ride", RideHandles.of(Rides.own()))).size());
        assertEquals(0, rides(Rides.OWNER, Map.of("ride", RideHandles.of(Rides.all().get(1)))).size());
    }

    @Test
    void anythingElseIsEmpty() {
        assertEquals(0, snapshots.snapshot(Rides.OWNER, "guests", Map.of()).size());
        assertEquals(0, snapshots.snapshot(null, "rides", Map.of()).size());
        fake.enabled = false;
        assertEquals(0, snapshots.snapshot(Rides.OWNER, "rides", Map.of()).size());
        assertEquals(Error.ACTION_DISABLED, actions.execute(Rides.OWNER, "open", params(Rides.own(), null)).error());
    }

    @Test
    void ownerAndOperatorOpenAndClose() {
        LinkActionResult closed = actions.execute(Rides.OWNER, "close", params(Rides.own(), null));
        assertTrue(closed.ok());
        assertFalse(closed.state().get("open").getAsBoolean());
        clean(closed.state());
        assertTrue(actions.execute(Rides.OPERATOR, "open", params(Rides.own(), null)).ok());
        assertEquals(List.of("close 1", "open 1"), fake.done);
    }

    @Test
    void aStrangersRideAndNoRideAreTheSame() {
        JsonObject none = new JsonObject();
        none.addProperty("ride", "0123456789ab");
        LinkActionResult unknown = actions.execute(Rides.STRANGER, "close", none);
        assertEquals(Error.NOT_OWNER, unknown.error());
        assertEquals(unknown, actions.execute(Rides.STRANGER, "close", params(Rides.own(), null)));
        assertEquals(Error.NOT_OWNER, actions.execute(Rides.OWNER, "close", params(Rides.all().get(1), null)).error());
        assertEquals(List.of(), fake.done);
    }

    @Test
    void badOrOfflineRequestsDoNothing() {
        assertEquals(Error.VALIDATION, actions.execute(Rides.OWNER, "send", params(Rides.own(), null)).error());
        assertEquals(Error.VALIDATION, actions.execute(Rides.OWNER, "open", new JsonObject()).error());
        assertEquals(Error.VALIDATION, actions.execute(Rides.OWNER, "open", null).error());
        assertEquals(Error.VALIDATION, actions.execute(Rides.OWNER, "open", params(Rides.own(), "r".repeat(65))).error());
        fake.online.remove(Rides.OWNER);
        assertEquals(Error.PLAYER_OFFLINE_REQUIRED, actions.execute(Rides.OWNER, "open", params(Rides.own(), null)).error());
        assertEquals(List.of(), fake.done);
    }

    @Test
    void aRepeatedRequestRunsOnce() {
        LinkActionResult first = actions.execute(Rides.OWNER, "close", params(Rides.own(), "a"));
        assertEquals(first, actions.execute(Rides.OWNER, "close", params(Rides.own(), "a")));
        assertEquals(1, fake.done.size());
        actions.execute(Rides.OPERATOR, "close", params(Rides.own(), "a"));
        assertEquals(2, fake.done.size(), "another player's id is their own");
        now[0] += RideLinkActions.REMEMBERED_FOR;
        actions.execute(Rides.OWNER, "close", params(Rides.own(), "a"));
        assertEquals(3, fake.done.size());
    }

    @Test
    void tooManyRequestsAreRefusedForAMinute() {
        for (int i = 0; i < RideLinkActions.PER_MINUTE; i++) {
            assertTrue(actions.execute(Rides.OWNER, "open", params(Rides.own(), null)).ok());
        }
        assertEquals(Error.ACTION_DISABLED, actions.execute(Rides.OWNER, "open", params(Rides.own(), null)).error());
        now[0] += 60_000;
        assertTrue(actions.execute(Rides.OWNER, "open", params(Rides.own(), null)).ok());
    }

    @Test
    void anErasedPlayerIsForgotten() {
        actions.execute(Rides.OWNER, "open", params(Rides.own(), "a"));
        actions.execute(Rides.OPERATOR, "open", params(Rides.own(), "b"));
        actions.forget(Rides.OWNER);
        assertFalse(actions.mentions(Rides.OWNER));
        assertTrue(actions.mentions(Rides.OPERATOR));
        actions.clear();
        assertFalse(actions.mentions(Rides.OPERATOR));
    }

    @Test
    void anEventCarriesAHandleAndACount() {
        JsonObject json = RideLinkEvents.payload(new RideWatch.State(Rides.WORLD, 1, Rides.OWNER, 3, false));
        assertEquals(Set.of("ride", "missing_blocks"), json.keySet());
        clean(json);
    }
}
