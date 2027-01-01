package za.co.neroland.nerocoasters.server;

import java.util.ArrayList;
import java.util.List;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;

import org.jetbrains.annotations.Nullable;

import za.co.neroland.nerocoasters.entity.CarEntity;
import za.co.neroland.nerocoasters.flat.Flat;
import za.co.neroland.nerocoasters.flat.FlatClock;
import za.co.neroland.nerocoasters.flat.FlatPlaces;
import za.co.neroland.nerocoasters.flat.FlatProgram;
import za.co.neroland.nerocoasters.network.RidePayloads;
import za.co.neroland.nerocoasters.physics.RideForces;
import za.co.neroland.nerocoasters.progression.CoasterMilestones;
import za.co.neroland.nerocoasters.progression.GuestCount;
import za.co.neroland.nerocoasters.progression.RideDeeds;
import za.co.neroland.nerocoasters.ride.Dispatch;
import za.co.neroland.nerocoasters.ride.Guide;
import za.co.neroland.nerocoasters.ride.Ride;
import za.co.neroland.nerocoasters.ride.RideStore;
import za.co.neroland.nerocoasters.ride.TrainState;
import za.co.neroland.nerocoasters.track.Vec;

/**
 * A flat ride while somebody is near: its program, what it costs, and its cabins in the world. A wheel takes guests on
 * one cabin after the other as it turns; the others take everybody on, run once and let them off. Memory only.
 */
final class FlatRun implements Runner {

    /** What must be stored before a ride that ran dry starts again. */
    private static final int ENOUGH = 2000;

    private final ServerLevel level;
    private final Ride ride;
    private final Flat flat;
    private final boolean flows;
    private final double share;
    private final FlatClock clock = new FlatClock();
    /** The cabins that are in the world; null where one is not. */
    private final List<@Nullable CarEntity> cabins = new ArrayList<>();
    private final List<FlatPlaces> places = new ArrayList<>();
    /** The cabins of a wheel whose guests have paid and not come round yet. */
    private final boolean[] out;
    private FlatProgram program;
    private int seed;
    /** Whether it runs its program, or the wheel is to turn. */
    private boolean going;
    /** Seconds a wheel turns whoever is on it. */
    private double owed;
    /** Whether this is the empty run that opens the ride again after a repair. */
    private boolean lap;
    private int waited;
    private boolean powered;
    private boolean held;
    private boolean changed = true;

    FlatRun(ServerLevel level, Ride ride, Flat flat, double share, List<RidePower.Inlet> inlets) {
        this.level = level;
        this.ride = ride;
        this.flat = flat;
        this.flows = flat.kind().flows();
        this.share = share;
        this.out = new boolean[flat.cabins()];
        this.powered = ride.show() || RidePower.stored(inlets) >= flat.kind().cost();
        this.program = plan(0);
        for (int i = 0; i < flat.cabins(); i++) {
            cabins.add(null);
        }
    }

    /** Sets up the program for {@code next}. */
    private FlatProgram plan(int next) {
        seed = next;
        program = new FlatProgram(flat, share, next);
        places.clear();
        for (int i = 0; i < flat.cabins(); i++) {
            places.add(new FlatPlaces(program, i));
        }
        return program;
    }

    @Override
    public boolean powered() {
        return powered;
    }

    @Override
    public TrainState state() {
        if (!going && clock.rate == 0) {
            return TrainState.BOARDING;
        }
        return held ? TrainState.STOPPED : powered ? TrainState.RUNNING : TrainState.NO_POWER;
    }

    @Override
    public double speed() {
        double most = 0;
        for (int i = 0; clock.rate > 0 && i < flat.kind().seats().size(); i++) {
            most = Math.max(most, places.get(0).speed(clock.time, i) * clock.rate);
        }
        return most;
    }

    @Override
    public int riders() {
        int count = 0;
        for (int i = 0; i < cabins.size(); i++) {
            count += players(i).size();
        }
        return count;
    }

    private static int aboard(@Nullable CarEntity car) {
        return car == null ? 0 : car.getPassengers().size();
    }

    private int aboard() {
        int count = 0;
        for (CarEntity car : cabins) {
            count += aboard(car);
        }
        return count;
    }

    private List<ServerPlayer> players(int cabin) {
        List<ServerPlayer> found = new ArrayList<>();
        CarEntity car = cabins.get(cabin);
        if (car != null) {
            for (Entity rider : car.getPassengers()) {
                if (rider instanceof ServerPlayer player) {
                    found.add(player);
                }
            }
        }
        return found;
    }

    /** Whether guests can get on and off cabin {@code number} now. */
    private boolean open(int number) {
        return !lap && (flows ? places.get(number).open(clock.time) : !going);
    }

    @Override
    public boolean busy() {
        for (int i = 0; i < cabins.size(); i++) {
            if (!open(i) && !players(i).isEmpty()) {
                return true;
            }
        }
        return false;
    }

    @Override
    public boolean ready() {
        return !going;
    }

    @Override
    public boolean send() {
        if (going) {
            return false;
        }
        if (flows) {
            owed = program.seconds();
            return true;
        }
        return depart(true);
    }

    @Override
    public boolean over() {
        return false;
    }

    @Override
    public void tick(List<RidePower.Inlet> inlets, boolean hold, boolean fit) {
        power(inlets, hold);
        if (held != hold) {
            held = hold;
            changed = true;
        }
        if (!held && powered) {
            reopening();
            if (flows) {
                turn();
            } else {
                dispatch();
            }
        }
        double before = clock.time;
        clock.tick(going && powered && !held, program);
        if (flows) {
            owed = Math.max(0, owed - clock.rate / 20);
            round(before);
        } else if (going && clock.time >= program.seconds()) {
            arrive();
        }
        if (lap && !going && owed == 0) {
            reopened();
        }
        place();
        if (powered && !held && ride.open() && !lap) {
            List<CarEntity> free = new ArrayList<>();
            for (int i = 0; i < cabins.size(); i++) {
                if (cabins.get(i) != null && open(i)) {
                    free.add(cabins.get(i));
                }
            }
            MobRiders.look(level, ride, free);
        }
    }

    // ---- when it runs -----------------------------------------------------------------------------------------

    /** After a repair one empty run opens the ride again. */
    private void reopening() {
        if (!ride.works().reopen() || lap) {
            return;
        }
        if (ride.open()) {
            RideStore.get(level).setWorks(ride, ride.works().withReopen(false));
        } else if (!going && riders() == 0) {
            cabins.forEach(FlatRun::mobsOff);
            if (flows) {
                owed = program.seconds();
                lap = true;
            } else {
                lap = depart(true);
            }
        }
    }

    private void reopened() {
        lap = false;
        changed = true;
        if (!ride.works().reopen()) {
            // Somebody opened or closed it by hand in the meantime.
            return;
        }
        RideStore store = RideStore.get(level);
        store.setWorks(ride, ride.works().withReopen(false));
        store.setOpen(ride, true);
    }

    /** Whether the wheel has a reason to turn: guests, a park that wants it to, or no cabin at the platform. */
    private void turn() {
        boolean always = ride.dispatch() == Dispatch.NON_STOP || ride.dispatch() == Dispatch.TIMER;
        waited = aboard() > 0 ? waited + 1 : 0;
        boolean wanted = owed > 0 || ride.open() && (always || waited >= Guide.WAIT_FULL) || carrying();
        if (!wanted) {
            if (!ride.open()) {
                setDown();
            }
            wanted = places.stream().noneMatch(cabin -> cabin.open(clock.time));
        }
        if (wanted != going) {
            going = wanted;
            changed = true;
        }
    }

    /** Whether somebody sits in a cabin they cannot get out of now. */
    private boolean carrying() {
        for (int i = 0; i < cabins.size(); i++) {
            if (!open(i) && aboard(cabins.get(i)) > 0) {
                return true;
            }
        }
        return false;
    }

    /** A wheel that closed stands still at the platform: whoever came back there gets off. */
    private void setDown() {
        for (int i = 0; i < cabins.size(); i++) {
            if (out[i] && open(i)) {
                out[i] = false;
                leave(i);
            }
        }
    }

    /** Guests of a wheel pay when their cabin leaves the platform, and get off when it is back at the bottom. */
    private void round(double before) {
        // Over the end of a turn the time begins again.
        double past = clock.time < before ? before - program.seconds() : before;
        for (int i = 0; i < places.size(); i++) {
            FlatPlaces cabin = places.get(i);
            if (out[i] && cabin.open(clock.time) && !cabin.open(past)) {
                rode(i);
            }
            if (out[i] && Math.floor(cabin.angle(past) / 360) < Math.floor(cabin.angle(clock.time) / 360)) {
                out[i] = false;
                leave(i);
            } else if (!out[i] && !cabin.open(clock.time) && aboard(cabins.get(i)) > 0) {
                out[i] = true;
                count(pay(i));
            }
        }
    }

    private void dispatch() {
        if (going) {
            waited = 0;
            return;
        }
        int riders = aboard();
        boolean full = riders >= flat.guests();
        Dispatch when = ride.dispatch();
        boolean goes = ride.open() && (when == Dispatch.NON_STOP || when == Dispatch.TIMER
                || when == Dispatch.WITH_RIDERS && riders > 0 || when == Dispatch.WHEN_FULL && full);
        waited = goes ? waited + 1 : 0;
        if (waited >= (when == Dispatch.TIMER ? ride.park().every() * 20 : full ? Guide.WAIT_FULL : Guide.WAIT)) {
            depart(false);
        }
    }

    /** The bars close. Who cannot pay gets off, and a ride that waited for them then stays, unless {@code anyway}. */
    private boolean depart(boolean anyway) {
        boolean taken = aboard() > 0;
        int guests = 0;
        for (int i = 0; i < cabins.size(); i++) {
            guests += pay(i);
        }
        waited = 0;
        boolean waits = ride.dispatch() == Dispatch.WITH_RIDERS || ride.dispatch() == Dispatch.WHEN_FULL;
        if (taken && aboard() == 0 && waits && !anyway) {
            return false;
        }
        plan(level.getRandom().nextInt(1000));
        clock.start();
        going = true;
        changed = true;
        count(guests);
        return true;
    }

    /** The guests in cabin {@code number} pay or get off; how many stay. */
    private int pay(int number) {
        int stay = 0;
        for (ServerPlayer player : players(number)) {
            if (Tickets.pay(player, RideStore.get(level), ride)) {
                stay++;
            } else {
                player.stopRiding();
            }
        }
        return stay;
    }

    private void count(int guests) {
        if (guests > 0) {
            RideStore.get(level).setPark(ride, ride.park().withRun(guests));
            GuestCount.left(level, guests);
        }
    }

    private void arrive() {
        going = false;
        changed = true;
        clock.rest();
        for (int i = 0; i < cabins.size(); i++) {
            rode(i);
            leave(i);
        }
    }

    /** The guests in cabin {@code number} had their ride. */
    private void rode(int number) {
        for (ServerPlayer player : players(number)) {
            CoasterMilestones.record(level.getServer(), player.getUUID(), CoasterMilestones.FIRST_RIDE);
            CoasterMilestones.record(level.getServer(), player.getUUID(), CoasterMilestones.rode(flat.kind()));
            RideDeeds.finished(player, ride, false);
        }
    }

    /** The mobs in cabin {@code number} get off, guests whose ticket was for one ride, and everybody once it closed. */
    private void leave(int number) {
        mobsOff(cabins.get(number));
        for (ServerPlayer player : players(number)) {
            if (!Tickets.covered(player, ride) || flows && !ride.open() && owed == 0) {
                player.stopRiding();
            }
        }
    }

    private static void mobsOff(@Nullable CarEntity car) {
        if (car != null) {
            MobRiders.off(car);
        }
    }

    private void power(List<RidePower.Inlet> inlets, boolean hold) {
        if (ride.show()) {
            powered = true;
            return;
        }
        int cost = going && !hold && !program.falling(clock.time) ? flat.kind().cost() : 0;
        boolean now = RidePower.stored(inlets) >= (powered ? flat.kind().cost() : ENOUGH);
        if (now && cost > 0) {
            RidePower.take(inlets, cost);
        }
        if (now != powered) {
            powered = now;
            changed = true;
        }
    }

    // ---- the cabins -------------------------------------------------------------------------------------------

    private void place() {
        for (int i = 0; i < places.size(); i++) {
            FlatPlaces seats = places.get(i);
            CarEntity car = cabins.get(i);
            boolean fresh = car == null || car.isRemoved();
            if (fresh) {
                Vec at = seats.position(clock.time);
                if (!level.isPositionEntityTicking(BlockPos.containing(at.x(), at.y(), at.z()))) {
                    cabins.set(i, null);
                    continue;
                }
                car = new CarEntity(level, ride.id(), 0, i);
                cabins.set(i, car);
            }
            car.put(seats, clock.time, clock.time);
            car.setLocked(!open(i));
            if (fresh) {
                level.addFreshEntity(car);
            }
        }
    }

    @Override
    public double exit(CarEntity car) {
        return car.at();
    }

    @Override
    public boolean boarding(CarEntity car) {
        return car.index() < flat.cabins() && open(car.index());
    }

    @Override
    public List<CarEntity> cars(int number) {
        List<CarEntity> there = new ArrayList<>();
        for (CarEntity car : cabins) {
            if (car != null) {
                there.add(car);
            }
        }
        return there;
    }

    @Override
    public List<CarEntity> cars() {
        return cars(0);
    }

    @Override
    public Guide leaves(CarEntity car, boolean runs) {
        // A wheel turns for whoever is on it, whatever its other rules are.
        return flows ? Guide.leaves(Dispatch.WITH_RIDERS, waited, true, 0, true, runs)
                : Guide.leaves(ride.dispatch(), waited, aboard() >= flat.guests(), ride.park().every(), true,
                        runs);
    }

    @Override
    public double seconds() {
        if (flows) {
            return 0;
        }
        if (going) {
            return program.seconds() - clock.time;
        }
        return ride.dispatch() == Dispatch.TIMER ? Math.max(0, ride.park().every() - waited / 20.0) : 0;
    }

    @Override
    public void clear() {
        for (int i = 0; i < cabins.size(); i++) {
            CarEntity car = cabins.get(i);
            if (car != null) {
                car.ejectPassengers();
                car.discard();
                cabins.set(i, null);
            }
        }
    }

    // ---- for the viewers --------------------------------------------------------------------------------------

    @Override
    public boolean takeChanged() {
        boolean was = changed;
        changed = false;
        return was;
    }

    @Override
    public boolean moving() {
        return going || clock.rate > 0;
    }

    @Override
    public RidePayloads.FlatSync sync() {
        return new RidePayloads.FlatSync(ride.id(), true, powered, going && powered && !held, state(), clock.time,
                clock.rate, seed);
    }
}
