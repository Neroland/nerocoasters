package za.co.neroland.nerocoasters.design;

import java.util.ArrayList;
import java.util.List;

import za.co.neroland.nerocoasters.track.Cell;
import za.co.neroland.nerocoasters.track.Section;
import za.co.neroland.nerocoasters.track.TrackNode;
import za.co.neroland.nerocoasters.track.Vec;

/**
 * Moves and turns a whole plan. It hangs on one block, the one its first station starts in, and only turns by quarters,
 * so track that was laid on blocks stays on blocks. Plain Java.
 */
public final class PlanMoves {

    /** The middle of the block a plan without a place stands on. */
    static final Vec HOME = new Vec(0.5, 0.5, 0.5);

    private PlanMoves() {
    }

    /** The node {@code plan} hangs on: where its first station starts, or its first node. The plan must have one. */
    private static int anchor(RidePlan plan) {
        for (int i = 0; i < plan.nodes().size(); i++) {
            if (plan.nodes().get(i).section() == Section.STATION) {
                return i;
            }
        }
        return 0;
    }

    private static Vec middle(RidePlan plan) {
        return Cell.of(plan.nodes().get(anchor(plan)).pos()).middle();
    }

    /** Which way the track leaves its first station, in degrees. */
    static double heading(RidePlan plan) {
        int at = anchor(plan);
        TrackNode node = plan.nodes().get(at);
        if (node.steered() || plan.nodes().size() < 2) {
            return node.yaw();
        }
        Vec way = plan.nodes().get((at + 1) % plan.nodes().size()).pos().minus(node.pos());
        return Math.toDegrees(Math.atan2(-way.x(), way.z()));
    }

    /** {@code plan} moved by {@code by}. */
    public static RidePlan shifted(RidePlan plan, Vec by) {
        return moved(plan, Vec.ZERO, by, 0);
    }

    /** {@code plan} turned to the right by {@code quarters} quarter turns about the start of its station. */
    public static RidePlan turned(RidePlan plan, int quarters) {
        return plan.nodes().isEmpty() ? plan : moved(plan, middle(plan), Vec.ZERO, quarters);
    }

    /** {@code plan} without a place in the world. */
    static RidePlan home(RidePlan plan) {
        return shifted(plan, HOME.minus(middle(plan)));
    }

    /** {@code plan} with its station starting in the block around {@code at}, on the way nearest to {@code yaw}. */
    public static RidePlan placed(RidePlan plan, Vec at, float yaw) {
        int quarters = (int) Math.round((yaw - heading(plan)) / 90);
        return moved(plan, middle(plan), at.minus(middle(plan)), quarters);
    }

    private static RidePlan moved(RidePlan plan, Vec about, Vec by, int quarters) {
        int turns = Math.floorMod(quarters, 4);
        List<TrackNode> nodes = new ArrayList<>(plan.nodes().size());
        for (TrackNode n : plan.nodes()) {
            Vec pos = n.pos();
            if (turns != 0) {
                Vec from = pos.minus(about);
                for (int i = 0; i < turns; i++) {
                    from = new Vec(-from.z(), from.y(), from.x());
                }
                pos = from.plus(about);
            }
            float yaw = turns != 0 && n.steered() ? wrapped(n.yaw() + 90 * turns) : n.yaw();
            nodes.add(new TrackNode(pos.plus(by), n.steered(), yaw, n.pitch(), n.leaning(), n.lean(), n.section(),
                    n.value()));
        }
        return new RidePlan(nodes, plan.closed(), plan.parts(), plan.cars(), plan.supports(), plan.livery(),
                plan.trains());
    }

    private static float wrapped(float yaw) {
        float turn = yaw % 360;
        return turn > 180 ? turn - 360 : turn <= -180 ? turn + 360 : turn;
    }
}
