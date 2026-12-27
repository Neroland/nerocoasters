package za.co.neroland.nerocoasters.ride;

import java.util.ArrayList;
import java.util.List;

import za.co.neroland.nerocoasters.physics.RideForces;
import za.co.neroland.nerocoasters.physics.TestRun;
import za.co.neroland.nerocoasters.track.Mover;
import za.co.neroland.nerocoasters.track.Section;
import za.co.neroland.nerocoasters.track.Spur;
import za.co.neroland.nerocoasters.track.TrackPath;

/**
 * A place where a train can wait. The track from one of them to the next is a block, and only one train is ever in it.
 *
 * @param kind  the section it is part of
 * @param from  where that section starts, in blocks from the first node
 * @param to    where it ends; past the length of the track when it runs across the first node
 * @param stop  where the car in front stands
 * @param mover the number of the piece of track that moves here, or -1
 */
public record Hold(Section kind, double from, double to, double stop, int mover) {

    /** Whether every train stops here, whatever is ahead of it. */
    public boolean always() {
        return kind == Section.STATION || kind == Section.PAUSE || kind.cuts();
    }

    /** Where the last car of the train ahead has to be past before another may come here. */
    double clear(RideForces train) {
        return Math.max(mover < 0 ? stop : to, stop) + train.spacing() / 2 + 0.5;
    }

    /** All of a closed track, in the order a train passes them. */
    public static List<Hold> of(TrackPath track, RideForces train) {
        List<Hold> all = new ArrayList<>();
        for (Section kind : new Section[] {Section.STATION, Section.LIFT, Section.CABLE, Section.BLOCK, Section.PAUSE}) {
            for (double[] piece : RideTrack.pieces(track, kind)) {
                double stop = kind == Section.STATION ? (piece[0] + piece[1] + train.reach()) / 2 : piece[1] - TestRun.END;
                all.add(new Hold(kind, piece[0], piece[1], stop, -1));
            }
        }
        List<Mover> movers = track.movers();
        for (int i = 0; i < movers.size(); i++) {
            Mover mover = movers.get(i);
            all.add(new Hold(mover.kind(), mover.from(), mover.to(), (mover.from() + mover.to() + train.reach()) / 2, i));
        }
        for (Spur spur : track.spurs()) {
            all.removeIf(hold -> spur.holds(track.onTrack(hold.stop())));
        }
        all.sort((a, b) -> Double.compare(a.stop, b.stop));
        // A train waiting at the next one would still block this one.
        for (int i = all.size() - 1; i >= 0 && all.size() > 1; i--) {
            Hold hold = all.get(i);
            Hold next = all.get((i + 1) % all.size());
            double tail = next.stop - train.reach() + (i + 1 == all.size() ? track.length() : 0);
            if (!hold.always() && tail < hold.clear(train)) {
                all.remove(i);
            }
        }
        return List.copyOf(all);
    }

    /**
     * Those of {@code holds} a train cannot leave again: from a stand it would not come to the next one. No train is made
     * to wait there.
     */
    public static List<Hold> weak(List<Hold> holds, TrackPath track, RideForces train) {
        List<Hold> out = new ArrayList<>();
        for (int i = 0; i < holds.size(); i++) {
            Hold hold = holds.get(i);
            double next = holds.get((i + 1) % holds.size()).stop + (i + 1 == holds.size() ? track.length() : 0);
            if (!hold.always() && !TestRun.restarts(track, train, hold.stop, next)) {
                out.add(hold);
            }
        }
        return out;
    }

    /** The most trains that can go round without ever all waiting for each other. */
    public static int mostTrains(List<Hold> holds) {
        return Math.max(1, Math.min(RideTrack.MOST_TRAINS, holds.size() - 1));
    }
}
