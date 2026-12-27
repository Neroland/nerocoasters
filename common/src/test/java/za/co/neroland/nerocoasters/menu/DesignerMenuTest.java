package za.co.neroland.nerocoasters.menu;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.Test;

import za.co.neroland.nerocoasters.design.Part;
import za.co.neroland.nerocoasters.design.Presets;
import za.co.neroland.nerocoasters.design.RidePlan;
import za.co.neroland.nerocoasters.ride.Family;
import za.co.neroland.nerocoasters.ride.Livery;
import za.co.neroland.nerocoasters.track.Section;
import za.co.neroland.nerocoasters.track.TrackNode;
import za.co.neroland.nerocoasters.track.Vec;

class DesignerMenuTest {

    private static final int PAINTS = Livery.Coat.values().length * Livery.PAINTS;

    private static final RidePlan PLAN = RidePlan.of(List.of(TrackNode.free(new Vec(0, 0, 0), Section.STATION),
            TrackNode.free(new Vec(10, 0, 0), Section.TRACK), TrackNode.free(new Vec(10, 0, 10), Section.LIFT)), false, 2,
            Livery.PLAIN);

    @Test
    void aNodeGoesInHalfWayWithTheSectionBeforeIt() {
        RidePlan next = DesignerMenu.inserted(PLAN, 0, null);
        assertEquals(4, next.nodes().size());
        assertEquals(4, next.parts().size());
        assertEquals(new Vec(5, 0, 0), next.nodes().get(1).pos());
        assertEquals(Section.STATION, next.nodes().get(1).section());
        assertEquals(PLAN.cars(), next.cars());
    }

    @Test
    void behindTheLastNodeOnlyInACircuit() {
        assertNull(DesignerMenu.inserted(PLAN, 2, null));
        RidePlan round = DesignerMenu.inserted(RidePlan.of(PLAN.nodes(), true, 2, Livery.PLAIN), 2, null);
        assertTrue(round.closed());
        assertEquals(new Vec(5, 0, 5), round.nodes().get(3).pos());
    }

    @Test
    void aNodeIsReplacedOrLeft() {
        TrackNode other = TrackNode.free(new Vec(1, 2, 3), Section.BRAKE);
        assertEquals(other, DesignerMenu.with(PLAN, 1, other).nodes().get(1));
        assertEquals(List.of(PLAN.nodes().get(0), PLAN.nodes().get(2)), DesignerMenu.with(PLAN, 1, null).nodes());
    }

    @Test
    void aPaintButtonPaintsOneThing() {
        Livery timber = Livery.of(Family.TIMBER);
        assertEquals(new Livery(Family.TIMBER, 5, 0, 0), timber.pressed(5));
        assertEquals(new Livery(Family.TIMBER, 0, 16, 0), timber.pressed(Livery.PAINTS + 16));
        assertEquals(timber, new Livery(Family.TIMBER, 0, 0, 3).pressed(2 * Livery.PAINTS));
        assertNull(timber.pressed(-1));
        assertNull(timber.pressed(PAINTS));
    }

    @Test
    void theTrainsStayWithThePlan() {
        RidePlan two = PLAN.withTrains(2);
        assertEquals(2, DesignerMenu.inserted(two, 0, null).trains());
        assertEquals(2, two.withCars(3).trains());
    }

    @Test
    void behindAMovingPieceThereIsPlainTrack() {
        List<TrackNode> nodes = new ArrayList<>(PLAN.nodes());
        nodes.set(0, nodes.get(0).withSection(Section.DROP, 6));
        RidePlan plan = RidePlan.of(nodes, PLAN.closed(), 2, Livery.PLAIN);
        assertEquals(Section.TRACK, DesignerMenu.inserted(plan, 0, null).nodes().get(1).section());
    }

    @Test
    void theButtonsDoNotOverlap() {
        assertTrue(DesignerData.BUTTON_SIZE > DesignerData.BUTTON_MORE_TRAINS);
        assertTrue(DesignerData.BUTTON_SIZE + DesignerData.SIZE_STEPS.length <= DesignerData.BUTTON_PART);
        assertTrue(DesignerData.BUTTON_PART + Part.values().length <= DesignerData.BUTTON_PRESET);
        assertTrue(DesignerData.BUTTON_PRESET + Presets.IDS.size() <= DesignerData.BUTTON_NODE_BEFORE);
        assertTrue(DesignerData.BUTTON_MOVE + 6 <= DesignerData.BUTTON_SAVE);
        assertTrue(DesignerData.BUTTON_NODE + NodeMenu.BUTTON_SECTION + Section.values().length <= DesignerData.BUTTON_FAMILY);
        assertTrue(DesignerData.BUTTON_FAMILY + Family.values().length <= DesignerData.BUTTON_PAINT);
        assertTrue(DesignerData.BUTTON_TURN_RIGHT < DesignerData.BUTTON_NODE);
        assertTrue(DesignerData.BUTTON_PAINT + PAINTS <= DesignerData.BUTTON_SHIFT);
        assertEquals(DesignerData.BUTTON_SHIFT + 6, DesignerData.BUTTON_SHIFT_FAR);
        assertTrue(DesignerData.BUTTON_SHIFT_FAR + 5 <= DesignerData.LAST_BUTTON);
        assertEquals(DesignerData.TIME_LEFT + 2, DesignerData.FAMILY);
        assertEquals(DesignerData.NODE_SETTING, DesignerData.PAINT + Livery.Coat.values().length);
        assertEquals(DesignerData.GRAVITY, DesignerData.MOST_TRAINS + 1);
        assertEquals(DesignerData.COUNT, DesignerData.GRAVITY + 1);
    }

    @Test
    void theWholeRideMovesEveryWayByOneOrTen() {
        Vec sum = new Vec(0, 0, 0);
        for (int i = 0; i < 6; i++) {
            Vec near = DesignerMenu.shift(DesignerData.BUTTON_SHIFT + i);
            assertEquals(1, near.length(), 1e-9);
            assertEquals(near.times(DesignerData.FAR), DesignerMenu.shift(DesignerData.BUTTON_SHIFT_FAR + i));
            sum = sum.plus(near);
        }
        assertEquals(0, sum.length(), 1e-9);
        assertNull(DesignerMenu.shift(DesignerData.BUTTON_SHIFT - 1));
        assertNull(DesignerMenu.shift(DesignerData.BUTTON_SHIFT_FAR + 6));
    }
}
