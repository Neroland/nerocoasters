package za.co.neroland.nerocoasters.server;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;

import org.jetbrains.annotations.Nullable;

import za.co.neroland.nerocoasters.entity.CarEntity;
import za.co.neroland.nerocoasters.ride.RideTrack;
import za.co.neroland.nerocoasters.track.Vec;

/** The point of track that a Track Sensor or a Ride Camera looks at, and the train that is over it. */
public final class TrackEye {

    /** How far away the track may be. */
    public static final double REACH = 6;
    private static final int LOOK_EVERY = 40;
    /** The speed that gives the strongest comparator signal, in blocks a second. */
    private static final double FASTEST = 45;

    private @Nullable RideRun run;
    private @Nullable RideTrack track;
    private double at;
    private int clock;

    /** The comparator signal for a train at {@code speed} blocks a second. */
    public static int strength(double speed) {
        return 1 + (int) Math.round(14 * Math.min(1, speed / FASTEST));
    }

    /** Finds the track again when there is none or it changed, and now and then because another may be nearer. */
    public void look(ServerLevel level, BlockPos pos) {
        boolean lost = run != null && (run.track() != track || RideServer.run(level, run.ride()) != run);
        if (!lost && clock++ % LOOK_EVERY != 0) {
            return;
        }
        run = null;
        track = null;
        Vec from = new Vec(pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5);
        double reach = REACH;
        for (RideRun other : RideServer.runs(level)) {
            double s = other.nearest(from, reach);
            if (!Double.isNaN(s)) {
                run = other;
                track = other.track();
                at = s;
                reach = track.path().position(s).minus(from).length();
            }
        }
    }

    /** The number of the train over the point, or -1. */
    public int passing() {
        return run == null || run.trains() == null ? -1 : run.trains().over(at);
    }

    /** How fast train {@code number} passes, in blocks a second. */
    public double speed(int number) {
        return run == null || run.trains() == null ? 0 : Math.abs(run.trains().speedOf(number));
    }

    /** Takes the photo of everybody in train {@code number}. */
    public void shoot(ServerLevel level, int number) {
        if (run != null && track != null && run.trains() != null) {
            for (CarEntity car : run.trains().cars(number)) {
                PhotoBook.shoot(level, run.ride(), track, car, run.trains().speedOf(number));
            }
        }
    }
}
