package za.co.neroland.nerocoasters.client;

import za.co.neroland.nerocoasters.network.RidePayloads.CartSync;
import za.co.neroland.nerocoasters.ride.CartState;

/** The Builder Cart of a ride as this client knows it. */
public final class ClientCart {

    private static final double SNAP = 6;
    private static final double EASE = 0.8;
    /** Ticks the crane takes to fetch a piece, set it down and turn back. */
    static final int SWING = 40;

    private CartSync sync;
    private double at;
    private double ease;
    private double before;
    private double now;
    private int swing;
    private int ticks;

    ClientCart(CartSync sync) {
        this.sync = sync;
        at = sync.distance();
        before = at;
        now = at;
    }

    void take(CartSync next) {
        sync = next;
        at = next.distance();
        ease = now - at;
        if (Math.abs(ease) > SNAP) {
            ease = 0;
            now = at;
            before = at;
        }
    }

    void tick() {
        ticks++;
        before = now;
        double left = sync.goal() - at;
        at += Math.signum(left) * Math.min(Math.abs(left), Math.abs(sync.speed()) / 20);
        ease = Math.abs(ease) < 0.002 ? 0 : ease * EASE;
        now = at + ease;
        // The crane finishes its turn before it rests.
        if (working() || swing % SWING != 0) {
            swing++;
        }
    }

    CartState state() {
        return sync.state();
    }

    boolean working() {
        return sync.state() == CartState.BUILDING || sync.state() == CartState.REPAIRING;
    }

    /** Where the cart is along the track. */
    double distance(float partial) {
        return before + (now - before) * partial;
    }

    boolean lit() {
        return sync.state() != CartState.DOCKED && ticks % 16 < 8;
    }

    /** How far the crane is turned from straight ahead, in degrees; at rest it lies over the rack. */
    double crane(float partial) {
        return turned(swing % SWING + (swing % SWING != 0 || working() ? partial : 0));
    }

    /** Whether a piece of track hangs from the crane. */
    boolean loaded() {
        int at = swing % SWING;
        return at > 0 && at < SWING / 2;
    }

    /** The crane over a swing: ahead by a third, there until just past the middle, then back. */
    static double turned(double tick) {
        double third = SWING * 0.35;
        double back = SWING * 0.55;
        double share = tick < third ? tick / third : tick < back ? 1 : 1 - (tick - back) / (SWING - back);
        share = Math.max(0, Math.min(1, share));
        return 165 * (1 - share * share * (3 - 2 * share));
    }
}
