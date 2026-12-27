package za.co.neroland.nerocoasters.client;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.joml.Quaternionf;
import org.joml.Vector3f;
import org.junit.jupiter.api.Test;

import za.co.neroland.nerocoasters.track.TestTracks;
import za.co.neroland.nerocoasters.track.TrackPath;
import za.co.neroland.nerocoasters.track.Vec;

/** Checks the view out of a car against Minecraft's own angles: yaw 0 south, 90 west; pitch 90 straight down. */
class RideViewTest {

    private static final Vec SOUTH = new Vec(0, 0, 1);

    private static void same(Vec want, Quaternionf turn, float x, float y, float z) {
        Vector3f got = turn.transform(new Vector3f(x, y, z));
        assertEquals(want.x(), got.x, 1.0E-4);
        assertEquals(want.y(), got.y, 1.0E-4);
        assertEquals(want.z(), got.z, 1.0E-4);
    }

    @Test
    void aFrameTurnsForwardsUpAndRight() {
        Quaternionf frame = RideView.frame(SOUTH, Vec.UP);
        same(SOUTH, frame, 0, 0, -1);
        same(Vec.UP, frame, 0, 1, 0);
        // Whoever faces south has west on their right.
        same(new Vec(-1, 0, 0), frame, 1, 0, 0);
    }

    @Test
    void onLevelTrackTheViewIsMinecraftsOwn() {
        Quaternionf frame = RideView.frame(SOUTH, Vec.UP);
        for (float yaw = -170; yaw < 180; yaw += 35) {
            for (float pitch = -80; pitch <= 80; pitch += 20) {
                Quaternionf view = RideView.look(frame, yaw, pitch);
                RideView.Angles angles = RideView.angles(view);
                assertEquals(yaw, angles.yaw(), 0.01);
                assertEquals(pitch, angles.pitch(), 0.01);
                assertEquals(0, angles.roll(), 0.01);
            }
        }
        same(new Vec(-1, 0, 0), RideView.look(frame, 90, 0), 0, 0, -1);
        same(new Vec(0, -1, 0), RideView.look(frame, 0, 90), 0, 0, -1);
    }

    @Test
    void aBankedCarRollsTheView() {
        Vec up = Vec.UP.turned(SOUTH, Math.toRadians(30));
        RideView.Angles angles = RideView.angles(RideView.frame(SOUTH, up));
        assertEquals(30, Math.abs(angles.roll()), 0.01);
        Quaternionf again = RideView.level(angles.yaw(), angles.pitch()).rotateZ((float) Math.toRadians(angles.roll()));
        same(up, again, 0, 1, 0);
    }

    @Test
    void anglesGiveTheSameViewAllAroundALoop() {
        TrackPath path = TestTracks.path(TestTracks.loop());
        Quaternionf last = null;
        for (double s = 0; s < path.length() - 1; s += 0.25) {
            Quaternionf view = RideView.look(RideView.frame(path, s), 12, 5);
            RideView.Angles angles = RideView.angles(view);
            Quaternionf again = RideView.level(angles.yaw(), angles.pitch())
                    .rotateZ((float) Math.toRadians(angles.roll()));
            assertEquals(1, Math.abs(view.dot(again)), 1.0E-3, "at " + s);
            assertTrue(last == null || Math.abs(view.dot(last)) > 0.99, "the view jumps at " + s);
            last = view;
        }
    }

    @Test
    void aSofterFrameLeansHalfAsMuch() {
        Quaternionf leaning = new Quaternionf().rotateY(0.7F).rotateZ((float) Math.toRadians(40));
        assertEquals(20, Math.abs(Math.toDegrees(Math.asin(RideView.softer(leaning).transform(new Vector3f(1, 0, 0)).y))), 0.01);
        Quaternionf upright = new Quaternionf().rotateY(1.2F);
        assertEquals(1, Math.abs(upright.dot(RideView.softer(upright))), 1.0E-5);
    }

    @Test
    void theLevelViewNeverLeans() {
        for (int pitch = -90; pitch <= 90; pitch += 30) {
            Quaternionf view = RideView.upright(50, new Vec(0.6, -0.7, 0.4).unit(), pitch);
            assertEquals(0, view.transform(new Vector3f(1, 0, 0)).y, 1.0E-5);
            assertTrue(view.transform(new Vector3f(0, 1, 0)).y >= -1.0E-5);
        }
    }
}
