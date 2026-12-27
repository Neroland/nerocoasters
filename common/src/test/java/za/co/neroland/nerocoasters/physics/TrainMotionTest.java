package za.co.neroland.nerocoasters.physics;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

import za.co.neroland.nerocoasters.ride.Family;
import za.co.neroland.nerocoasters.track.Section;
import za.co.neroland.nerocoasters.track.TestTracks;
import za.co.neroland.nerocoasters.track.TrackPath;

class TrainMotionTest {

    private static final RideForces HOME = Family.STEEL.forces(1, 4);
    private final TrackPath track = TestTracks.path(TestTracks.familyRide());

    @Test
    void theFamilyRideComesBack() {
        TestRun run = TestRun.of(track, HOME, 14);
        assertTrue(run.finished(), run + " stalled at " + run.stalledAt());
        assertTrue(run.topSpeed() > 15 && run.topSpeed() < 26, "top speed " + run.topSpeed());
        assertTrue(run.mostSeat() < 6 && run.leastSeat() > -2.5, run.leastSeat() + " to " + run.mostSeat());
    }

    @Test
    void weakGravityMakesASlowerDrop() {
        TestRun run = TestRun.of(track, Family.STEEL.forces(0.17, 4), 14);
        assertTrue(run.finished());
        assertTrue(run.topSpeed() < 0.55 * TestRun.of(track, HOME, 14).topSpeed());
    }

    @Test
    void leaningTakesTheForceOffTheSide() {
        TestRun flat = TestRun.of(track, HOME, 14);
        TrackPath leaned = track.leaned(TestRun.lean(track, HOME, 14, null));
        TestRun run = TestRun.of(leaned, HOME, 14);
        assertTrue(run.finished());
        assertTrue(run.mostSide() < 0.45 * flat.mostSide(), flat.mostSide() + " to " + run.mostSide());
        assertTrue(leaned.up(8).y() > 0.99, "the station stays level");
    }

    @Test
    void aTrainStopsExactlyAtItsMark() {
        double mark = track.length() + 16;
        TrainMotion train = new TrainMotion(16, 0);
        int ticks = 0;
        while (train.distance < mark && ticks++ < 20 * 300) {
            train.tick(track, HOME, true, train.distance > 60 ? mark : Double.NaN);
        }
        assertEquals(mark, train.distance, 0.02);
        train.tick(track, HOME, true, mark);
        assertEquals(0, train.speed);
        assertEquals(mark, train.distance, 0.02);
    }

    @Test
    void withoutPowerEveryDriveAndBrakeHoldsTheTrain() {
        for (Section kind : new Section[] {Section.LIFT, Section.BRAKE, Section.STATION}) {
            double at = 0;
            while (track.sectionAt(at) != kind || track.sectionAt(at - 4) != kind) {
                at += 1;
            }
            TrainMotion train = new TrainMotion(at, 5);
            for (int i = 0; i < 100; i++) {
                train.tick(track, HOME, false, Double.NaN);
            }
            assertEquals(0, train.speed, 1.0E-6, kind.id());
            double rest = train.distance;
            train.tick(track, HOME, false, Double.NaN);
            assertEquals(rest, train.distance, kind.id());
        }
    }

    @Test
    void aTrainRollingWithoutPowerIsCaughtByTheNextBrake() {
        TrainMotion train = new TrainMotion(track.nodeAt(5), 6);
        assertFalse(train.caught(track, HOME));
        for (int i = 0; i < 20 * 60; i++) {
            train.tick(track, HOME, false, Double.NaN);
        }
        assertTrue(train.touches(track, HOME, Section.BRAKE));
        assertEquals(0, train.speed, 1.0E-6);
    }

    @Test
    void theSameStartGivesTheSameRide() {
        TrainMotion a = new TrainMotion(16, 0);
        TrainMotion b = a.copy();
        for (int i = 0; i < 1000; i++) {
            a.tick(track, HOME, true, Double.NaN);
            b.tick(track, HOME, true, Double.NaN);
        }
        assertEquals(a.distance, b.distance);
        assertEquals(a.speed, b.speed);
    }

    @Test
    void theWeakerTheGravityTheSlowerTheLapAndItAlwaysEnds() {
        double last = 0;
        for (double share : new double[] {3, 1, 0.4, 0.17, 0.05}) {
            TestRun run = TestRun.of(track, Family.STEEL.forces(share, 4), 14);
            assertTrue(run.finished(), "at " + share + " g it stalled at " + run.stalledAt());
            assertTrue(run.seconds() > last, "at " + share + " g a lap took " + run.seconds());
            last = run.seconds();
        }
    }

    @Test
    void nearlyWeightlessTrainsStillStopAtTheirMark() {
        RideForces weak = Family.STEEL.forces(0.05, 4);
        assertTrue(weak.pace() > 0.2 && weak.pace() < 0.25);
        assertEquals(1, Family.STEEL.forces(3, 4).pace());
        double mark = track.length() + 16;
        TrainMotion train = new TrainMotion(16, 0);
        int ticks = 0;
        while (train.distance < mark && ticks++ < 20 * 900) {
            train.tick(track, weak, true, train.distance > 60 ? mark : Double.NaN);
        }
        assertEquals(mark, train.distance, 0.02);
        for (int i = 0; i < 200; i++) {
            train.tick(track, weak, true, mark);
        }
        assertEquals(0, train.speed);
        assertEquals(mark, train.distance, 0.02);
    }
}
