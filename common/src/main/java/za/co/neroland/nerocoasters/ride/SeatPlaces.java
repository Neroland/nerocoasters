package za.co.neroland.nerocoasters.ride;

import java.util.List;

import za.co.neroland.nerocoasters.ride.Family.Seat;
import za.co.neroland.nerocoasters.track.Vec;

/**
 * Where riders are on the cars of a train or the cabins of a flat ride, on both sides. {@code s} says how far a car has
 * come: blocks along a track, or seconds of a flat ride's program. Plain Java.
 */
public interface SeatPlaces {

    /** A player's hips above the point Minecraft calls their position, while they ride. */
    double HIP_ABOVE_FEET = 0.6;
    /** A sitting player's reach above and below their hips, and to every side. */
    double HEAD = 1.2;
    double SHINS = 0.5;
    double SIDES = 0.4;

    /** The point of a car at {@code s} that its seats are measured from. */
    Vec position(double s);

    /** Where the front of a car at {@code s} points. */
    Vec along(double s);

    Vec up(double s);

    /** The seats of every car, the front ones first. */
    List<Seat> layout();

    /** How far a car's seats are turned about {@link #up} from where its front points, in degrees. */
    default double twist(double s) {
        return 0;
    }

    /** How far {@code seat} is above its place by itself, as a mount that bobs. */
    default double lift(double s, int seat) {
        return 0;
    }

    /** Where {@code seat} looks, in degrees that go on counting as it turns round and round. */
    double heading(double s, int seat);

    /**
     * Where to look for a place to stand for whoever leaves {@code seat} of a car at {@code s}, the best first.
     */
    List<Vec> exits(double s, int seat);

    /** Whether riders hang under what carries them. */
    boolean hangs();

    /** Whether {@code s} means the same on {@code other}, so a car can go on from one to the other. */
    boolean continues(SeatPlaces other);

    /** The moving parts {@code partial} of the way from where they were in {@code before} to where they are here. */
    SeatPlaces between(SeatPlaces before, double partial);

    /** How many riders a car takes. */
    default int seats() {
        return layout().size();
    }

    default Seat seat(int number) {
        return layout().get(Math.max(0, Math.min(seats() - 1, number)));
    }

    /** Where {@code seat} looks, on a car at {@code s}. */
    default Vec facing(double s, int seat) {
        return along(s).turned(up(s), Math.toRadians(twist(s) + seat(seat).turn()));
    }

    /** The hips of whoever sits in {@code seat} of a car at {@code s}. */
    default Vec hip(double s, int seat) {
        Seat at = seat(seat);
        Vec up = up(s);
        Vec along = along(s).turned(up, Math.toRadians(twist(s)));
        return position(s).plus(along.times(at.ahead())).plus(up.times(at.up() + lift(s, seat)))
                .plus(up.cross(along).times(at.aside()));
    }

    /** The lowest and the highest corner of an upright box around everybody in a car at {@code s}, seats taken or not. */
    default Vec[] bounds(double s) {
        Vec low = position(s);
        Vec high = low;
        Vec up = up(s);
        for (int i = 0; i < seats(); i++) {
            Vec hip = hip(s, i);
            for (Vec end : new Vec[] {hip.plus(up.times(HEAD)), hip.minus(up.times(SHINS))}) {
                low = new Vec(Math.min(low.x(), end.x()), Math.min(low.y(), end.y()), Math.min(low.z(), end.z()));
                high = new Vec(Math.max(high.x(), end.x()), Math.max(high.y(), end.y()), Math.max(high.z(), end.z()));
            }
        }
        Vec sides = new Vec(SIDES, 0, SIDES);
        return new Vec[] {low.minus(sides), high.plus(sides)};
    }
}
