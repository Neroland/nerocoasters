package za.co.neroland.nerocoasters.track;

import java.util.List;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class MovingTrackTest {

    /** The line breaks off only at seams, and there it goes on where the moved piece ends. */
    private static void unbroken(TrackPath track) {
        for (int i = 0; i < track.size(); i++) {
            int next = (i + 1) % track.size();
            if (!track.seamAfter(i)) {
                assertTrue(track.localOf(next).minus(track.localOf(i)).length() < track.step() * 1.6, "gap after sample " + i);
                assertTrue(track.directionOf(next).dot(track.directionOf(i)) > 0.8, "kink after sample " + i);
            }
        }
    }

    @Test
    void aDropTrackGoesOnBelow() {
        TrackPath track = TestTracks.path(TestTracks.dropRide());
        unbroken(track);
        Mover drop = track.movers().get(0);
        assertEquals(Section.DROP, drop.kind());
        assertEquals(6, drop.value());
        assertEquals(16, drop.to() - drop.from(), 0.2);
        Vec before = drop.place(track.local(drop.to() - 0.5), 1);
        assertTrue(track.local(drop.to() + 0.5).minus(before).length() < 1.4);
    }

    @Test
    void aTurntableGoesOnWhereItPoints() {
        TrackPath track = TestTracks.path(TestTracks.turntableRide());
        unbroken(track);
        Mover table = track.movers().get(0);
        double s = table.to() - 0.5;
        assertTrue(track.local(table.to() + 0.5).minus(table.place(track.local(s), 1)).length() < 1.4);
        assertTrue(track.direction(table.to() + 0.5).dot(table.turn(track.direction(s), 1)) > 0.97);
        // A quarter turn to the right.
        double turned = track.heading(table.to() + 0.5) - track.heading(s) - table.turned(1);
        assertEquals(0, Math.IEEEremainder(turned, 360), 12);
    }

    @Test
    void aSpurIsPassedTwice() {
        TrackPath track = TestTracks.path(TestTracks.spurRide());
        unbroken(track);
        Spur spur = track.spurs().get(0);
        assertEquals(spur.end() - spur.enter(), spur.leave() - spur.end(), 0.5);
        for (double s = spur.enter() + 4; s < spur.end() - 2; s += 1) {
            assertTrue(track.local(s).minus(track.local(spur.mirrored(s))).length() < 0.3, "rails apart at " + s);
        }
        // Riders face the same way after the train turned back.
        double in = track.heading(spur.end() - 1);
        double out = track.heading(spur.end() + 1) + 180;
        assertEquals(0, Math.IEEEremainder(in - out, 360), 3);
    }

    @Test
    void aSettingStaysWithItsStretch() {
        List<TrackNode> nodes = TestTracks.dropRide();
        nodes.set(2, nodes.get(2).withSection(Section.LAUNCH, 31));
        TrackPath track = TestTracks.path(nodes);
        assertEquals(31, track.settingAt(track.nodeAt(2) + 5));
        assertEquals(Section.CABLE.setting(0), track.settingAt(track.nodeAt(8) + 5));
    }
}
