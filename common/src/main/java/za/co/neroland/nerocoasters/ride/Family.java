package za.co.neroland.nerocoasters.ride;

import java.util.List;

import za.co.neroland.nerocoasters.physics.RideForces;

/**
 * The kinds of coaster: what each is made of, how its trains run, where riders sit and what its track may do. Plain
 * Java, used on both sides. Saved by number, so append only.
 */
public enum Family {

    STEEL("steel", Material.STEEL, 8, new Run(3.0, 5.0, 0.010, 0.00055), new Limits(true, 128, 5.5, -2.0, 1.8),
            new Room(1.6, 3.0, 0.35), pairs(0.62, 0.42)),
    MINE_TRAIN("mine_train", Material.TIMBER, 6, new Run(2.8, 3.5, 0.013, 0.00090), new Limits(false, 24, 4.0, -1.0, 1.6),
            new Room(1.6, 3.0, 0.35), pairs(0.62, 0.42)),
    TIMBER("timber", Material.TIMBER, 7, new Run(2.8, 4.0, 0.012, 0.00070), new Limits(false, 64, 5.0, -1.8, 1.6),
            new Room(1.6, 3.0, 0.35), pairs(0.62, 0.42)),
    SPINNER("spinner", Material.STEEL, 4, new Run(3.4, 4.0, 0.011, 0.00070), new Limits(false, 40, 4.5, -1.2, 2.0),
            new Room(1.8, 3.0, 0.35), List.of(new Seat(0.55, 0.62, 0.42, 0), new Seat(0.55, 0.62, -0.42, 0),
                    new Seat(-0.55, 0.62, 0.42, 180), new Seat(-0.55, 0.62, -0.42, 180))),
    INVERTED("inverted", Material.ALLOY, 8, new Run(3.0, 5.0, 0.010, 0.00060), new Limits(true, 128, 5.5, -1.5, 1.8),
            new Room(1.6, 0.9, 3.2), pairs(-1.9, 0.48)),
    WING("wing", Material.ALLOY, 8, new Run(3.0, 5.0, 0.010, 0.00065), new Limits(true, 128, 5.0, -1.5, 1.8),
            new Room(2.7, 2.6, 1.2), List.of(new Seat(0, 0.15, 1.2, 0), new Seat(0, 0.15, -1.2, 0),
                    new Seat(0, 0.15, 1.95, 0), new Seat(0, 0.15, -1.95, 0))),
    SINGLE_RAIL("single_rail", Material.ALLOY, 8, new Run(2.8, 5.5, 0.008, 0.00040), new Limits(true, 96, 5.5, -2.5, 2.2),
            new Room(1.1, 3.0, 0.35), List.of(new Seat(0.6, 0.55, 0, 0), new Seat(-0.7, 0.55, 0, 0))),
    MAG("mag", Material.STARSTEEL, 8, new Run(3.2, 8.0, 0.002, 0.00038), new Limits(true, 200, 6.0, -2.5, 2.2),
            new Room(1.6, 3.0, 0.35), pairs(0.66, 0.42));

    /** The most seats any car has. */
    public static final int MOST_SEATS = 4;

    /**
     * Where one rider's hips are on a car, turned with the track.
     *
     * @param ahead blocks in front of the car's middle
     * @param up    blocks above the track's centre line
     * @param aside blocks to the rider's left of it
     * @param turn  degrees the seat is turned from looking ahead
     */
    public record Seat(double ahead, double up, double aside, double turn) {
    }

    /**
     * What the track of this kind may do.
     *
     * @param inverts   whether riders may go upside down
     * @param tallest   blocks from its lowest to its highest point
     * @param mostSeat  hardest press into the seat, in riders' weight
     * @param leastSeat hardest pull out of it
     * @param mostSide  hardest push to the side
     */
    public record Limits(boolean inverts, int tallest, double mostSeat, double leastSeat, double mostSide) {
    }

    /** The space a passing train needs around the track's centre line, in blocks. */
    public record Room(double beside, double above, double below) {
    }

    private record Run(double spacing, double liftSpeed, double rolling, double drag) {
    }

    private static final Family[] ALL = values();

    private final String id;
    private final Material material;
    private final int mostCars;
    private final Run run;
    private final Limits limits;
    private final Room room;
    private final List<Seat> seats;

    Family(String id, Material material, int mostCars, Run run, Limits limits, Room room, List<Seat> seats) {
        this.id = id;
        this.material = material;
        this.mostCars = mostCars;
        this.run = run;
        this.limits = limits;
        this.room = room;
        this.seats = seats;
    }

    /** Two rows of two looking ahead. */
    private static List<Seat> pairs(double up, double aside) {
        return List.of(new Seat(0.45, up, aside, 0), new Seat(0.45, up, -aside, 0),
                new Seat(-0.75, up, aside, 0), new Seat(-0.75, up, -aside, 0));
    }

    /** The family with this number; steel for a number this version does not know. */
    public static Family byNumber(int number) {
        return number >= 0 && number < ALL.length ? ALL[number] : STEEL;
    }

    /** What its car item, its texts and its sounds are named after: {@code <id>_car}. */
    public String id() {
        return id;
    }

    public Material material() {
        return material;
    }

    public int mostCars() {
        return mostCars;
    }

    public Limits limits() {
        return limits;
    }

    public Room room() {
        return room;
    }

    /** Its seats, the front ones first. */
    public List<Seat> seats() {
        return seats;
    }

    /** Whether riders hang under the track, so its supports stand beside it and reach over. */
    public boolean hangs() {
        return this == INVERTED;
    }

    /** Whether its cars turn freely as they go. */
    public boolean spins() {
        return this == SPINNER;
    }

    /** A train of {@code cars} on a world with {@code share} of Earth's gravity. */
    public RideForces forces(double share, int cars) {
        return new RideForces(RideForces.EARTH * share, Math.max(1, Math.min(mostCars, cars)), mostCars, run.spacing, run.liftSpeed,
                3.2, 3.0, run.rolling, run.drag);
    }
}
