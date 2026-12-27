package za.co.neroland.nerocoasters.ride;

import org.jetbrains.annotations.Nullable;

/**
 * What a ride looks like: its kind, and the paint on its track, supports and cars.
 *
 * @param track    a dye's number plus one, or 0 for the kind's own colour; the same for the other two
 */
public record Livery(Family family, int track, int supports, int cars) {

    /** A steel coaster in its own colours, which every ride was before there were others. */
    public static final Livery PLAIN = new Livery(Family.STEEL, 0, 0, 0);
    /** How many paints there are, the kind's own included. */
    public static final int PAINTS = 17;

    /** The three things that can be painted. */
    public enum Coat {
        TRACK, SUPPORTS, CARS
    }

    public Livery {
        track = paint(track);
        supports = paint(supports);
        cars = paint(cars);
    }

    private static int paint(int number) {
        return number > 0 && number < PAINTS ? number : 0;
    }

    public static Livery of(Family family) {
        return new Livery(family, 0, 0, 0);
    }

    /** One number for all of it, for saving and sending. A steel coaster in its own colours is 0. */
    public int packed() {
        return family.ordinal() | track << 8 | supports << 16 | cars << 24;
    }

    public static Livery unpacked(int number) {
        return new Livery(Family.byNumber(number & 255), number >> 8 & 255, number >> 16 & 255, number >>> 24);
    }

    /** The same paint on another kind. */
    public Livery with(Family next) {
        return new Livery(next, track, supports, cars);
    }

    /**
     * With the paint of button {@code number} in a picker, which has every paint for the track, then for the supports,
     * then for the cars; null for a number that is none of them.
     */
    public @Nullable Livery pressed(int number) {
        return number < 0 || number >= Coat.values().length * PAINTS ? null
                : painted(Coat.values()[number / PAINTS], number % PAINTS);
    }

    public int paint(Coat coat) {
        return switch (coat) {
            case TRACK -> track;
            case SUPPORTS -> supports;
            case CARS -> cars;
        };
    }

    public Livery painted(Coat coat, int paint) {
        return new Livery(family, coat == Coat.TRACK ? paint : track, coat == Coat.SUPPORTS ? paint : supports,
                coat == Coat.CARS ? paint : cars);
    }
}
