package za.co.neroland.nerocoasters.design;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;

import org.junit.jupiter.api.Test;

import za.co.neroland.nerocoasters.ride.Livery;
import za.co.neroland.nerocoasters.track.Section;
import za.co.neroland.nerocoasters.track.TrackNode;
import za.co.neroland.nerocoasters.track.Vec;

class PlanMovesTest {

    /** Laid by hand on blocks, its station running south from the second node. */
    private static final RidePlan PLAN = RidePlan.of(List.of(TrackNode.free(new Vec(8.5, 4.5, 2.5), Section.TRACK),
            TrackNode.free(new Vec(3.5, 4.5, 2.5), Section.STATION),
            TrackNode.steered(new Vec(3.5, 4.5, 9.5), 10, 30, Section.TRACK)), true, 2, Livery.PLAIN);

    private static Vec at(RidePlan plan, int node) {
        return plan.nodes().get(node).pos();
    }

    @Test
    void aTurnGoesRoundTheStationAndStaysOnBlocks() {
        RidePlan right = PlanMoves.turned(PLAN, 1);
        assertEquals(at(PLAN, 1), at(right, 1));
        // South becomes west, east becomes south.
        assertEquals(new Vec(-3.5, 4.5, 2.5), at(right, 2));
        assertEquals(new Vec(3.5, 4.5, 7.5), at(right, 0));
        assertEquals(100, right.nodes().get(2).yaw(), 1e-4);
        assertEquals(30, right.nodes().get(2).pitch(), 1e-4);
        assertEquals(PLAN, PlanMoves.turned(right, -1));
        assertEquals(PLAN, PlanMoves.turned(PLAN, 4));
        assertEquals(PlanMoves.turned(PLAN, 3), PlanMoves.turned(PLAN, -1));
        assertEquals(-80, PlanMoves.turned(PLAN, -1).nodes().get(2).yaw(), 1e-4);
    }

    @Test
    void aSteeredNodeTurnsWithItsDirection() {
        TrackNode node = PLAN.nodes().get(2);
        TrackNode next = PlanMoves.turned(PLAN, 1).nodes().get(2);
        assertEquals(-node.direction().z(), next.direction().x(), 1e-6);
        assertEquals(node.direction().x(), next.direction().z(), 1e-6);
        assertEquals(node.direction().y(), next.direction().y(), 1e-6);
    }

    @Test
    void theStationGoesWhereItIsPutAndRunsThatWay() {
        for (float yaw : new float[] {0, 90, 180, 270, -90}) {
            RidePlan placed = PlanMoves.placed(PLAN, new Vec(100.5, 64.5, -20.5), yaw);
            assertEquals(new Vec(100.5, 64.5, -20.5), at(placed, 1));
            assertEquals(0, Math.IEEEremainder(PlanMoves.heading(placed) - yaw, 360), 1e-6);
            assertEquals(PLAN.parts(), placed.parts());
        }
    }

    @Test
    void aSlantedStationTakesTheNearestWay() {
        RidePlan slanted = Presets.of(0, new Vec(0.5, 64.5, 0.5), 30);
        double heading = PlanMoves.heading(PlanMoves.placed(slanted, new Vec(0.5, 64.5, 0.5), 90));
        assertTrue(Math.abs(Math.IEEEremainder(heading - 90, 360)) <= 45, "goes " + heading);
    }

    @Test
    void movingChangesNothingElse() {
        RidePlan moved = PlanMoves.shifted(PLAN, new Vec(1, -2, 3));
        assertEquals(new Vec(4.5, 2.5, 5.5), at(moved, 1));
        assertEquals(PLAN, PlanMoves.shifted(moved, new Vec(-1, 2, -3)));
        assertEquals(PlanMoves.HOME, at(PlanMoves.home(PLAN), 1));
    }
}
