package za.co.neroland.nerocoasters.ride;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

import za.co.neroland.nerocoasters.ride.Family.Seat;
import za.co.neroland.nerocoasters.track.TrackPath;
import za.co.neroland.nerocoasters.track.Vec;

/**
 * Where riders are on the cars of one train, on both sides: every seat turned with the track, with the piece of moving
 * track under it, and with the tub of a car that spins. Plain Java.
 *
 * @param phases how far each of {@link TrackPath#movers()} has moved with this train on it, from 0 to 1
 * @param turns  how often the train turned back at the end of a spur; its cars look back along the track when odd
 */
public record CarPlaces(TrackPath track, Family family, Spin spin, double[] phases, int turns)
        implements SeatPlaces {

    /** The nearest place beside a train to get off at, and how far out of a seat it is at least. */
    private static final double BESIDE = 1.6;
    private static final double CLEAR = 1.18;
    private static final double FURTHER = 0.8;
    /** Where to look for a floor: from this far above the hips, down this many blocks. */
    private static final double STEP_UP = 0.4;
    private static final int STEPS = 5;

    public static CarPlaces of(TrackPath track, Family family) {
        return new CarPlaces(track, family, Spin.of(track, family), new double[track.movers().size()], 0);
    }

    /** The same cars with the moving track under them at {@code phases}, on a train that turned back that often. */
    public CarPlaces posed(double[] phases, int turns) {
        return new CarPlaces(track, family, spin, phases, turns);
    }

    /** The moving track {@code partial} of the way from where it was in {@code before} to where it is here. */
    @Override
    public CarPlaces between(SeatPlaces other, double partial) {
        if (!(other instanceof CarPlaces before) || before.track != track || Arrays.equals(before.phases, phases)) {
            return this;
        }
        double[] mixed = new double[phases.length];
        for (int i = 0; i < mixed.length; i++) {
            mixed[i] = before.phases[i] + (phases[i] - before.phases[i]) * partial;
        }
        return posed(mixed, turns);
    }

    /** The number of the piece under a car at {@code s} that is not where it rests, or -1. */
    private int moved(double s) {
        for (int i = 0; i < phases.length; i++) {
            if (phases[i] != 0 && track.movers().get(i).holds(track.onTrack(s))) {
                return i;
            }
        }
        return -1;
    }

    /** The middle of a car at {@code s}, on the centre line of the track. */
    @Override
    public Vec position(double s) {
        int piece = moved(s);
        return piece < 0 ? track.position(s)
                : track.movers().get(piece).place(track.local(s), phases[piece]).plus(track.origin());
    }

    private Vec turned(Vec direction, double s) {
        int piece = moved(s);
        return piece < 0 ? direction : track.movers().get(piece).turn(direction, phases[piece]);
    }

    /** Where the front of a car at {@code s} points; not where it goes when its train runs backwards. */
    @Override
    public Vec along(double s) {
        return turned(track.direction(s), s).times((turns & 1) == 0 ? 1 : -1);
    }

    @Override
    public Vec up(double s) {
        return turned(track.up(s), s);
    }

    @Override
    public List<Seat> layout() {
        return family.seats();
    }

    @Override
    public double twist(double s) {
        return spin.at(s);
    }

    @Override
    public boolean hangs() {
        return family.hangs();
    }

    @Override
    public boolean continues(SeatPlaces other) {
        return other instanceof CarPlaces places && places.track == track;
    }

    /** Counts on over every lap like {@link TrackPath#heading}; it jumps by whole turns where a train turns back. */
    @Override
    public double heading(double s, int seat) {
        int piece = moved(s);
        return track.heading(s) + (piece < 0 ? 0 : track.movers().get(piece).turned(phases[piece])) + 180.0 * turns
                - spin.at(s) - seat(seat).turn();
    }

    /**
     * Where to look for a place to stand for whoever leaves {@code seat} of a car at {@code s}, the best first: on their
     * own side, near the height of the seat, clear of the train. Under a train that hangs there is room as well.
     */
    @Override
    public List<Vec> exits(double s, int seat) {
        Vec along = along(s);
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
        Vec middle = position(s).plus(Vec.UP.times(from.up() + STEP_UP));
        List<Vec> out = new ArrayList<>();
        for (double aside : asides) {
            for (int down = 0; down < STEPS; down++) {
                out.add(middle.plus(left.times(aside)).minus(Vec.UP.times(down)));
            }
        }
        return out;
    }
}
