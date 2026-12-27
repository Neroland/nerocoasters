package za.co.neroland.nerocoasters.track;

import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

/** The blocks a ride's track takes up: every block its centre line runs through that is not a node's own. */
public final class TrackCells {

    private TrackCells() {
    }

    /** In the order the track runs, without the nodes' blocks; empty when {@code track} is null. */
    public static Set<Cell> of(TrackPath track, List<TrackNode> nodes) {
        Set<Cell> cells = new LinkedHashSet<>();
        if (track == null) {
            return cells;
        }
        for (int i = 0; i < track.size(); i++) {
            cells.add(Cell.of(track.origin().plus(track.localOf(i))));
        }
        for (TrackNode node : nodes) {
            cells.remove(Cell.of(node.pos()));
        }
        return cells;
    }
}
