package za.co.neroland.nerocoasters.server;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.concurrent.CompletableFuture;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Util;
import net.minecraft.world.phys.Vec3;

import org.jetbrains.annotations.Nullable;

import za.co.neroland.nerocoasters.entity.CarEntity;
import za.co.neroland.nerocoasters.network.CoasterNetwork;
import za.co.neroland.nerocoasters.network.RidePayloads;
import za.co.neroland.nerocoasters.physics.RideForces;
import za.co.neroland.nerocoasters.physics.TrainMotion;
import za.co.neroland.nerocoasters.ride.CarPlaces;
import za.co.neroland.nerocoasters.ride.Dispatch;
import za.co.neroland.nerocoasters.ride.Missing;
import za.co.neroland.nerocoasters.ride.Ride;
import za.co.neroland.nerocoasters.ride.RideStatus;
import za.co.neroland.nerocoasters.ride.RideStore;
import za.co.neroland.nerocoasters.ride.RideTrack;
import za.co.neroland.nerocoasters.ride.TrainState;
import za.co.neroland.nerocoasters.track.Section;
import za.co.neroland.nerocoasters.track.TrackNode;
import za.co.neroland.nerocoasters.track.Vec;

/**
 * One ride while the server is up: its worked-out track, its train, the cars in the world and who is shown it. The
 * track is worked out on a background thread; everything else happens on the server thread. A ride nobody is near does
 * nothing at all: its train waits in the station. Memory only.
 */
public final class RideRun {

    /** Energy for every tick a train is under way, and while the chain pulls it. */
    public static final int RUNNING_COST = 8;
    public static final int LIFT_COST = 60;
    /** What must be stored before a ride that ran dry starts again. */
    private static final int ENOUGH = 400;
    /** Ticks between the first rider sitting down and the train leaving; fewer once every seat is taken. */
    static final int WAIT = 200;
    private static final int WAIT_FULL = 60;
    private static final int STALL_TICKS = 60;
    private static final int STALL_RETURN = 200;
    private static final int SYNC_EVERY = 10;
    private static final int PAINT_EVERY = 4;
    private static final int LOOK_EVERY = 20;
    /** How much further than their view distance a player may be from a ride they are still shown. */
    private static final int SLACK = 16;

    private final ServerLevel level;
    private final Ride ride;
    private @Nullable RideTrack track;
    /** Where the riders of its cars are; there whenever the track is. */
    private @Nullable CarPlaces places;
    private @Nullable CompletableFuture<RideTrack> planning;
    private boolean stale = true;

    private TrainState state = TrainState.NONE;
    private final TrainMotion train = new TrainMotion(0, 0);
    private double stopAt = Double.NaN;
    private boolean powered;
    private boolean halted;
    private int waited;
    private int still;
    private int clock;
    /** Whether the train goes round empty to open the ride again after a repair. */
    private boolean lap;
    /** Whether blocks were laid or broke since the viewers were told. */
    private boolean untold;
    private boolean repaint;
    /** What the viewers know: the missing blocks, and whether they are being built. */
    private final Set<BlockPos> told = new HashSet<>();
    private boolean toldBuilding;
    private boolean moved = true;
    private final PlanWork plan;
    private final BuildRun build;
    private final List<CarEntity> cars = new ArrayList<>();
    private List<RidePower.Inlet> inlets = List.of();
    private final Set<ServerPlayer> viewers = new HashSet<>();
    private Vec low = Vec.ZERO;
    private Vec high = Vec.ZERO;

    RideRun(ServerLevel level, Ride ride) {
        this.level = level;
        this.ride = ride;
        this.clock = ride.id();
        this.plan = new PlanWork(level, ride, this);
        this.build = new BuildRun(level, ride, this);
    }

    public Ride ride() {
        return ride;
    }

    /** Its plan. */
    public PlanWork plan() {
        return plan;
    }

    /** Its Builder Cart. */
    public BuildRun build() {
        return build;
    }

    Set<ServerPlayer> viewers() {
        return viewers;
    }

    boolean watched() {
        return !viewers.isEmpty();
    }

    public @Nullable RideTrack track() {
        return track;
    }

    public TrainState state() {
        return state;
    }

    public double speed() {
        return state.locked() ? Math.abs(train.speed) : 0;
    }

    public long energy() {
        return RidePower.stored(inlets);
    }

    /** How many loaded Power Inlets feed it. */
    public int inlets() {
        return inlets.size();
    }

    /** Whether the train stands ready in the station and nothing keeps it there. */
    public boolean ready() {
        return state == TrainState.BOARDING && status().well() && track != null && ride.broken().isEmpty();
    }

    public boolean halted() {
        return halted;
    }

    public int riders() {
        int count = 0;
        for (CarEntity car : cars) {
            count += car.getPassengers().size();
        }
        return count;
    }

    /** Whether somebody sits in the train while it is out on the track; the track cannot be changed then. */
    public boolean busy() {
        return state != TrainState.BOARDING && riders() > 0;
    }

    public RideStatus status() {
        if (BuildRun.building(ride)) {
            return RideStatus.BUILDING;
        }
        if (!ride.closed()) {
            return RideStatus.NO_CIRCUIT;
        }
        if (ride.nodes().stream().noneMatch(n -> n.section() == Section.STATION)) {
            return RideStatus.NO_STATION;
        }
        if (ride.cars() == 0) {
            return RideStatus.NO_CARS;
        }
        if (!ride.broken().isEmpty()) {
            return RideStatus.BROKEN;
        }
        if (halted) {
            return RideStatus.STOPPED;
        }
        if (track == null || stale || planning != null) {
            return RideStatus.PLANNING;
        }
        if (track.stops().length == 0) {
            return RideStatus.NO_STATION;
        }
        if (!powered) {
            return RideStatus.NO_POWER;
        }
        if (state == TrainState.STALLED) {
            return RideStatus.STALLED;
        }
        if (state == TrainState.BOARDING && track.test() != null && !track.test().finished()) {
            return RideStatus.TOO_SLOW;
        }
        if (state != TrainState.BOARDING) {
            return RideStatus.RUNNING;
        }
        return ride.open() ? RideStatus.BOARDING : RideStatus.CLOSED;
    }

    /** The nodes, the lean or the number of cars changed: work the track out again and start from the station. */
    void changed() {
        stale = true;
        plan.changed();
        build.changed();
    }

    /** Only the paint changed. When the track is being worked out, the viewers get the paint with it. */
    void painted() {
        repaint = true;
        plan.painted();
    }

    /** Only the broken blocks changed. */
    void brokenChanged() {
        untold = true;
        plan.brokenChanged();
        build.brokenChanged();
    }

    /** A block that was missing is there now. */
    void laid() {
        untold = true;
        plan.brokenChanged();
    }

    /** The plan has another shape. */
    void planChanged() {
        moved = true;
    }

    /** Presses or releases the emergency stop. */
    public void halt(boolean stop) {
        halted = stop;
    }

    /** Sends the train round, if it is ready to go. */
    public boolean send() {
        if (!ready() || track == null) {
            return false;
        }
        stopAt = track.nextStop(train.distance);
        setState(TrainState.RUNNING);
        return true;
    }

    void tick() {
        clock++;
        // Every tick: a client that saw another world in between has forgotten the ride and needs all of it again.
        viewers.removeIf(player -> player.isRemoved() || player.level() != level);
        if (clock % LOOK_EVERY == 0) {
            look();
        }
        rework();
        plan.tick();
        build.tick();
        boolean building = BuildRun.building(ride);
        // A build tells every half second how far it is; anything else is told at once.
        if (untold && settled() && (!building || clock % SYNC_EVERY == 0)) {
            tell();
        }
        // Somebody trying colours changes them many times a second.
        if (repaint && clock % PAINT_EVERY == 0 && settled()) {
            tellAll();
        }
        if (viewers.isEmpty()) {
            rest();
            return;
        }
        if (track == null || places == null || track.stops().length == 0 || ride.cars() == 0 || building) {
            clearCars();
            setState(TrainState.NONE);
            return;
        }
        if (state == TrainState.NONE) {
            toStation();
        }
        run(track);
        placeCars(track, places);
        if (clock % SYNC_EVERY == 0 && state.locked()) {
            sendTrain(viewers);
        }
    }

    private void run(RideTrack on) {
        power(on.forces());
        if (state == TrainState.BOARDING) {
            board();
            return;
        }
        boolean held = halted || !ride.broken().isEmpty();
        if (held) {
            // The train freezes with its speed kept, and carries on from here once the track is whole again.
            setState(TrainState.STOPPED);
            return;
        }
        if (riders() > 0 && !ahead(on)) {
            return;
        }
        if (state == TrainState.STOPPED) {
            setState(TrainState.RUNNING);
        }
        train.tick(on.path(), on.forces(), powered, stopAt);
        if (Math.abs(train.speed) > 0.05) {
            still = 0;
            if (state != TrainState.RUNNING) {
                setState(TrainState.RUNNING);
            }
            return;
        }
        if (Math.abs(train.distance - stopAt) < 0.05) {
            if (lap) {
                reopen(true);
            }
            toStation();
            return;
        }
        still++;
        if (still > STALL_TICKS) {
            setState(powered ? TrainState.STALLED : TrainState.NO_POWER);
            if (state == TrainState.STALLED && still > STALL_RETURN && riders() == 0) {
                if (lap) {
                    reopen(false);
                }
                toStation();
            }
        }
    }

    /** Whether the world where the front car goes next is loaded, so a train with riders never outruns it. */
    private boolean ahead(RideTrack on) {
        Vec next = on.path().position(train.distance + train.speed);
        return level.isLoaded(BlockPos.containing(next.x(), next.y(), next.z()));
    }

    private void board() {
        int riders = riders();
        if (ride.works().reopen()) {
            if (ride.open()) {
                reopen(true);
            } else if (riders == 0 && send()) {
                lap = true;
                return;
            }
        }
        boolean waiting = ride.dispatch() == Dispatch.NON_STOP || ride.dispatch() == Dispatch.WITH_RIDERS && riders > 0;
        if (!waiting || !ride.open()) {
            waited = 0;
            return;
        }
        waited++;
        if (waited >= WAIT || waited >= WAIT_FULL && riders >= cars.size() * ride.livery().family().seats().size()) {
            send();
        }
    }

    /** The empty lap after a repair is over: the ride opens again when the train came round. */
    private void reopen(boolean round) {
        lap = false;
        RideStore store = RideStore.get(level);
        store.setWorks(ride, ride.works().withReopen(false));
        if (round) {
            store.setOpen(ride, true);
        }
    }

    private void power(RideForces forces) {
        if (ride.show()) {
            powered = true;
            return;
        }
        long stored = RidePower.stored(inlets);
        boolean now = stored >= (powered ? LIFT_COST : ENOUGH);
        if (now && state == TrainState.RUNNING && track != null) {
            RidePower.take(inlets, train.touches(track.path(), forces, Section.LIFT) ? LIFT_COST : RUNNING_COST);
        }
        if (now != powered) {
            powered = now;
            // The chain gets its time to pull again before the train counts as stuck.
            still = 0;
            sendTrain(viewers);
        }
    }

    /** Puts the train where it waits for riders. */
    private void toStation() {
        if (track == null || track.stops().length == 0) {
            return;
        }
        double nearest = track.stops()[0];
        double here = track.path().onTrack(train.distance);
        if (state != TrainState.NONE) {
            for (double stop : track.stops()) {
                if (Math.abs(track.path().onTrack(stop) - here) < Math.abs(track.path().onTrack(nearest) - here)) {
                    nearest = stop;
                }
            }
        }
        train.distance = nearest;
        train.speed = 0;
        stopAt = nearest;
        waited = 0;
        still = 0;
        state = TrainState.BOARDING;
        sendTrain(viewers);
    }

    private void setState(TrainState next) {
        if (state != next) {
            state = next;
            sendTrain(viewers);
        }
    }

    /** Nobody is near: no cars, no sums. */
    private void rest() {
        if (!cars.isEmpty()) {
            clearCars();
        }
        state = TrainState.NONE;
        lap = false;
    }

    // ---- the track --------------------------------------------------------------------------------------------

    private void rework() {
        if (planning != null && planning.isDone()) {
            RideTrack next = planning.isCompletedExceptionally() ? null : planning.join();
            planning = null;
            if (!stale) {
                take(next);
            }
        }
        if (stale && planning == null) {
            stale = false;
            List<TrackNode> nodes = ride.nodes();
            boolean closed = ride.closed();
            RideForces forces = ride.forces(1);
            planning = CompletableFuture.supplyAsync(() -> work(nodes, closed, forces), Util.backgroundExecutor());
        }
    }

    /** Works a track out for a train that fits its shortest station. */
    static @Nullable RideTrack work(List<TrackNode> nodes, boolean closed, RideForces forces) {
        RideTrack on = RideTrack.of(nodes, closed, forces);
        if (on != null && on.longest() > 0 && on.longest() < forces.cars()) {
            on = RideTrack.of(nodes, closed, forces.withCars(on.longest()));
        }
        return on;
    }

    private void take(@Nullable RideTrack next) {
        track = next;
        places = next == null ? null : CarPlaces.of(next.path(), ride.livery().family());
        clearCars();
        state = TrainState.NONE;
        lap = false;
        moved = true;
        untold = false;
        look();
        tellAll();
        sendTrain(viewers);
    }

    /** Whether there is anything to show of it. */
    private boolean visible() {
        return track != null || plan.shown();
    }

    /** Finds the box around the track and the plan. */
    private void measure() {
        double x = Double.MAX_VALUE;
        double y = Double.MAX_VALUE;
        double z = Double.MAX_VALUE;
        double x2 = -Double.MAX_VALUE;
        double y2 = -Double.MAX_VALUE;
        double z2 = -Double.MAX_VALUE;
        List<Vec> points = new ArrayList<>();
        for (int i = 0; track != null && i < track.path().size(); i++) {
            points.add(track.path().localOf(i).plus(track.path().origin()));
        }
        if (plan.shown()) {
            plan.current().nodes().forEach(node -> points.add(node.pos()));
        }
        for (Vec at : points) {
            x = Math.min(x, at.x());
            y = Math.min(y, at.y());
            z = Math.min(z, at.z());
            x2 = Math.max(x2, at.x());
            y2 = Math.max(y2, at.y());
            z2 = Math.max(z2, at.z());
        }
        low = new Vec(x, y, z);
        high = new Vec(x2, y2, z2);
    }

    // ---- the cars ---------------------------------------------------------------------------------------------

    private void placeCars(RideTrack on, CarPlaces seats) {
        int count = on.forces().cars();
        while (cars.size() > count) {
            cars.remove(cars.size() - 1).discard();
        }
        boolean locked = state.locked();
        for (int i = 0; i < count; i++) {
            double s = train.distance - i * on.forces().spacing();
            CarEntity car = i < cars.size() ? cars.get(i) : null;
            if (car == null || car.isRemoved()) {
                Vec at = on.path().position(s);
                if (!level.isPositionEntityTicking(BlockPos.containing(at.x(), at.y(), at.z()))) {
                    if (car == null) {
                        return;
                    }
                    continue;
                }
                car = new CarEntity(level, ride.id(), i);
                car.put(seats, s);
                level.addFreshEntity(car);
                if (i < cars.size()) {
                    cars.set(i, car);
                } else {
                    cars.add(car);
                }
            }
            car.put(seats, s);
            car.setLocked(locked);
        }
    }

    private void clearCars() {
        for (CarEntity car : cars) {
            car.ejectPassengers();
            car.discard();
        }
        cars.clear();
    }

    /** Where to look for a place to stand for somebody who leaves the train: beside their car, or beside the station. */
    public double exit(CarEntity car) {
        if (track == null || track.stops().length == 0) {
            return car.at();
        }
        double offset = car.index() * track.forces().spacing();
        return state == TrainState.BOARDING ? car.at() : track.stops()[0] - offset;
    }

    // ---- who is shown it --------------------------------------------------------------------------------------

    private void look() {
        inlets = ride.show() ? List.of() : RidePower.feeding(level, ride);
        if (!visible()) {
            forget();
            return;
        }
        if (moved) {
            moved = false;
            measure();
        }
        List<ServerPlayer> fresh = new ArrayList<>();
        double reach = level.getServer().getPlayerList().getViewDistance() * 16.0;
        for (ServerPlayer player : level.players()) {
            boolean known = viewers.contains(player);
            if (away(player.position()) <= reach + (known ? SLACK : 0)) {
                if (!known) {
                    fresh.add(player);
                }
            } else if (known) {
                viewers.remove(player);
                CoasterNetwork.send(player, new RidePayloads.RideForget(ride.id()));
            }
        }
        if (!fresh.isEmpty()) {
            if (untold && settled()) {
                // First the others, so all of them know the same.
                tell();
            }
            viewers.addAll(fresh);
            sendTrack(fresh);
            sendTrain(fresh);
            plan.greet(fresh);
            build.greet(fresh);
        }
    }

    /** How far {@code at} is from the box around the ride, sideways. */
    private double away(Vec3 at) {
        double dx = Math.max(0, Math.max(low.x() - at.x, at.x - high.x()));
        double dz = Math.max(0, Math.max(low.z() - at.z, at.z - high.z()));
        return Math.sqrt(dx * dx + dz * dz);
    }

    /** Whether the track is worked out. Until then the viewers have the old one, and get all of the new one after it. */
    private boolean settled() {
        return !stale && planning == null;
    }

    /** Tells the viewers which blocks were laid or broke since the last time. */
    private void tell() {
        untold = false;
        if (toldBuilding != ride.works().building()) {
            tellAll();
            return;
        }
        Missing.Change change = Missing.between(told, ride.broken());
        if (change.nothing()) {
            return;
        }
        change.laid().forEach(told::remove);
        told.addAll(change.broken());
        RidePayloads.RideChange payload = new RidePayloads.RideChange(ride.id(), change);
        for (ServerPlayer player : viewers) {
            CoasterNetwork.send(player, payload);
        }
    }

    /** Sends the viewers all of the ride. */
    private void tellAll() {
        repaint = false;
        told.clear();
        told.addAll(ride.broken());
        toldBuilding = ride.works().building();
        sendTrack(viewers);
    }

    private void sendTrack(Iterable<ServerPlayer> to) {
        // A ride that is only a plan has no track to send yet, but its plan and its cart need a ride to belong to.
        RidePayloads.RideSync sync = new RidePayloads.RideSync(ride.id(), ride.closed(), ride.nodes(),
                track == null ? new short[0] : track.lean(), ride.works().supports(), List.copyOf(ride.broken()),
                ride.works().building(), track == null ? 1 : track.forces().cars(),
                track == null ? 1 : (float) (track.forces().gravity() / RideForces.EARTH),
                ride.livery());
        for (ServerPlayer player : to) {
            CoasterNetwork.send(player, sync);
        }
    }

    private void sendTrain(Iterable<ServerPlayer> to) {
        if (track == null) {
            return;
        }
        RidePayloads.TrainSync sync = new RidePayloads.TrainSync(ride.id(), state, train.distance, train.speed, powered,
                stopAt);
        for (ServerPlayer player : to) {
            CoasterNetwork.send(player, sync);
        }
    }

    private void forget() {
        for (ServerPlayer player : viewers) {
            CoasterNetwork.send(player, new RidePayloads.RideForget(ride.id()));
        }
        viewers.clear();
    }

    /** The ride is gone or the server stops. */
    void end() {
        clearCars();
        forget();
    }

    /** Whether this run still belongs to the saved ride. */
    boolean current(RideStore store) {
        return store.ride(ride.id()) == ride;
    }
}
