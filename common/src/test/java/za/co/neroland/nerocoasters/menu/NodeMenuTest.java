package za.co.neroland.nerocoasters.menu;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

import za.co.neroland.nerocoasters.track.Section;
import za.co.neroland.nerocoasters.track.TrackNode;
import za.co.neroland.nerocoasters.track.Vec;

class NodeMenuTest {

    private static final TrackNode NODE = TrackNode.free(Vec.ZERO, Section.TRACK);

    @Test
    void steeringStartsFromTheWayTheTrackAlreadyRuns() {
        TrackNode steered = NodeMenu.pressed(NODE, NodeMenu.BUTTON_STEER, 42, -7);
        assertTrue(steered.steered());
        assertEquals(42, steered.yaw());
        assertEquals(-7, steered.pitch());
        assertFalse(NodeMenu.pressed(steered, NodeMenu.BUTTON_STEER, 0, 0).steered());
    }

    @Test
    void theStepButtonsTurnTheNode() {
        TrackNode node = TrackNode.steered(Vec.ZERO, 175, 88, Section.TRACK);
        assertEquals(-170, NodeMenu.pressed(node, NodeMenu.BUTTON_YAW + 5, 0, 0).yaw());
        assertEquals(103, NodeMenu.pressed(node, NodeMenu.BUTTON_PITCH + 5, 0, 0).pitch());
        assertEquals(-15, NodeMenu.pressed(node, NodeMenu.BUTTON_LEAN, 0, 0).lean());
    }

    @Test
    void aBrakeStepsDownToACrawlAndUpAgain() {
        TrackNode brake = NODE.withSection(Section.BRAKE, 2);
        TrackNode crawl = NodeMenu.pressed(brake, NodeMenu.BUTTON_SETTING, 0, 0);
        assertEquals(0, crawl.setting());
        for (int i = 0; i < NodeMenu.STEPS.length; i++) {
            int next = NodeMenu.pressed(crawl, NodeMenu.BUTTON_SETTING + i, 0, 0).setting();
            assertTrue(next == 0 || next >= Section.BRAKE.least(), "step " + i + " gives " + next);
        }
        assertTrue(NodeMenu.pressed(crawl, NodeMenu.BUTTON_SETTING + 3, 0, 0).setting() > 0);
    }

    @Test
    void sectionsAreChosenAndUnknownButtonsDoNothing() {
        assertEquals(Section.LIFT, NodeMenu.pressed(NODE, NodeMenu.BUTTON_SECTION + 2, 0, 0).section());
        assertNull(NodeMenu.pressed(NODE, 99, 0, 0));
        assertNull(NodeMenu.pressed(NODE, -1, 0, 0));
        assertNull(NodeMenu.pressed(NODE, NodeMenu.BUTTON_SECTION + 15, 0, 0));
    }
}
