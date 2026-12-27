package za.co.neroland.nerocoasters.ride;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

import com.mojang.serialization.JsonOps;

import net.minecraft.core.BlockPos;

import org.junit.jupiter.api.Test;

import za.co.neroland.nerocoasters.track.Section;
import za.co.neroland.nerocoasters.track.TrackNode;
import za.co.neroland.nerocoasters.track.Vec;

class MissingTest {

    private static final BlockPos A = new BlockPos(1, 2, 3);
    private static final BlockPos B = new BlockPos(4, 5, 6);
    private static final BlockPos C = new BlockPos(7, 8, 9);

    @Test
    void aClientEndsWithWhatTheServerHas() {
        Missing.Change change = Missing.between(Set.of(A, B), Set.of(B, C));
        assertEquals(List.of(A), change.laid());
        assertEquals(List.of(C), change.broken());
        List<BlockPos> after = Missing.after(List.of(A, B), change);
        assertEquals(List.of(B, C), after);
        assertEquals(after, Missing.after(after, change), "hearing it twice");
        assertTrue(Missing.between(new HashSet<>(after), Set.of(C, B)).nothing());
    }

    @Test
    void onlyWhatWasLaidInAFreeBuildCostsWhenItBreaks() {
        RideStore store = new RideStore();
        Ride ride = store.add(null, List.of(TrackNode.free(new Vec(0.5, 0.5, 0.5), Section.TRACK),
                TrackNode.free(new Vec(6.5, 0.5, 0.5), Section.TRACK)), false, false);
        BlockPos laid = new BlockPos(2, 0, 0);
        BlockPos waiting = new BlockPos(3, 0, 0);
        store.setBroken(ride, waiting, true);
        store.setWorks(ride, ride.works().withBuilding(true, true));
        store.breakOff(ride, laid);
        store.breakOff(ride, waiting);
        assertEquals(Set.of(laid, waiting), ride.broken());
        assertEquals(Set.of(laid), ride.owed());
        Ride again = Ride.CODEC.parse(JsonOps.INSTANCE, Ride.CODEC.encodeStart(JsonOps.INSTANCE, ride).result()
                .orElseThrow()).result().orElseThrow();
        assertEquals(ride.owed(), again.owed());

        store.setBroken(ride, laid, false);
        assertTrue(ride.owed().isEmpty());
        store.setWorks(ride, ride.works().withBuilding(true, false));
        store.breakOff(ride, laid);
        assertTrue(ride.owed().isEmpty(), "a paid build takes material for everything anyway");
    }
}
