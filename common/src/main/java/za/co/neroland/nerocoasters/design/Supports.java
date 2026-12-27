package za.co.neroland.nerocoasters.design;

import java.util.List;
import java.util.function.Predicate;

import za.co.neroland.nerocoasters.track.Cell;
import za.co.neroland.nerocoasters.track.Support;
import za.co.neroland.nerocoasters.track.TrackPath;

/** Puts supports under a track where they are needed and nothing is in their way. Plain Java. */
public final class Supports {

    /** The land under a ride. Called from the server thread only. */
    public interface Ground {

        /** Whether a support can stand on the block at {@code cell}. */
        boolean solid(Cell cell);

        /** Whether a support can go through {@code cell}: air, water, plants. */
        boolean open(Cell cell);

        /** The lowest block of the world. */
        int floor();
    }

    private Supports() {
    }

    /** The supports for {@code path}; {@code taken} are blocks they must keep out of (track, nodes, other rides). */
    public static List<Support> under(TrackPath path, Predicate<Cell> taken, Ground ground) {
        throw new UnsupportedOperationException();
    }
}
