package za.co.neroland.nerocoasters.design;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.Test;

import za.co.neroland.nerocoasters.physics.Rating;
import za.co.neroland.nerocoasters.ride.Family;
import za.co.neroland.nerocoasters.ride.Livery;
import za.co.neroland.nerocoasters.track.Section;
import za.co.neroland.nerocoasters.track.TestTracks;
import za.co.neroland.nerocoasters.track.TrackNode;
import za.co.neroland.nerocoasters.track.Vec;

class PlanReportTest {

    private static final Vec START = new Vec(0.5, 70.5, 0.5);

    private static RidePlan with(RidePlan plan, Part part, int size) {
        return Elements.add(plan, part, size, false);
    }

    private static List<Problem> problems(RidePlan plan) {
        return PlanReport.of(plan, 1).problems().stream().map(PlanReport.Found::problem).toList();
    }

    @Test
    void anOpenPlanIsRunToItsEnd() {
        RidePlan plan = with(with(with(Elements.station(START, 0, 18, 4), Part.LIFT_HILL, 30), Part.DROP, 25), Part.TURN, 20);
        PlanReport report = PlanReport.of(plan, 1);
        assertEquals(List.of(Problem.OPEN), problems(plan));
        assertTrue(report.run().finished());
        assertTrue(report.endSpeed() > 18, "speed " + report.endSpeed());
        assertEquals(30, report.height(), 0.5);
        assertEquals(Rating.NONE, report.rating());
        assertEquals((int) Math.ceil(report.path().length()), report.seat().length);
        assertEquals(PlanReport.UNREACHED, report.seat()[0]);
        assertTrue(report.seat()[report.seat().length - 5] != PlanReport.UNREACHED);
        // The turn leans by itself, to the right.
        double middle = (report.path().nodeAt(plan.nodes().size() - 4) + report.path().length()) / 2;
        assertTrue(report.path().up(middle).dot(report.path().direction(middle).cross(Vec.UP)) > 0.7);
    }

    @Test
    void aStallIsFoundAndWhatWasReachedIsShown() {
        RidePlan plan = with(with(with(Elements.station(START, 0, 18, 4), Part.LIFT_HILL, 20), Part.DROP, 15), Part.LOOP, 40);
        PlanReport report = PlanReport.of(plan, 1);
        assertTrue(problems(plan).contains(Problem.STALLS));
        assertFalse(report.run().finished());
        assertEquals(PlanReport.UNREACHED, report.seat()[report.seat().length - 1]);
        assertTrue(report.seat()[80] != PlanReport.UNREACHED);
        assertEquals(0, report.endSpeed());
    }

    @Test
    void whatIsWrongIsFound() {
        RidePlan station = Elements.station(START, 0, 18, 4);
        RidePlan down = with(with(station, Part.LIFT_HILL, 50), Part.DROP, 50);
        assertTrue(problems(with(down, Part.LOOP, 12)).contains(Problem.TOO_HEAVY));
        assertTrue(problems(with(down, Part.HILL, 5)).contains(Problem.TOO_LIGHT));
        assertTrue(problems(with(down, Part.HEARTLINE_ROLL, 16)).contains(Problem.TOO_SIDEWAYS));
        assertTrue(problems(station.withCars(8)).contains(Problem.STATION_TOO_SHORT));
        assertFalse(problems(station).contains(Problem.STATION_TOO_SHORT));

        List<TrackNode> bare = List.of(TrackNode.free(START, Section.TRACK),
                TrackNode.free(START.plus(new Vec(20, 0, 0)), Section.TRACK),
                TrackNode.free(START.plus(new Vec(10, 0, 20)), Section.TRACK));
        assertEquals(List.of(Problem.NO_STATION), problems(RidePlan.of(bare, true, 2, Livery.PLAIN)));
        assertNotNull(PlanReport.of(RidePlan.of(bare.subList(0, 1), false, 2, Livery.PLAIN), 1));

        List<TrackNode> eight = List.of(TrackNode.free(START, Section.TRACK),
                TrackNode.free(START.plus(new Vec(40, 0, 0)), Section.TRACK),
                TrackNode.free(START.plus(new Vec(40, 0, 20)), Section.TRACK),
                TrackNode.free(START.plus(new Vec(20, 0, -20)), Section.TRACK));
        assertTrue(problems(RidePlan.of(eight, false, 2, Livery.PLAIN)).contains(Problem.CROSSES));

        List<TrackNode> far = new ArrayList<>();
        for (int i = 0; i < 90; i++) {
            far.add(TrackNode.free(START.plus(new Vec(50 * i, 0, 0)), i == 0 ? Section.STATION : Section.TRACK));
        }
        assertTrue(problems(RidePlan.of(far, false, 2, Livery.PLAIN)).contains(Problem.TOO_LONG));
    }

    private static List<Problem> as(Family family, RidePlan plan) {
        return problems(plan.withLivery(Livery.of(family)));
    }

    @Test
    void everyFamilyHasItsOwnLimits() {
        RidePlan loop = with(with(with(Elements.station(START, 0, 18, 4), Part.LIFT_HILL, 27), Part.DROP, 24), Part.LOOP, 18);
        RidePlan tall = with(Elements.station(START, 0, 18, 4), Part.LIFT_HILL, 72);
        for (Family family : Family.values()) {
            assertEquals(!family.limits().inverts(), as(family, loop).contains(Problem.NO_INVERSIONS), family.id());
            assertEquals(family.limits().tallest() < 72, as(family, tall).contains(Problem.TOO_TALL), family.id());
        }
        PlanReport.Found found = PlanReport.of(tall.withLivery(Livery.of(Family.MINE_TRAIN)), 1).problems().stream()
                .filter(f -> f.problem() == Problem.TOO_TALL).findFirst().orElseThrow();
        assertEquals(24, found.value());
        // What riders on steel bear is too much for a mine train.
        RidePlan hard = with(with(with(Elements.station(START, 0, 18, 4), Part.LIFT_HILL, 24), Part.DROP, 23), Part.TURN, 9);
        assertFalse(as(Family.STEEL, hard).contains(Problem.TOO_HEAVY), as(Family.STEEL, hard).toString());
        assertTrue(as(Family.MINE_TRAIN, hard).contains(Problem.TOO_HEAVY), as(Family.MINE_TRAIN, hard).toString());
    }

    private static RidePlan round(List<TrackNode> nodes, int cars) {
        return RidePlan.of(nodes, true, cars, Livery.PLAIN);
    }

    private static double value(RidePlan plan, Problem problem) {
        return PlanReport.of(plan, 1).problems().stream().filter(f -> f.problem() == problem).findFirst().orElseThrow().value();
    }

    @Test
    void moreTrainsNeedMoreBlocks() {
        RidePlan ride = round(TestTracks.dropRide(), 2);
        int most = PlanReport.of(ride, 1).mostTrains();
        assertEquals(2, most);
        assertFalse(problems(ride.withTrains(most)).contains(Problem.TOO_MANY_TRAINS));
        assertEquals(most, value(ride.withTrains(most + 1), Problem.TOO_MANY_TRAINS));
        assertEquals(1, PlanReport.of(round(TestTracks.familyRide(), 2), 1).mostTrains());
        assertEquals(1, PlanReport.of(Elements.station(START, 0, 18, 4), 1).mostTrains());
    }

    @Test
    void movingPiecesHaveToFitTheTrainAndTheTrack() {
        assertEquals(List.of(), problems(round(TestTracks.dropRide(), 2)));
        assertEquals(List.of(), problems(round(TestTracks.turntableRide(), 2)));
        assertTrue(value(round(TestTracks.turntableRide(), 8), Problem.PIECE_TOO_SHORT) < 8);
        List<TrackNode> bent = new ArrayList<>(TestTracks.turntableRide());
        bent.set(2, bent.get(2).withSection(Section.TURNTABLE, 30));
        assertTrue(problems(round(bent, 2)).contains(Problem.NOT_LINED_UP));
    }

    @Test
    void aSpurHasToHoldTheTrainAndStopIt() {
        assertTrue(value(round(TestTracks.spurRide(), 2), Problem.HITS_BUFFER) > 10);
        List<TrackNode> slow = new ArrayList<>(TestTracks.spurRide());
        slow.set(1, slow.get(1).withSection(Section.LAUNCH, 16));
        assertFalse(problems(round(slow, 2)).contains(Problem.HITS_BUFFER));
        assertTrue(value(round(shortSpur(), 8), Problem.SPUR_TOO_SHORT) < 8);
    }

    /** The spur ride with a dead end of 12 blocks. */
    private static List<TrackNode> shortSpur() {
        List<TrackNode> nodes = new ArrayList<>(TestTracks.spurRide());
        nodes.set(4, TrackNode.free(new Vec(78, 0, 0), Section.SPUR));
        return nodes;
    }

    @Test
    void aBlockShorterThanTheTrainIsFound() {
        List<TrackNode> nodes = new ArrayList<>(TestTracks.dropRide());
        nodes.set(10, nodes.get(10).withSection(Section.BLOCK));
        assertFalse(problems(round(nodes, 2)).contains(Problem.BLOCK_TOO_SHORT));
        // It would wait there with the train in the station right behind it.
        assertTrue(value(round(nodes, 8), Problem.BLOCK_TOO_SHORT) > 15);
    }

    @Test
    void aShortLaunchIsOnlyAWarning() {
        RidePlan plan = with(with(Elements.station(START, 0, 18, 4), Part.LAUNCH, 8), Part.STRAIGHT, 30);
        PlanReport report = PlanReport.of(plan, 1);
        assertTrue(value(plan, Problem.LAUNCH_TOO_SHORT) < 22);
        assertTrue(report.run().finished());
        RidePlan fits = with(with(Elements.station(START, 0, 18, 4), Part.LAUNCH,
                Elements.fitting(Part.LAUNCH, 0, 1, Family.STEEL, 4)), Part.STRAIGHT, 30);
        assertFalse(problems(fits).contains(Problem.LAUNCH_TOO_SHORT));
    }

    @Test
    void fittingDevicesWork() {
        for (Family family : Family.values()) {
            RidePlan launched = Elements.add(Elements.station(START, 0, 18, 4, Livery.of(family)), Part.LAUNCH,
                    Elements.fitting(Part.LAUNCH, 0, 1, family, 4), false);
            double speed = PlanReport.of(launched, 1).endSpeed();
            assertTrue(speed > 22, family + " " + speed);
            for (Part part : new Part[] {Part.BOOSTER, Part.BLOCK_BRAKE, Part.HOLDING_BRAKE, Part.CABLE_LIFT, Part.SPUR}) {
                RidePlan plan = with(launched, part, Elements.fitting(part, speed, 1, family, 4));
                plan = Elements.add(plan, Part.STRAIGHT, 20, false);
                List<Problem> found = new ArrayList<>(problems(plan));
                // Low families cannot build a dead end high enough for a full launch.
                if (part == Part.SPUR && family.limits().tallest() < 40) {
                    found.remove(Problem.HITS_BUFFER);
                }
                assertEquals(List.of(Problem.OPEN), found, family + " " + part);
            }
        }
    }

    @Test
    void theHeaviestProblemComesFirst() {
        RidePlan plan = with(with(with(Elements.station(START, 0, 18, 8), Part.LIFT_HILL, 50), Part.DROP, 50), Part.LOOP, 12);
        List<Problem> found = problems(plan);
        for (int i = 1; i < found.size(); i++) {
            assertTrue(found.get(i - 1).weight() >= found.get(i).weight());
        }
        assertTrue(found.size() >= 3);
    }

    @Test
    void aLongPlanIsReportedInTime() {
        RidePlan plan = Elements.station(START, 0, 18, 6);
        for (int i = 0; i < 13; i++) {
            plan = with(with(with(plan, Part.LIFT_HILL, 40), Part.DROP, 38), Part.HILL, 17);
        }
        double length = PlanReport.of(plan, 1).path().length();
        assertTrue(length > 3000 && length < 4400, "length " + length);
        PlanReport.of(plan, 1);
        long from = System.nanoTime();
        PlanReport.of(plan, 1);
        double millis = (System.nanoTime() - from) / 1.0E6;
        // Far less when nothing else runs; busy build servers get room.
        assertTrue(millis < 1500, "took " + millis);
    }
}
