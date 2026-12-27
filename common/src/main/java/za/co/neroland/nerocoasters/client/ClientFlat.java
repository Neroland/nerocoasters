package za.co.neroland.nerocoasters.client;

import za.co.neroland.nerocoasters.flat.Flat;
import za.co.neroland.nerocoasters.flat.FlatClock;
import za.co.neroland.nerocoasters.flat.FlatPlaces;
import za.co.neroland.nerocoasters.flat.FlatProgram;
import za.co.neroland.nerocoasters.ride.TrainState;

/**
 * How far a flat ride is into its program, on this client: its own clock runs on between two words of the server and
 * eases to what those say. Plain Java.
 */
final class ClientFlat {

    /** Seconds the clock may be off before it jumps, and how much of it stays each tick when it does not. */
    private static final double SNAP = 1.5;
    private static final double EASE = 0.8;
    private static final double BARS = 0.08;

    private final Flat flat;
    private final double share;
    private final FlatClock clock = new FlatClock();
    private FlatProgram program;
    private FlatPlaces[] places;
    private int seed;
    private boolean powered;
    private boolean going;
    private TrainState state = TrainState.NONE;
    private double ease;
    private double before;
    private double now;
    private double barsBefore;
    private double bars;

    /** @param share of Earth's gravity */
    ClientFlat(Flat flat, double share) {
        this.flat = flat;
        this.share = share;
        program(0);
    }

    private void program(int next) {
        seed = next;
        program = new FlatProgram(flat, share, next);
        places = new FlatPlaces[flat.cabins()];
        for (int i = 0; i < places.length; i++) {
            places[i] = new FlatPlaces(program, i);
        }
    }

    boolean is(Flat other, double gravity) {
        return flat.equals(other) && share == gravity;
    }

    /** What the server says. */
    void take(int newSeed, boolean isPowered, boolean isGoing, TrainState isState, double time, double rate) {
        boolean other = newSeed != seed;
        if (other) {
            program(newSeed);
        }
        powered = isPowered;
        going = isGoing;
        state = isState;
        clock.time = time;
        clock.rate = rate;
        ease = now - time;
        if (flat.kind().flows()) {
            ease = Math.IEEEremainder(ease, program.seconds());
        }
        if (other || Math.abs(ease) > SNAP) {
            ease = 0;
            now = time;
            before = time;
        }
    }

    void tick() {
        double all = program.seconds();
        clock.tick(going, program);
        ease = Math.abs(ease) < 0.002 ? 0 : ease * EASE;
        before = now;
        now = clock.time + ease;
        if (flat.kind().flows()) {
            now = now < 0 ? now + all : now >= all ? now - all : now;
            // Once round: the way there still goes forwards.
            before = before - now > all / 2 ? before - all : now - before > all / 2 ? before + all : before;
        } else {
            now = Math.max(0, Math.min(all, now));
        }
        barsBefore = bars;
        bars = state.locked() ? Math.min(1, bars + BARS) : Math.max(0, bars - BARS);
    }

    Flat flat() {
        return flat;
    }

    FlatProgram program() {
        return program;
    }

    /** The places of one cabin. */
    FlatPlaces places(int cabin) {
        return places[Math.max(0, Math.min(places.length - 1, cabin))];
    }

    /** Seconds into the program at the last tick and at this one. */
    double before() {
        return before;
    }

    double now() {
        return now;
    }

    double time(float partial) {
        return before + (now - before) * partial;
    }

    /** How far the bars are shut, from 0 to 1. */
    double bars(float partial) {
        return barsBefore + (bars - barsBefore) * partial;
    }

    boolean powered() {
        return powered;
    }

    TrainState state() {
        return state;
    }

    /** How much of its own speed it moves with, from 0 to 1; 0 while it waits for guests. */
    double rate() {
        return clock.rate;
    }
}
