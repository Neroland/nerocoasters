package za.co.neroland.nerocoasters.ride;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Predicate;

import org.junit.jupiter.api.Test;

import za.co.neroland.nerocoasters.physics.RideForces;
import za.co.neroland.nerocoasters.track.Section;
import za.co.neroland.nerocoasters.track.TestTracks;
import za.co.neroland.nerocoasters.track.TrackNode;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class TrafficTest {

    private static final RideForces FORCES = Family.STEEL.forces(1, 3);
    private static final Predicate<Traffic.Train> NONE = train -> false;

    private static RideTrack ride(List<TrackNode> nodes) {
        RideTrack ride = RideTrack.of(nodes, true, FORCES);
        assertNotNull(ride);
        assertNotNull(ride.test());
        assertTrue(ride.test().finished(), "stalled at " + ride.test().stalledAt() + " of " + ride.path().length());
        return ride;
    }

    /** Runs all trains and sends every one that is ready; fails when two come too close. Returns the laps of all. */
    private static double run(RideTrack ride, Traffic traffic, int ticks) {
        double length = ride.path().length();
        double[] from = traffic.trains().stream().mapToDouble(train -> train.motion().distance).toArray();
        List<Traffic.Train> trains = List.copyOf(traffic.trains());
        for (int t = 0; t < ticks; t++) {
            traffic.tick(true, NONE, NONE);
            for (Traffic.Train train : List.copyOf(traffic.trains())) {
                assertTrue(train.state() != TrainState.STALLED, "stalled at " + ride.path().onTrack(train.motion().distance));
                if (train.waited() > 40) {
                    traffic.send(train);
                }
            }
            for (Traffic.Train a : traffic.trains()) {
                for (Traffic.Train b : traffic.trains()) {
                    if (a != b) {
                        double gap = ride.path().onTrack(a.motion().distance - b.motion().distance);
                        assertTrue(gap > FORCES.reach() + FORCES.spacing(), "too close at tick " + t + ": " + gap);
                        assertTrue(length - gap > FORCES.reach() + FORCES.spacing(), "too close at tick " + t);
                    }
                }
            }
        }
        double sum = 0;
        for (int i = 0; i < from.length; i++) {
            double laps = (trains.get(i).motion().distance - from[i]) / length;
            assertTrue(laps > 1, "train " + i + " made only " + laps + " laps");
            sum += laps;
        }
        return sum;
    }

    @Test
    void oneTrainGoesRound() {
        for (List<TrackNode> nodes : List.of(TestTracks.familyRide(), TestTracks.blocks(), TestTracks.dropRide(),
                TestTracks.turntableRide(), TestTracks.spurRide(), TestTracks.transferRide())) {
            RideTrack ride = ride(nodes);
            Traffic traffic = new Traffic(ride, 1, 0);
            assertEquals(1, traffic.trains().size());
            run(ride, traffic, 6000);
        }
    }

    @Test
    void theClockOfARoundStartsWhenTheTrainLeaves() {
        Traffic traffic = new Traffic(ride(TestTracks.familyRide()), 1, 0);
        Traffic.Train train = traffic.trains().get(0);
        for (int t = 0; t < 60; t++) {
            traffic.tick(true, NONE, NONE);
            assertEquals(0, train.out());
        }
        assertTrue(traffic.send(train));
        int ticks = 0;
        do {
            traffic.tick(true, NONE, NONE);
            ticks++;
            assertTrue(train.state() == TrainState.BOARDING || train.out() == ticks, "not " + ticks + " but " + train.out());
        } while (train.state() != TrainState.BOARDING && ticks < 6000);
        assertEquals(TrainState.BOARDING, train.state());
        for (int t = 0; t < 60 && !traffic.send(train); t++) {
            traffic.tick(true, NONE, NONE);
        }
        assertEquals(0, train.out(), "the next round begins anew");
    }

    @Test
    void severalTrainsNeverMeetAndCarryMore() {
        RideTrack ride = ride(TestTracks.blocks());
        assertTrue(ride.mostTrains() >= 2, ride.holds().toString());
        double one = run(ride, new Traffic(ride, 1, 0), 9000);
        Traffic many = new Traffic(ride, 9, 0);
        assertEquals(ride.mostTrains(), many.trains().size());
        assertTrue(run(ride, many, 9000) > one * 1.2);
    }

    @Test
    void theDropTrackComesBackForTheNextTrain() {
        RideTrack ride = ride(TestTracks.dropRide());
        Traffic traffic = new Traffic(ride, 2, 0);
        assertEquals(2, traffic.trains().size(), ride.holds().toString());
        run(ride, traffic, 9000);
    }

    @Test
    void aTrainThatWaitsRightBeforeADropTrackDoesNotKeepItDown() {
        List<TrackNode> nodes = TestTracks.dropRide();
        nodes.set(2, nodes.get(2).withSection(Section.LAUNCH, 12));
        nodes.set(4, nodes.get(4).withSection(Section.STATION));
        nodes.set(5, nodes.get(5).withSection(Section.CABLE));
        RideTrack ride = ride(nodes);
        Traffic traffic = new Traffic(ride, 4, 0);
        assertEquals(4, traffic.trains().size(), ride.holds().toString());
        run(ride, traffic, 9000);
    }

    @Test
    void aSpurTurnsTheTrainRound() {
        RideTrack ride = ride(TestTracks.spurRide());
        Traffic traffic = new Traffic(ride, 1, 0);
        run(ride, traffic, 3000);
        assertTrue(traffic.trains().get(0).motion().turns >= 1);
    }

    @Test
    void aPowerCutHoldsEveryTrainAndItGoesOnAfterwards() {
        RideTrack ride = ride(TestTracks.blocks());
        Traffic traffic = new Traffic(ride, 2, 0);
        run(ride, traffic, 3000);
        for (int t = 0; t < 2400; t++) {
            traffic.tick(false, NONE, NONE);
        }
        for (Traffic.Train train : traffic.trains()) {
            assertEquals(0, train.motion().speed, 0.1);
        }
        run(ride, traffic, 9000);
    }

    @Test
    void aTransferTrackTakesATrainAndBringsItBack() {
        RideTrack ride = ride(TestTracks.transferRide());
        Traffic traffic = new Traffic(ride, 2, 0);
        assertTrue(traffic.store());
        assertTrue(traffic.storing());
        for (int t = 0; t < 6000 && traffic.away().isEmpty(); t++) {
            traffic.tick(true, NONE, NONE);
            traffic.trains().stream().filter(train -> train.waited() > 40).toList().forEach(traffic::send);
        }
        assertEquals(1, traffic.away().size());
        assertEquals(1, traffic.trains().size());
        assertFalse(traffic.storing());
        assertEquals(1, traffic.awayBits());
        // The ride goes on past it, also after the world was saved in between.
        run(ride, traffic, 6000);
        Traffic loaded = new Traffic(ride, 2, traffic.awayBits());
        assertEquals(1, loaded.away().size());
        assertEquals(1, loaded.trains().size());
        run(ride, loaded, 6000);
        for (int t = 0; t < 6000 && !loaded.bringBack(); t++) {
            loaded.tick(true, NONE, NONE);
            loaded.trains().stream().filter(train -> train.waited() > 40).toList().forEach(loaded::send);
        }
        assertEquals(2, loaded.trains().size());
        run(ride, loaded, 9000);
    }

    @Test
    void nobodyIsStoredWithATrain() {
        RideTrack ride = ride(TestTracks.transferRide());
        Traffic traffic = new Traffic(ride, 2, 0);
        traffic.store();
        for (int t = 0; t < 6000; t++) {
            traffic.tick(true, NONE, train -> true);
            traffic.trains().stream().filter(train -> train.waited() > 40).toList().forEach(traffic::send);
        }
        assertEquals(2, traffic.trains().size());
    }

    @Test
    void aHoldNoTrainGetsAwayFromIsNotUsed() {
        List<TrackNode> nodes = TestTracks.familyRide();
        // A brake in the dip before the last hill.
        nodes.set(6, nodes.get(6).withSection(Section.BLOCK));
        RideTrack ride = RideTrack.of(nodes, true, FORCES);
        assertNotNull(ride);
        assertTrue(ride.weak().stream().anyMatch(hold -> hold.kind() == Section.BLOCK));
        assertTrue(ride.holds().stream().noneMatch(hold -> hold.kind() == Section.BLOCK));
    }

    /** Prints what twenty trains cost a server tick; a slow machine is no reason to fail. */
    @Test
    void whatTwentyTrainsCost() {
        RideTrack ride = ride(TestTracks.blocks());
        List<Traffic> all = new ArrayList<>();
        int trains = 0;
        while (trains < 20) {
            Traffic traffic = new Traffic(ride, Math.min(ride.mostTrains(), 20 - trains), 0);
            trains += traffic.trains().size();
            all.add(traffic);
        }
        long start = 0;
        int ticks = 4000;
        for (int t = -ticks; t < ticks; t++) {
            if (t == 0) {
                start = System.nanoTime();
            }
            for (Traffic traffic : all) {
                traffic.tick(true, NONE, NONE);
                traffic.trains().stream().filter(train -> train.waited() > 40).forEach(traffic::send);
            }
        }
        System.out.printf("%d trains: %.4f ms a tick%n", trains, (System.nanoTime() - start) / 1.0e6 / ticks);
    }
}
