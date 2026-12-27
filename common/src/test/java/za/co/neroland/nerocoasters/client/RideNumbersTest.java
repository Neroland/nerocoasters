package za.co.neroland.nerocoasters.client;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.List;

import org.junit.jupiter.api.Test;

import za.co.neroland.nerocoasters.physics.RideForces;
import za.co.neroland.nerocoasters.track.Section;
import za.co.neroland.nerocoasters.track.TrackNode;
import za.co.neroland.nerocoasters.track.TrackPath;
import za.co.neroland.nerocoasters.track.TrackShape;
import za.co.neroland.nerocoasters.track.Vec;

class RideNumbersTest {

    private static final TrackPath LEVEL = TrackShape.of(List.of(TrackNode.steered(new Vec(5, 70, 5), 0, 0, Section.TRACK),
            TrackNode.steered(new Vec(5, 70, 45), 0, 0, Section.TRACK)), false);
    private static final TrackPath CREST = TrackShape.of(List.of(TrackNode.steered(new Vec(0, 60, 0), 0, 45, Section.TRACK),
            TrackNode.steered(new Vec(0, 66, 14), 0, 0, Section.TRACK),
            TrackNode.steered(new Vec(0, 60, 28), 0, -45, Section.TRACK)), false);

    @Test
    void onLevelTrackARiderFeelsTheirOwnWeight() {
        RideNumbers numbers = new RideNumbers();
        for (int i = 0; i < 40; i++) {
            numbers.tick(LEVEL, 20, 10, RideForces.EARTH);
        }
        assertEquals(1, numbers.force(), 0.05);
        assertEquals(10, numbers.speed(), 0.01);
        assertEquals(0, numbers.height(), 0.05);
        assertEquals(0, numbers.airtime());
    }

    @Test
    void aFastCrestCountsAirtimeAndASlowOneDoesNot() {
        RideNumbers fast = new RideNumbers();
        RideNumbers slow = new RideNumbers();
        double top = CREST.length() / 2;
        for (int i = 0; i < 20; i++) {
            fast.tick(CREST, top, 25, RideForces.EARTH);
            slow.tick(CREST, top, 1, RideForces.EARTH);
        }
        assertEquals(1, fast.airtime(), 1.0E-9);
        assertEquals(0, slow.airtime());
        assertEquals(6, fast.height(), 0.3);
    }

    @Test
    void theViewIsOnlyWiderAtSpeed() {
        assertEquals(1, RideNumbers.wider(0));
        assertEquals(1, RideNumbers.wider(8));
        assertEquals(1.06F, RideNumbers.wider(20), 1.0E-5);
        assertEquals(1.12F, RideNumbers.wider(500), 1.0E-5);
    }

    @Test
    void aNoughtHasNoMinus() {
        assertEquals("0.0", RideNumbers.digits(-0.01));
        assertEquals("-1.3", RideNumbers.digits(-1.26));
    }
}
