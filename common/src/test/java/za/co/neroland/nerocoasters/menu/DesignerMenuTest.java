package za.co.neroland.nerocoasters.menu;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;

import org.junit.jupiter.api.Test;

import za.co.neroland.nerocoasters.design.Part;
import za.co.neroland.nerocoasters.design.Presets;
import za.co.neroland.nerocoasters.design.RidePlan;
import za.co.neroland.nerocoasters.track.Section;
import za.co.neroland.nerocoasters.track.TrackNode;
import za.co.neroland.nerocoasters.track.Vec;

class DesignerMenuTest {

    private static final RidePlan PLAN = RidePlan.of(List.of(TrackNode.free(new Vec(0, 0, 0), Section.STATION),
            TrackNode.free(new Vec(10, 0, 0), Section.TRACK), TrackNode.free(new Vec(10, 0, 10), Section.LIFT)), false, 2);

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
        RidePlan round = DesignerMenu.inserted(RidePlan.of(PLAN.nodes(), true, 2), 2, null);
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
    void theButtonsDoNotOverlap() {
        assertTrue(DesignerData.BUTTON_SIZE > DesignerData.BUTTON_NEW);
        assertTrue(DesignerData.BUTTON_SIZE + DesignerData.SIZE_STEPS.length <= DesignerData.BUTTON_PART);
        assertTrue(DesignerData.BUTTON_PART + Part.values().length <= DesignerData.BUTTON_PRESET);
        assertTrue(DesignerData.BUTTON_PRESET + Presets.IDS.size() <= DesignerData.BUTTON_NODE_BEFORE);
        assertTrue(DesignerData.BUTTON_MOVE + 6 <= DesignerData.BUTTON_NODE);
        assertFalse(DesignerData.COUNT > DesignerData.TIME_LEFT + 2);
    }
}
