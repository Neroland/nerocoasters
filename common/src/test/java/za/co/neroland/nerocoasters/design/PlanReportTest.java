package za.co.neroland.nerocoasters.design;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.Test;

import za.co.neroland.nerocoasters.physics.Rating;
import za.co.neroland.nerocoasters.track.Section;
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
        assertEquals(List.of(Problem.NO_STATION), problems(RidePlan.of(bare, true, 2)));
        assertNotNull(PlanReport.of(RidePlan.of(bare.subList(0, 1), false, 2), 1));

        List<TrackNode> eight = List.of(TrackNode.free(START, Section.TRACK),
                TrackNode.free(START.plus(new Vec(40, 0, 0)), Section.TRACK),
                TrackNode.free(START.plus(new Vec(40, 0, 20)), Section.TRACK),
                TrackNode.free(START.plus(new Vec(20, 0, -20)), Section.TRACK));
        assertTrue(problems(RidePlan.of(eight, false, 2)).contains(Problem.CROSSES));

        List<TrackNode> far = new ArrayList<>();
        for (int i = 0; i < 90; i++) {
            far.add(TrackNode.free(START.plus(new Vec(50 * i, 0, 0)), i == 0 ? Section.STATION : Section.TRACK));
        }
        assertTrue(problems(RidePlan.of(far, false, 2)).contains(Problem.TOO_LONG));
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
