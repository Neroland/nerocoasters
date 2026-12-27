package za.co.neroland.nerocoasters.physics;

/**
 * What a ride's trains are up against and what drives them. Speeds are in blocks a second.
 *
 * @param gravity    blocks a second per second, 9.81 at home
 * @param cars       cars on a train
 * @param mostCars   the longest train of this kind
 * @param spacing    blocks between two cars
 * @param liftSpeed  how fast the chain runs
 * @param brakeSpeed what brakes slow a train to
 * @param crawl      how fast a train moves through the station
 * @param rolling    rolling resistance as a share of gravity
 * @param drag       air drag per block a second, squared
 */
public record RideForces(double gravity, int cars, int mostCars, double spacing, double liftSpeed, double brakeSpeed, double crawl,
        double rolling, double drag) {

    /** Earth's gravity: one block is one metre. */
    public static final double EARTH = 9.81;

    /** The same train with {@code next} cars. */
    public RideForces withCars(int next) {
        return new RideForces(gravity, next, mostCars, spacing, liftSpeed, brakeSpeed, crawl, rolling, drag);
    }

    /** How quickly things happen where little pulls the train, as a share of what they do on Earth; never above 1. */
    public double pace() {
        return Math.min(1, Math.sqrt(gravity / EARTH));
    }

    /** From the middle of the first car to the middle of the last. */
    public double reach() {
        return (cars - 1) * spacing;
    }
}
