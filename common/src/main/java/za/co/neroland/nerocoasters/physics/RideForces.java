package za.co.neroland.nerocoasters.physics;

/**
 * What a ride's trains are up against and what drives them. Speeds are in blocks a second.
 *
 * @param gravity    blocks a second per second, 9.81 at home
 * @param cars       cars on a train
 * @param spacing    blocks between two cars
 * @param liftSpeed  how fast the chain runs
 * @param brakeSpeed what brakes slow a train to
 * @param crawl      how fast a train moves through the station
 */
public record RideForces(double gravity, int cars, double spacing, double liftSpeed, double brakeSpeed, double crawl) {

    /** Earth's gravity: one block is one metre. */
    public static final double EARTH = 9.81;
    /** Rolling resistance as a share of gravity. */
    static final double ROLLING = 0.010;
    /** Air drag per block a second, squared. */
    static final double DRAG = 0.00055;

    /** A standard steel train on a world with {@code share} of Earth's gravity. */
    public static RideForces steel(double share, int cars) {
        return new RideForces(EARTH * share, cars, 3.0, 5.0, 3.2, 3.0);
    }

    /** From the middle of the first car to the middle of the last. */
    public double reach() {
        return (cars - 1) * spacing;
    }
}
