package za.co.neroland.nerocoasters.flat;

import za.co.neroland.nerocoasters.physics.RideForces;

/**
 * What a flat ride does, second by second, from the bars closing to the bars opening. Where everything is follows from
 * the time alone, so the server and every client agree about it. A wheel's program is one turn, over and over. Plain
 * Java, immutable.
 */
public final class FlatProgram {

    /** Planets with less gravity than this feel like this one, or a drop would take minutes. */
    private static final double LEAST_GRAVITY = 2;
    private static final double RISING = 3.5;
    /** How hard the magnets of a Drop Tower brake, and how high over its place it then stands. */
    private static final double BRAKING = 25;
    private static final double LOW = 1.5;
    private static final double SETTLING = 2.5;
    /** The way of a Drop Tower ends this far under the top of its mast. */
    private static final double HEADROOM = 4;
    private static final double RIM = 1.1;
    private static final double BARS = 1;

    private final Flat flat;
    private final double gravity;
    private final double seconds;
    /** Turning: when it starts, how long it takes to come up to speed, how long it turns, and how fast. */
    private double from;
    private double ramp;
    private double turning;
    private double spin;
    /** Rising: how high, how long it takes, and for a drop when it is let go, where it is braked and how fast it is then. */
    private double high;
    private double rising;
    private double let;
    private double brake;
    private double fastest;

    /**
     * @param share of Earth's gravity
     * @param seed  any number; how long a Drop Tower waits at the top depends on it
     */
    public FlatProgram(Flat flat, double share, int seed) {
        this.flat = flat;
        this.gravity = Math.max(LEAST_GRAVITY, RideForces.EARTH * share);
        this.seconds = switch (flat.kind()) {
            case SKY_WHEEL -> 2 * Math.PI * flat.reach() / RIM;
            case DROP_TOWER -> drop(seed);
            case STAR_FLYER -> fly();
            case CAROUSEL -> spin(1, 5, 44, 3.2 / flat.reach()) + 1;
        };
    }

    private double drop(int seed) {
        high = flat.height() - HEADROOM;
        rising = high / RISING + 1;
        let = BARS + rising + 2 + Math.floorMod(seed * 7919L, 200) / 100.0;
        brake = (gravity * high + BRAKING * LOW) / (gravity + BRAKING);
        fastest = Math.sqrt(2 * gravity * (high - brake));
        return let + fastest / gravity + fastest / BRAKING + SETTLING;
    }

    private double fly() {
        double chain = Flat.CHAIN[flat.size()];
        high = flat.height() - chain - Flat.CHAIR - 1;
        rising = 6 + high / 4;
        double around = Math.sqrt(gravity * Math.tan(Flat.LEAN) / (flat.reach() + chain * Math.sin(Flat.LEAN)));
        return spin(BARS + 3, 7, 2 * rising + 14, around) + 4;
    }

    /** Turns {@code wanted} seconds, a little more or less so that it ends where it began; when that is. */
    private double spin(double start, double up, double wanted, double speed) {
        from = start;
        ramp = up;
        spin = speed;
        double turns = Math.max(1, Math.rint((wanted - up) * speed / (2 * Math.PI)));
        turning = turns * 2 * Math.PI / speed + up;
        return from + turning;
    }

    public Flat flat() {
        return flat;
    }

    /** How long it takes. */
    public double seconds() {
        return seconds;
    }

    /** How far everything has turned after {@code t} seconds, in degrees, Minecraft's way round. */
    public double turned(double t) {
        if (flat.kind() == FlatKind.SKY_WHEEL) {
            return 360 * t / seconds;
        }
        double x = Math.max(0, Math.min(turning, t - from));
        double done;
        if (turning == 0) {
            done = 0;
        } else if (x < ramp) {
            done = x * x / (2 * ramp);
        } else if (x <= turning - ramp) {
            done = x - ramp / 2;
        } else {
            double left = turning - x;
            done = turning - ramp - left * left / (2 * ramp);
        }
        return Math.toDegrees(done * spin);
    }

    /** How fast it turns, in radians a second. */
    public double turningAt(double t) {
        if (flat.kind() == FlatKind.SKY_WHEEL) {
            return 2 * Math.PI / seconds;
        }
        double x = t - from;
        return x <= 0 || x >= turning ? 0 : spin * Math.min(1, Math.min(x, turning - x) / ramp);
    }

    /** How far the carriage is above where guests get on. */
    public double height(double t) {
        if (flat.kind() == FlatKind.STAR_FLYER) {
            return high * smooth((t - BARS) / rising) * smooth((seconds - BARS - t) / rising);
        }
        if (flat.kind() != FlatKind.DROP_TOWER) {
            return 0;
        }
        if (t < let) {
            return high * smooth((t - BARS) / rising);
        }
        double x = t - let;
        double fall = fastest / gravity;
        if (x < fall) {
            return high - gravity * x * x / 2;
        }
        double left = fall + fastest / BRAKING - x;
        return left > 0 ? LOW + BRAKING * left * left / 2 : LOW * (1 - smooth((-left - 0.4) / (SETTLING - 0.8)));
    }

    /** How far the chains of a Star Flyer lean out, in radians. */
    public double lean(double t) {
        double w = turningAt(t);
        double chain = Flat.CHAIN[flat.size()];
        double lean = 0;
        for (int i = 0; i < 24; i++) {
            lean = (lean + Math.atan(w * w * (flat.reach() + chain * Math.sin(lean)) / gravity)) / 2;
        }
        return lean;
    }

    /** Whether it falls at {@code t}: nothing can hold it then, no power is needed, and the magnets catch it. */
    public boolean falling(double t) {
        return flat.kind() == FlatKind.DROP_TOWER && t >= let && t < let + fastest / gravity + fastest / BRAKING;
    }

    private static double smooth(double x) {
        double c = Math.max(0, Math.min(1, x));
        return c * c * (3 - 2 * c);
    }
}
