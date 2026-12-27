package za.co.neroland.nerocoasters.flat;

import java.util.List;

import za.co.neroland.nerocoasters.physics.Rating;
import za.co.neroland.nerocoasters.ride.Family.Seat;

/**
 * The rides without a track, and their three sizes. Plain Java, used on both sides. Saved by number, so append only.
 */
public enum FlatKind {

    /** Cabins on a big slow wheel. {@code reach} is the wheel's radius, {@code height} that of its hub. */
    SKY_WHEEL("sky_wheel", 30, new double[] {7, 10, 14}, new double[] {9.5, 12.5, 16.5}, new int[] {8, 12, 16},
            List.of(new Seat(0.6, -1.45, 0.42, 180), new Seat(0.6, -1.45, -0.42, 180),
                    new Seat(-0.6, -1.45, 0.42, 0), new Seat(-0.6, -1.45, -0.42, 0)),
            new Rating(3.4, 1.2, 0.6)),
    /** Four rows of seats round a mast that rise and are let go. */
    DROP_TOWER("drop_tower", 60, new double[] {2.2, 2.2, 2.2}, new double[] {20, 32, 48}, new int[] {4, 4, 4},
            List.of(new Seat(0.45, 0, 1.26, 0), new Seat(0.45, 0, 0.42, 0),
                    new Seat(0.45, 0, -0.42, 0), new Seat(0.45, 0, -1.26, 0)),
            new Rating(6.6, 6.8, 2.6)),
    /** Double swings on chains that fly round a mast. {@code reach} is where the chains are fixed. */
    STAR_FLYER("star_flyer", 45, new double[] {2.6, 3.0, 3.4}, new double[] {16, 28, 44}, new int[] {8, 10, 12},
            List.of(new Seat(0, 0, 0.42, 0), new Seat(0, 0, -0.42, 0)),
            new Rating(5.8, 4.2, 3.4)),
    /** Pairs of mounts that go round and up and down. {@code reach} is where the outer mounts are. */
    CAROUSEL("carousel", 20, new double[] {4, 5, 6}, new double[] {5, 5, 5}, new int[] {6, 8, 10},
            List.of(new Seat(0, 0, 0.65, 0), new Seat(0, 0, -0.65, 0)),
            new Rating(2.6, 0.8, 1.0));

    public static final int SIZES = 3;

    private static final FlatKind[] ALL = values();

    private final String id;
    private final int cost;
    private final double[] reach;
    private final double[] height;
    private final int[] cabins;
    private final List<Seat> seats;
    private final Rating rating;

    FlatKind(String id, int cost, double[] reach, double[] height, int[] cabins, List<Seat> seats, Rating rating) {
        this.id = id;
        this.cost = cost;
        this.reach = reach;
        this.height = height;
        this.cabins = cabins;
        this.seats = seats;
        this.rating = rating;
    }

    /** The kind with this number; the wheel for a number this version does not know. */
    public static FlatKind byNumber(int number) {
        return number >= 0 && number < ALL.length ? ALL[number] : SKY_WHEEL;
    }

    /** What its base block and its texts are named after. */
    public String id() {
        return id;
    }

    /** Energy for every tick it runs. */
    public int cost() {
        return cost;
    }

    public double reach(int size) {
        return reach[size];
    }

    /** How high it is: its mast, or the hub of the wheel. */
    public double height(int size) {
        return height[size];
    }

    public int cabins(int size) {
        return cabins[size];
    }

    /** The seats of one cabin. */
    public List<Seat> seats() {
        return seats;
    }

    /** How the ride of this size feels: the bigger, the more so. */
    public Rating rating(int size) {
        double more = 0.85 + 0.15 * size;
        return new Rating(rating.excitement() * more, rating.intensity() * more, rating.nausea() * more);
    }

    /** Whether guests get on one cabin after the other while it turns, not all at once. */
    public boolean flows() {
        return this == SKY_WHEEL;
    }

    /** Whether guests hang on chains or under a rim. */
    public boolean hangs() {
        return this == SKY_WHEEL || this == STAR_FLYER;
    }
}
