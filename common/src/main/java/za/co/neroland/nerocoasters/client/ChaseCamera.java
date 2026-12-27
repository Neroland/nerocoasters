package za.co.neroland.nerocoasters.client;

import java.util.ArrayList;
import java.util.List;

import za.co.neroland.nerocoasters.flat.Flat;
import za.co.neroland.nerocoasters.flat.FlatKind;
import za.co.neroland.nerocoasters.ride.CarPlaces;
import za.co.neroland.nerocoasters.ride.Family;
import za.co.neroland.nerocoasters.ride.Family.Seat;
import za.co.neroland.nerocoasters.track.Vec;

/**
 * Where a rider's camera goes when it looks at them from outside. It goes round the rider as they look around, but in
 * the frame of their car, so it is on the same side of the train upright, in a dive and in a loop. It looks over the
 * cars of a train on the track, and past the side of one that hangs under it; whatever car is still in the way brings it
 * closer. Plain Java.
 */
public final class ChaseCamera {

    /** Blocks from the point the camera goes round to the camera. */
    public static final double DISTANCE = 4.5;
    /** The camera keeps this far from every car. */
    static final double MARGIN = 0.25;
    /** The camera goes round a point this far above the rider's eyes, or this far to the side of a hanging rider. */
    private static final double OVER = 0.9;
    private static final double ASIDE = 0.9;
    /** A rider's eyes above their hips. */
    private static final double EYES = 1.62 - CarPlaces.HIP_ABOVE_FEET;
    /** How far above the rider the camera is when they look straight ahead, in degrees; nearly nothing under the track. */
    private static final double ABOVE = 20;
    private static final double ABOVE_HANGING = -4;
    private static final double HIGHEST = 80;
    private static final double HIGHEST_HANGING = 6;
    private static final double LOWEST_HANGING = -35;
    /** How far to the side the camera of a hanging rider goes, in degrees. */
    private static final double SIDEWAYS = 30;
    /** A view turns this much further up or down than the camera can go. */
    private static final double TILT = 25;

    /**
     * One picture.
     *
     * @param eyes  the rider's eyes; for a car that spins, the same height in its middle
     * @param from  what the camera goes round: free of every car, and so is the way from the eyes
     * @param at    where it is
     * @param along what the yaw is counted from
     * @param up    the camera's frame
     * @param yaw   how far it looks to the right of {@code along}, in degrees
     * @param pitch how far it looks down
     */
    public record Shot(Vec eyes, Vec from, Vec at, Vec along, Vec up, double yaw, double pitch) {
    }

    /** A part of a car: blocks ahead of its middle, to either side and above the track's centre line. */
    record Box(double back, double ahead, double beside, double low, double high) {

        /** How far along the way from {@code a} to {@code b} this box is met, 1 or more when it is not. */
        double hit(double[] a, double[] b) {
            double[] low3 = {back - MARGIN, low - MARGIN, -beside - MARGIN};
            double[] high3 = {ahead + MARGIN, high + MARGIN, beside + MARGIN};
            double in = 0;
            double out = 1;
            for (int i = 0; i < 3; i++) {
                double way = b[i] - a[i];
                if (Math.abs(way) < 1.0E-9) {
                    if (a[i] < low3[i] || a[i] > high3[i]) {
                        return 1;
                    }
                    continue;
                }
                double p = (low3[i] - a[i]) / way;
                double q = (high3[i] - a[i]) / way;
                in = Math.max(in, Math.min(p, q));
                out = Math.min(out, Math.max(p, q));
            }
            return in <= out ? in : 1;
        }
    }

    private ChaseCamera() {
    }

    /**
     * The picture of a rider who looks {@code yaw} degrees to the right of their seat's front and {@code pitch} down.
     *
     * @param cars  where every car of the train is along the track, the first one first
     * @param index which of them the rider sits in
     */
    public static Shot of(CarPlaces places, double[] cars, int index, int seat, double yaw, double pitch) {
        Family family = places.family();
        Seat on = places.seat(seat);
        double s = cars[index];
        Vec up = places.up(s);
        Vec ahead = places.along(s);
        Vec left = up.cross(ahead);
        // A tub turns in the picture, not the picture with the tub.
        Vec eyes = places.position(s).plus(up.times(on.up() + EYES));
        if (!family.spins()) {
            eyes = eyes.plus(ahead.times(on.ahead())).plus(left.times(on.aside()));
        }
        Vec from = eyes.plus(family.hangs() ? left.times(Math.signum(on.aside()) * ASIDE) : up.times(over(family, index)));
        double cos = Math.cos(Math.toRadians(yaw));
        double turn = yaw;
        double height;
        double wanted;
        if (family.hangs()) {
            turn += Math.signum(on.aside()) * SIDEWAYS * cos * Math.abs(cos);
            wanted = pitch + ABOVE_HANGING;
            height = Math.max(LOWEST_HANGING, Math.min(HIGHEST_HANGING, wanted));
        } else {
            wanted = pitch + ABOVE;
            height = Math.max(ABOVE * Math.abs(cos), Math.min(HIGHEST, wanted));
        }
        Vec along = ahead.turned(up, Math.toRadians(on.turn()));
        Vec level = along.turned(up, -Math.toRadians(turn));
        double h = Math.toRadians(height);
        Vec at = from.minus(level.times(DISTANCE * Math.cos(h))).plus(up.times(DISTANCE * Math.sin(h)));
        double clear = 1;
        for (int i = 0; i < cars.length; i++) {
            if (i != index) {
                double[] a = inCar(places, cars[i], from);
                double[] b = inCar(places, cars[i], at);
                for (Box box : boxes(family, i == 0)) {
                    clear = Math.min(clear, box.hit(a, b));
                }
            }
        }
        double view = height + Math.max(-TILT, Math.min(TILT, wanted - height));
        return new Shot(eyes, from, from.plus(at.minus(from).times(clear)), along, up, turn, view);
    }

    /**
     * How the camera goes round somebody on a ride without a track.
     *
     * @param turn  how far to the right of what the rider looks at it looks, in degrees
     * @param above how much further down
     * @param away  blocks from the rider's eyes
     */
    record Round(double turn, double above, double away) {
    }

    /** From where both the rider and the ride are seen: never from inside its middle. */
    static Round round(FlatKind kind) {
        return switch (kind) {
            case SKY_WHEEL -> new Round(35, 8, 7.5);
            // They sit with their backs to the mast, so it is seen from the front.
            case DROP_TOWER -> new Round(145, 6, 6);
            case STAR_FLYER -> new Round(40, 10, 6.5);
            case CAROUSEL -> new Round(60, 6, 4.8);
        };
    }

    /** Where the camera of somebody with these {@code eyes} is that looks towards {@code yaw} and {@code pitch}. */
    static Vec outside(Vec eyes, double yaw, double pitch, double away) {
        double down = Math.toRadians(pitch);
        return eyes.minus(Flat.direction(yaw).times(away * Math.cos(down))).plus(Vec.UP.times(away * Math.sin(down)));
    }

    /** How far above the rider's eyes the camera goes round; in and behind the locomotive that is over its roof. */
    private static double over(Family family, int index) {
        return family == Family.MINE_TRAIN && index < 2 ? 2 * OVER : OVER;
    }

    /** A point as a car at {@code s} sees it: ahead, up, left. */
    static double[] inCar(CarPlaces places, double s, Vec point) {
        Vec up = places.up(s);
        Vec ahead = places.along(s);
        Vec way = point.minus(places.position(s));
        return new double[] {way.dot(ahead), way.dot(up), way.dot(up.cross(ahead))};
    }

    /** The room a car and its riders take up: its body, and everybody in it. */
    static List<Box> boxes(Family family, boolean first) {
        double back = 0;
        double front = 0;
        double aside = 0;
        double low = Double.MAX_VALUE;
        double high = -Double.MAX_VALUE;
        for (Seat seat : family.seats()) {
            // A tub may be turned any way.
            double reach = Math.hypot(seat.ahead(), seat.aside());
            back = Math.min(back, family.spins() ? -reach : seat.ahead());
            front = Math.max(front, family.spins() ? reach : seat.ahead());
            aside = Math.max(aside, family.spins() ? reach : Math.abs(seat.aside()));
            low = Math.min(low, seat.up());
            high = Math.max(high, seat.up());
        }
        List<Box> out = new ArrayList<>();
        // Legs are in the body of a car, but hang free under a hanging one.
        out.add(new Box(back - 0.4, front + (family.hangs() ? 0.85 : 0.4), aside + 0.35, low - 0.9, high + 1.3));
        out.add(new Box(-1.35, 1.35, family.hangs() ? 0.8 : Math.max(0.9, aside + 0.35), -0.35, 0.9));
        if (family == Family.MINE_TRAIN && first) {
            // The roof and the chimney of the locomotive.
            out.add(new Box(-1.1, 1.35, 0.9, 0.9, family.room().above() - 0.1));
        }
        return out;
    }
}
