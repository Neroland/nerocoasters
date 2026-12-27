package za.co.neroland.nerocoasters.track;

import java.util.ArrayList;
import java.util.List;

/** Joining, turning round and cutting rows of nodes. A section belongs to the stretch after its node, so it moves along. */
public final class TrackChain {

    private TrackChain() {
    }

    /** The same track, run the other way. */
    public static List<TrackNode> reversed(List<TrackNode> nodes, boolean closed) {
        int n = nodes.size();
        List<TrackNode> out = new ArrayList<>(n);
        for (int i = n - 1; i >= 0; i--) {
            // The stretch that leaves node i the new way round is the one that used to arrive there.
            Section section = i > 0 ? nodes.get(i - 1).section() : nodes.get(n - 1).section();
            out.add(turned(nodes.get(i)).withSection(section));
        }
        if (closed && n > 1) {
            // Start from the same node as before.
            out.add(0, out.remove(n - 1));
        }
        return out;
    }

    private static TrackNode turned(TrackNode node) {
        return node.withDirection(node.steered(), wrap(node.yaw() + 180), -node.pitch()).withLean(node.leaning(), -node.lean());
    }

    /** {@code degrees} from -180 up to, but not including, 180. */
    public static float wrap(float degrees) {
        float d = (degrees + 180) % 360;
        return (d < 0 ? d + 360 : d) - 180;
    }

    /** What is left of a track without node {@code index}: one row for a circuit, up to two for an open track. */
    public static List<List<TrackNode>> without(List<TrackNode> nodes, boolean closed, int index) {
        List<List<TrackNode>> rows = new ArrayList<>(2);
        List<TrackNode> after = new ArrayList<>(nodes.subList(index + 1, nodes.size()));
        List<TrackNode> before = new ArrayList<>(nodes.subList(0, index));
        if (closed) {
            after.addAll(before);
            before = List.of();
        }
        if (!before.isEmpty()) {
            rows.add(before);
        }
        if (!after.isEmpty()) {
            rows.add(after);
        }
        return rows;
    }
}
