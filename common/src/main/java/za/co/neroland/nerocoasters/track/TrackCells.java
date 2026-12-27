package za.co.neroland.nerocoasters.track;

import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

/**
 * The blocks a ride's track takes up: every block its centre line runs through that is not a node's own. A piece of track
 * that moves stands as blocks where it is at rest; the blocks it passes on its way have to stay free.
 */
public final class TrackCells {

    /** How finely the way of a moving piece is looked at, and how far its rails are from its middle. */
    private static final double APART = 0.5;
    private static final double HALF = 0.6;
    /** The track right before and after a moving piece is always beside it. */
    private static final double JOIN = 3;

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

    /** The blocks all the moving pieces of {@code track} pass on their way; none when it is null. */
    public static Set<Cell> swept(TrackPath track) {
        Set<Cell> cells = new LinkedHashSet<>();
        if (track != null) {
            track.movers().forEach(mover -> cells.addAll(swept(track, mover)));
        }
        return cells;
    }

    /** The blocks one of them passes on its way, and where its second lane stands. */
    public static Set<Cell> swept(TrackPath track, Mover mover) {
        Set<Cell> cells = new LinkedHashSet<>();
        double[] phases = mover.sweep(APART);
        for (int i = TrackPath.after(mover.from(), track.step()); i < track.size() && mover.carries(i * track.step()); i++) {
            Vec right = track.directionOf(i).cross(track.upOf(i)).times(HALF);
            for (double phase : phases) {
                Vec at = track.origin().plus(mover.place(track.localOf(i), phase));
                Vec side = mover.turn(right, phase);
                cells.add(Cell.of(at));
                cells.add(Cell.of(at.plus(side)));
                cells.add(Cell.of(at.minus(side)));
            }
        }
        return cells;
    }

    /** The blocks of the track itself that {@code mover} would hit on its way, away from where it joins on. */
    public static Set<Cell> crossed(TrackPath track, Mover mover) {
        Set<Cell> out = new LinkedHashSet<>();
        Set<Cell> cells = swept(track, mover);
        for (int i = 0; i < track.size(); i++) {
            double s = i * track.step();
            Cell cell = Cell.of(track.origin().plus(track.localOf(i)));
            if (!mover.holds(s) && cells.contains(cell) && apart(track, s, mover.from()) > JOIN
                    && apart(track, s, mover.to()) > JOIN) {
                out.add(cell);
            }
        }
        return out;
    }

    private static double apart(TrackPath track, double a, double b) {
        double d = Math.abs(a - b);
        return track.closed() ? Math.min(d, track.length() - d) : d;
    }
}
