package za.co.neroland.nerocoasters.design;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.EnumSet;
import java.util.HashSet;
import java.util.Set;

import org.junit.jupiter.api.Test;

import za.co.neroland.nerocoasters.ride.Family;
import za.co.neroland.nerocoasters.track.Cell;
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
