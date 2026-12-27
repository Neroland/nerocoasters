package za.co.neroland.nerocoasters.menu;

import java.util.List;

import za.co.neroland.nerocoasters.physics.RideForces;
import za.co.neroland.nerocoasters.ride.Hold;
import za.co.neroland.nerocoasters.ride.RideTrack;
import za.co.neroland.nerocoasters.ride.Traffic;
import za.co.neroland.nerocoasters.ride.TrainState;
import za.co.neroland.nerocoasters.track.Section;
import za.co.neroland.nerocoasters.track.TrackPath;

/** How the Control Desk's menu carries the ride's blocks and trains: one 16-bit number for each. */
public final class DeskTrains {

    /** The most blocks shown; a longer ride shows its first ones. */
    public static final int BLOCKS = 16;
    /** Places a block starts at are sent as a share of this. */
    public static final int LAP = 1000;
    private static final int KINDS = 32;
    /** The places a train is shown at along the line. */
    private static final int SPOTS = 200;
    private static final int STATES = 8;

    /** Where trains wait for each other. {@code at} is from 0 to {@link #LAP}. */
    public record Block(int at, Section kind) {
    }

    /** One train: the block it is at or comes to, from 1, and the middle of it from 0 to {@link #LAP}. */
    public record Train(TrainState state, int block, int at) {
    }

    private DeskTrains() {
    }

    static int block(double at, double length, Section kind) {
        return share(at, length, LAP) * KINDS + kind.ordinal();
    }

    /** The other way round. */
    public static Block block(int sent) {
        return new Block(sent / KINDS, Section.byNumber(sent % KINDS));
    }

    static int train(TrainState state, int block, double at, double length) {
        int spot = Math.min(SPOTS - 1, share(at, length, SPOTS));
        return 1 + state.ordinal() + STATES * (Math.min(BLOCKS - 1, Math.max(0, block)) + BLOCKS * spot);
    }

    /** The other way round. */
    public static Train train(int sent) {
        int rest = (sent - 1) / STATES;
        return new Train(TrainState.byNumber((sent - 1) % STATES), 1 + rest % BLOCKS, rest / BLOCKS * LAP / SPOTS);
    }

    private static int share(double at, double length, int whole) {
        return length <= 0 ? 0 : (int) Math.max(0, Math.min(whole, at * whole / length));
    }

    /** Fills in the blocks and the trains of a ride that runs. */
    static void read(int[] out, RideTrack track, Traffic traffic) {
        TrackPath path = track.path();
        List<Hold> holds = track.holds();
        out[DeskMenu.BLOCK_COUNT] = Math.min(BLOCKS, holds.size());
        for (int i = 0; i < out[DeskMenu.BLOCK_COUNT]; i++) {
            Hold hold = holds.get(i);
            out[DeskMenu.BLOCK + i] = block(path.onTrack(hold.stop()), path.length(), hold.kind());
        }
        out[DeskMenu.TRANSFER] = path.movers().stream().anyMatch(mover -> mover.kind() == Section.TRANSFER) ? 1 : 0;
        if (traffic == null) {
            return;
        }
        List<Traffic.Train> away = traffic.away();
        out[DeskMenu.STORED] = away.size();
        out[DeskMenu.STORING] = traffic.storing() ? 1 : 0;
        traffic.trains().forEach(train -> put(out, track, traffic, train));
        away.forEach(train -> put(out, track, traffic, train));
    }

    private static void put(int[] out, RideTrack track, Traffic traffic, Traffic.Train train) {
        int slot = 0;
        while (slot < RideTrack.MOST_TRAINS && out[DeskMenu.TRAIN + slot] != 0) {
            slot++;
        }
        if (slot < RideTrack.MOST_TRAINS) {
            RideForces forces = track.forces();
            double middle = track.path().onTrack(train.motion().distance - forces.reach() / 2);
            out[DeskMenu.TRAIN + slot] = train(train.state(), track.holds().indexOf(traffic.hold(train)), middle,
                    track.path().length());
        }
    }
}
