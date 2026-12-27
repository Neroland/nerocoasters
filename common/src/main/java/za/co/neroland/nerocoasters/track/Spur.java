package za.co.neroland.nerocoasters.track;

/**
 * A dead end that trains run into and come back out of. The path passes it twice: in from {@code enter} to {@code end},
 * and out again over the same rails from {@code end} to {@code leave}, where the switch sends the train on.
 *
 * @param node the node at its end
 */
public record Spur(int node, double enter, double end, double leave) {

    /** Whether this distance is on the spur, on the way in or out. */
    public boolean holds(double s) {
        return s > enter && s < leave;
    }

    /** The other distance at which the track passes the same place. */
    public double mirrored(double s) {
        return 2 * end - s;
    }
}
