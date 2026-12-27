package za.co.neroland.nerocoasters.design;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.EnumSet;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import org.junit.jupiter.api.Test;

import za.co.neroland.nerocoasters.ride.Family;
import za.co.neroland.nerocoasters.ride.RideTrack;
import za.co.neroland.nerocoasters.ride.Traffic;
import za.co.neroland.nerocoasters.track.Cell;
import za.co.neroland.nerocoasters.track.Section;
import za.co.neroland.nerocoasters.track.Vec;

class PresetsTest {

    private static PlanReport report(int index, float yaw) {
        RidePlan plan = Presets.of(index, new Vec(100.5, 70.5, -30.5), yaw);
        String name = Presets.IDS.get(index) + " towards " + yaw;
        assertTrue(plan.closed(), name);
        Set<Cell> cells = new HashSet<>();
        plan.nodes().forEach(n -> assertTrue(cells.add(Cell.of(n.pos())), name));
        PlanReport report = PlanReport.of(plan, 1);
        assertTrue(report.problems().isEmpty(), name + " " + report.problems());
        assertTrue(report.run().finished(), name);
        // Never lower than the station, so it can stand on flat land.
        for (int i = 0; i < report.path().size(); i++) {
            assertTrue(report.path().localOf(i).y() > -0.1, name + " goes below its station");
        }
        return report;
    }

    @Test
    void everyPresetRunsInEveryDirection() {
        for (int index = 0; index < Presets.IDS.size(); index++) {
            for (int yaw = -180; yaw < 180; yaw += 45) {
                report(index, yaw);
            }
        }
    }

    @Test
    void allTrainsOfEveryPresetGoRound() {
        for (int index = 0; index < Presets.IDS.size(); index++) {
            RidePlan plan = Presets.of(index, new Vec(0.5, 70.5, 0.5), 0);
            String name = Presets.IDS.get(index);
            RideTrack ride = RideTrack.of(plan.nodes(), true, plan.livery().family().forces(1, plan.cars()));
            assertNotNull(ride, name);
            assertTrue(ride.weak().isEmpty(), name + " " + ride.weak());
            assertTrue(ride.longest() >= plan.cars() && ride.mostTrains() >= plan.trains(), name + " has too much on it");
            Traffic traffic = new Traffic(ride, plan.trains(), 0);
            assertEquals(plan.trains(), traffic.trains().size(), name);
            List<Double> from = traffic.trains().stream().map(train -> train.motion().distance).toList();
            for (int t = 0; t < 7000; t++) {
                traffic.tick(true, train -> false, train -> false);
                traffic.trains().stream().filter(train -> train.waited() > 40).toList().forEach(traffic::send);
            }
            for (int i = 0; i < from.size(); i++) {
                Traffic.Train train = traffic.trains().get(i);
                assertTrue(train.motion().distance - from.get(i) > 2 * ride.path().length(), name + ": train " + i + " is "
                        + train.state() + " at " + ride.path().onTrack(train.motion().distance));
            }
        }
    }

    @Test
    void thereIsOneForEveryPieceThatMovesATrain() {
        Set<Section> kinds = EnumSet.noneOf(Section.class);
        for (int index = 0; index < Presets.IDS.size(); index++) {
            Presets.of(index, new Vec(0.5, 70.5, 0.5), 0).nodes().forEach(node -> kinds.add(node.section()));
        }
        assertTrue(kinds.containsAll(EnumSet.of(Section.LAUNCH, Section.SPUR, Section.BLOCK, Section.DROP,
                Section.TURNTABLE, Section.TRANSFER)), kinds.toString());
        RidePlan launch = Presets.of(Presets.IDS.indexOf("rebound"), new Vec(0.5, 70.5, 0.5), 0);
        assertEquals(1, PlanReport.of(launch, 1).path().spurs().size());
    }

    @Test
    void thereIsOneForEveryFamily() {
        Set<Family> families = EnumSet.noneOf(Family.class);
        for (int index = 0; index < Presets.IDS.size(); index++) {
            Family family = Presets.of(index, new Vec(0.5, 70.5, 0.5), 0).livery().family();
            assertEquals(Presets.family(index), family);
            families.add(family);
        }
        assertEquals(EnumSet.allOf(Family.class), families);
    }

    @Test
    void firstFlightIsGentleAndTheSerpentIsNot() {
        PlanReport first = report(0, 0);
        PlanReport second = report(1, 0);
        PlanReport third = report(2, 0);
        assertEquals(240, first.path().length(), 40);
        assertEquals(500, second.path().length(), 60);
        assertEquals(1000, third.path().length(), 100);
        assertTrue(first.rating().intensity() < 5 && first.rating().nausea() < 2, first.rating().toString());
        assertTrue(first.rating().excitement() > 3.5, first.rating().toString());
        assertTrue(second.rating().excitement() > 6, second.rating().toString());
        assertTrue(third.rating().excitement() > 8, third.rating().toString());
        for (int i = 0; i < first.path().size(); i++) {
            assertTrue(first.path().upOf(i).y() > 0, "first_flight never turns riders over");
        }
    }
}
