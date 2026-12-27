package za.co.neroland.nerocoasters.ride;

import java.util.List;

import org.jetbrains.annotations.Nullable;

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
    /** Half the length of a row of seats. */
    double LEGS = 0.6;
    /** The least of a direction along an axis that counts as straight along it. */
    double STRAIGHT = 0.995;
    /** How level the side of a car has to be for somebody to be pushed there. */
    double LEVEL = 0.3;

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

    /** Where the front row of a car at {@code s} is, with the seats turned as they are. */
    private Vec front(double s) {
        return along(s).turned(up(s), Math.toRadians(twist(s)));
    }

    /** Whether a car at {@code s} stands upright along the grid, so that {@link #bounds} fits it closely. */
    default boolean square(double s) {
        Vec front = front(s);
        return up(s).y() > STRAIGHT && Math.max(Math.abs(front.x()), Math.abs(front.z())) > STRAIGHT;
    }

    /**
     * How far somebody whose feet are at {@code feet} has to step aside, level, to be clear of a car at {@code s};
     * null when they are not in its way.
     */
    default @Nullable Vec aside(double s, Vec feet, double width, double height) {
        Vec up = up(s);
        Vec front = front(s);
        Vec side = up.cross(front);
        double before = -Double.MAX_VALUE;
        double behind = Double.MAX_VALUE;
        double left = -Double.MAX_VALUE;
        double right = Double.MAX_VALUE;
        double top = -Double.MAX_VALUE;
        double bottom = Double.MAX_VALUE;
        for (int i = 0; i < seats(); i++) {
            Seat seat = seat(i);
            before = Math.max(before, seat.ahead() + LEGS);
            behind = Math.min(behind, seat.ahead() - LEGS);
            left = Math.max(left, seat.aside() + SIDES);
            right = Math.min(right, seat.aside() - SIDES);
            top = Math.max(top, seat.up() + HEAD);
            bottom = Math.min(bottom, seat.up() - SHINS);
        }
        Vec off = feet.plus(Vec.UP.times(height / 2)).minus(position(s));
        double tall = height / 2 * Math.abs(up.y()) + width / 2 * (1 - Math.abs(up.y()));
        double ahead = off.dot(front);
        double raised = off.dot(up);
        double beside = off.dot(side);
        if (ahead > before + width / 2 || ahead < behind - width / 2 || raised > top + tall || raised < bottom - tall
                || beside > left + width / 2 || beside < right - width / 2) {
            return null;
        }
        Vec level = new Vec(side.x(), 0, side.z());
        if (level.length() < LEVEL) {
            return null;
        }
        double way = beside >= (left + right) / 2 ? left + width / 2 - beside : right - width / 2 - beside;
        return level.unit().times(way);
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
