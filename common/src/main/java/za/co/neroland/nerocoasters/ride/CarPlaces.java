package za.co.neroland.nerocoasters.ride;

import java.util.ArrayList;
import java.util.List;

import za.co.neroland.nerocoasters.ride.Family.Seat;
import za.co.neroland.nerocoasters.track.TrackPath;
import za.co.neroland.nerocoasters.track.Vec;

/**
 * Where riders are on the cars of one ride, on both sides: every seat turned with the track, and with the tub of a car
 * that spins. Plain Java.
 */
public record CarPlaces(TrackPath track, Family family, Spin spin) {

    /** A player's hips above the point Minecraft calls their position, while they ride. */
    public static final double HIP_ABOVE_FEET = 0.6;
    /** A sitting player's reach above and below their hips, and to every side. */
    private static final double HEAD = 1.2;
    private static final double SHINS = 0.5;
    private static final double SIDES = 0.4;
    /** The nearest place beside a train to get off at, and how far out of a seat it is at least. */
    private static final double BESIDE = 1.6;
    private static final double CLEAR = 1.18;
    private static final double FURTHER = 0.8;
    /** Where to look for a floor: from this far above the hips, down this many blocks. */
    private static final double STEP_UP = 0.4;
    private static final int STEPS = 5;

    public static CarPlaces of(TrackPath track, Family family) {
        return new CarPlaces(track, family, Spin.of(track, family));
    }

    /** How many riders a car takes. */
    public int seats() {
        return family.seats().size();
    }

    public Seat seat(int number) {
        return family.seats().get(Math.max(0, Math.min(seats() - 1, number)));
    }

    /** To the left of somebody who looks along the track. */
    static Vec left(Vec along, Vec up) {
        return up.cross(along);
    }

    /** Where {@code seat} looks, on a car at {@code s}. */
    public Vec facing(double s, int seat) {
        return track.direction(s).turned(track.up(s), Math.toRadians(spin.at(s) + seat(seat).turn()));
    }

    /** The same as a heading in degrees, counting on over every lap like {@link TrackPath#heading}. */
    public double heading(double s, int seat) {
        return track.heading(s) - spin.at(s) - seat(seat).turn();
    }

    /** The hips of whoever sits in {@code seat} of a car at {@code s}. */
    public Vec hip(double s, int seat) {
        Seat at = seat(seat);
        Vec up = track.up(s);
        Vec along = track.direction(s).turned(up, Math.toRadians(spin.at(s)));
        return track.position(s).plus(along.times(at.ahead())).plus(up.times(at.up())).plus(left(along, up).times(at.aside()));
    }

    /** The lowest and the highest corner of an upright box around everybody in a car at {@code s}, seats taken or not. */
    public Vec[] bounds(double s) {
        Vec low = track.position(s);
        Vec high = low;
        Vec up = track.up(s);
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

    /**
     * Where to look for a place to stand for whoever leaves {@code seat} of a car at {@code s}, the best first: on their
     * own side, near the height of the seat, clear of the train. Under a train that hangs there is room as well.
     */
    public List<Vec> exits(double s, int seat) {
        Vec along = track.direction(s);
        Vec left = new Vec(along.z(), 0, -along.x()).unit();
        Seat from = seat(seat);
        double widest = family.seats().stream().mapToDouble(at -> Math.abs(at.aside())).max().orElse(0);
        double near = Math.max(Math.max(BESIDE, family.room().beside()), widest + CLEAR);
        double side = from.aside() < 0 ? -1 : 1;
        List<Double> asides = new ArrayList<>(List.of(near * side, -near * side, (near + FURTHER) * side,
                -(near + FURTHER) * side));
        if (family.hangs()) {
            asides.add(0.0);
        }
        Vec middle = track.position(s).plus(Vec.UP.times(from.up() + STEP_UP));
        List<Vec> out = new ArrayList<>();
        for (double aside : asides) {
            for (int down = 0; down < STEPS; down++) {
                out.add(middle.plus(left.times(aside)).minus(Vec.UP.times(down)));
            }
        }
        return out;
    }
}
