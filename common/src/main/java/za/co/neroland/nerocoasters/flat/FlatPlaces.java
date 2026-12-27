package za.co.neroland.nerocoasters.flat;

import java.util.ArrayList;
import java.util.List;

import za.co.neroland.nerocoasters.physics.RideForces;
import za.co.neroland.nerocoasters.ride.Family.Seat;
import za.co.neroland.nerocoasters.ride.SeatPlaces;
import za.co.neroland.nerocoasters.track.Vec;

/**
 * Where the guests of one cabin are; {@code s} is the second of the ride's program. Plain Java.
 *
 * @param cabin its number, from 0 at the front (at the bottom of a wheel) on, the way the ride turns
 */
public record FlatPlaces(FlatProgram program, int cabin) implements SeatPlaces {

    /** Half the time a wheel's cabin is low enough to get on, in degrees of the wheel, by how far that is on its rim. */
    private static final double DOORWAY = 2.8;
    private static final double SEAT = 0.95;
    private static final double BOB = 0.28;
    private static final int BOBS = 3;
    private static final double EXIT_CLEAR = 1.3;
    private static final double STEP = 0.8;
    private static final int STEPS = 3;

    private Flat flat() {
        return program.flat();
    }

    /** Where the cabin is round the ride, in degrees: on the wheel from its bottom, else from the front. */
    public double angle(double s) {
        return program.turned(s) + 360.0 * cabin / flat().cabins();
    }

    /** The same, Minecraft's way round. */
    private double bearing(double s) {
        return 90.0 * flat().front() + angle(s);
    }

    private Vec outward(double s) {
        return Flat.direction(bearing(s));
    }

    @Override
    public Vec position(double s) {
        Flat flat = flat();
        Vec middle = flat.middle();
        return switch (flat.kind()) {
            case SKY_WHEEL -> {
                double a = Math.toRadians(angle(s));
                yield middle.plus(flat.left().times(Math.sin(a) * flat.reach()))
                        .plus(Vec.UP.times(flat.height() - Math.cos(a) * flat.reach()));
            }
            case DROP_TOWER -> middle.plus(outward(s).times(flat.reach())).plus(Vec.UP.times(SEAT + program.height(s)));
            case STAR_FLYER -> hook(s).minus(up(s).times(Flat.CHAIN[flat.size()]));
            case CAROUSEL -> middle.plus(outward(s).times(flat.reach() - 0.65)).plus(Vec.UP.times(SEAT + 0.55));
        };
    }

    /** Where the chains of a swing are fixed. */
    public Vec hook(double s) {
        return flat().middle().plus(outward(s).times(flat().reach())).plus(Vec.UP.times(hub(s)));
    }

    /** How long the chains of a Star Flyer of this size are, from the hips of its guests up to where they are fixed. */
    public static double chain(int size) {
        return Flat.CHAIN[size];
    }

    /** How high over the ground the arms of a Star Flyer are. */
    public double hub(double s) {
        return Flat.CHAIR + Flat.CHAIN[flat().size()] + program.height(s);
    }

    @Override
    public Vec along(double s) {
        return switch (flat().kind()) {
            case SKY_WHEEL -> flat().ahead();
            case DROP_TOWER -> outward(s);
            case STAR_FLYER, CAROUSEL -> Flat.direction(bearing(s) + 90);
        };
    }

    @Override
    public Vec up(double s) {
        if (flat().kind() != FlatKind.STAR_FLYER) {
            return Vec.UP;
        }
        double lean = program.lean(s);
        return Vec.UP.times(Math.cos(lean)).minus(outward(s).times(Math.sin(lean)));
    }

    @Override
    public double lift(double s, int seat) {
        return flat().kind() != FlatKind.CAROUSEL ? 0
                : BOB * Math.sin(Math.toRadians(program.turned(s) * BOBS + 180 * (cabin + seat) + 90 * cabin));
    }

    @Override
    public List<Seat> layout() {
        return flat().kind().seats();
    }

    @Override
    public double heading(double s, int seat) {
        double front = switch (flat().kind()) {
            case SKY_WHEEL -> 90.0 * flat().front();
            case DROP_TOWER -> bearing(s);
            case STAR_FLYER, CAROUSEL -> bearing(s) + 90;
        };
        return front - seat(seat).turn();
    }

    /** Whether guests can get on or off at {@code s}, as far as the place of the cabin goes. */
    public boolean open(double s) {
        if (!flat().kind().flows()) {
            return s <= 0 || s >= program.seconds();
        }
        double off = Math.abs(Math.IEEEremainder(angle(s), 360));
        return Math.toRadians(off) * flat().reach() < DOORWAY;
    }

    /** On the ground, whatever the cabin does: in front of a wheel, or outside the ride on the cabin's side of it. */
    @Override
    public List<Vec> exits(double s, int seat) {
        Flat flat = flat();
        List<Vec> out = new ArrayList<>();
        boolean wheel = flat.kind() == FlatKind.SKY_WHEEL;
        double clear = wheel ? 1.4 : flat.kind() == FlatKind.DROP_TOWER ? flat.reach() + 1.8 : flat.reach() + EXIT_CLEAR;
        double here = wheel ? 90.0 * flat.front() : bearing(s);
        Vec aside = wheel ? flat.left().times(seat(seat).aside()) : Vec.ZERO;
        for (double turn : wheel ? new double[] {0, 180} : new double[] {0, 45, -45, 90, -90, 180}) {
            for (double further = 0; further <= 1.6; further += STEP) {
                Vec at = flat.middle().plus(Flat.direction(here + turn).times(clear + further)).plus(aside);
                for (int down = 0; down < STEPS; down++) {
                    out.add(at.plus(Vec.UP.times(1.4 - down)));
                }
            }
        }
        return out;
    }

    @Override
    public boolean hangs() {
        return flat().kind().hangs();
    }

    @Override
    public boolean continues(SeatPlaces other) {
        return other instanceof FlatPlaces places && places.cabin == cabin && places.flat().equals(flat());
    }

    @Override
    public SeatPlaces between(SeatPlaces before, double partial) {
        return this;
    }

    /** How fast the seat goes at {@code s}, in blocks a second. */
    public double speed(double s, int seat) {
        return hip(s + 0.05, seat).minus(hip(s - 0.05, seat)).length() / 0.1;
    }

    /** How hard {@code seat} presses on its guest at {@code s}, in their own weight on Earth. */
    public double press(double s, int seat, double gravity) {
        double d = 0.05;
        Vec a = hip(s + d, seat).plus(hip(s - d, seat)).minus(hip(s, seat).times(2)).times(1 / (d * d));
        return a.plus(Vec.UP.times(gravity)).dot(up(s)) / RideForces.EARTH;
    }
}
