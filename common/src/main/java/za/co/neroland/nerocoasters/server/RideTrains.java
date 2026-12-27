package za.co.neroland.nerocoasters.server;

import java.util.ArrayList;
import java.util.List;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;

import za.co.neroland.nerocoasters.config.NeroCoastersConfig;
import za.co.neroland.nerocoasters.entity.CarEntity;
import za.co.neroland.nerocoasters.network.RidePayloads;
import za.co.neroland.nerocoasters.physics.RideForces;
import za.co.neroland.nerocoasters.physics.TrainMotion;
import za.co.neroland.nerocoasters.ride.CarPlaces;
import za.co.neroland.nerocoasters.ride.Dispatch;
import za.co.neroland.nerocoasters.ride.Ride;
import za.co.neroland.nerocoasters.ride.RideStore;
import za.co.neroland.nerocoasters.ride.RideTrack;
import za.co.neroland.nerocoasters.ride.Traffic;
import za.co.neroland.nerocoasters.ride.TrainState;
import za.co.neroland.nerocoasters.track.Section;
import za.co.neroland.nerocoasters.track.TrackPath;
import za.co.neroland.nerocoasters.track.Vec;

/**
 * The trains of one ride while somebody is near: when they leave a station, what they cost, and their cars in the
 * world. {@link Traffic} keeps them apart. Memory only, but for which trains are stored.
 */
final class RideTrains {

    /** Energy for a tick: for a train under way, and for what drives it. */
    static final int RUNNING_COST = 8;
    static final int LIFT_COST = 60;
    static final int LAUNCH_COST = 240;
    static final int BOOSTER_COST = 90;
    /** For a piece of track that moves. */
    static final int MOVING_COST = 40;
    /** What must be stored before a ride that ran dry starts again; a ride with a launch needs enough for all of it. */
    private static final int ENOUGH = 2000;
    private static final int MOST_NEEDED = 30_000;
    /** How fast a launch speeds a train up at least, in blocks a second each second. */
    private static final double LAUNCHING = 12;
    /** Ticks between the first rider sitting down and the train leaving; fewer once every seat is taken. */
    static final int WAIT = 200;
    private static final int WAIT_FULL = 60;
    private static final int STALL_RETURN = 200;

    /** One train as the world has it. */
    private static final class Crew {
        private final Traffic.Train train;
        private final List<CarEntity> cars = new ArrayList<>();
        /** Ticks since there was a reason for it to leave. */
        private int waited;

        private Crew(Traffic.Train train) {
            this.train = train;
        }

        private int riders() {
            int count = 0;
            for (CarEntity car : cars) {
                count += car.getPassengers().size();
            }
            return count;
        }
    }

    private final ServerLevel level;
    private final Ride ride;
    private final RideTrack track;
    private final CarPlaces places;
    private final Traffic traffic;
    /** Every train by its number, the stored ones too. */
    private final List<Crew> crews = new ArrayList<>();
    private final int needed;
    private boolean powered;
    private boolean held;
    private boolean changed = true;
    /** The empty train that opens the ride again once it came round after a repair; -1 for none. */
    private int lap = -1;
    private boolean over;

    RideTrains(ServerLevel level, Ride ride, RideTrack track, CarPlaces places, List<RidePower.Inlet> inlets) {
        this.level = level;
        this.ride = ride;
        this.track = track;
        this.places = places;
        this.traffic = new Traffic(track, Math.min(ride.trains(), NeroCoastersConfig.mostTrains()), ride.away());
        List<Traffic.Train> all = new ArrayList<>(traffic.trains());
        all.addAll(traffic.away());
        all.stream().sorted((a, b) -> Integer.compare(a.number(), b.number())).forEach(t -> crews.add(new Crew(t)));
        this.needed = needed(track);
        this.powered = ride.show() || RidePower.stored(inlets) >= (needed > ENOUGH ? needed : LIFT_COST);
    }

    /** What has to be stored so that a train gets off the longest launch, which it could not leave at half its speed. */
    private static int needed(RideTrack track) {
        TrackPath path = track.path();
        int longest = 0;
        int run = 0;
        for (int i = 0; i < path.size(); i++) {
            run = path.sectionAt(i * path.step()) == Section.LAUNCH ? run + 1 : 0;
            longest = Math.max(longest, run);
        }
        if (longest == 0) {
            return ENOUGH;
        }
        double seconds = Math.sqrt(2 * (longest * path.step() + track.forces().reach()) / LAUNCHING);
        return (int) Math.max(ENOUGH, Math.min(MOST_NEEDED, seconds * 20 * LAUNCH_COST));
    }

    Traffic traffic() {
        return traffic;
    }

    boolean powered() {
        return powered;
    }

    /** What the ride as a whole is doing: the worst of what its trains do. */
    TrainState state() {
        TrainState worst = TrainState.BOARDING;
        for (Traffic.Train train : traffic.trains()) {
            TrainState now = state(train);
            if (now == TrainState.STALLED) {
                return now;
            }
            if (now == TrainState.NO_POWER || now == TrainState.STOPPED) {
                worst = now;
            } else if (now.locked() && worst == TrainState.BOARDING) {
                worst = TrainState.RUNNING;
            }
        }
        return worst;
    }

    /** What a train does; one that stands on the track because the ride is held is stopped, whatever it waited for. */
    private TrainState state(Traffic.Train train) {
        TrainState now = train.state();
        return held && now != TrainState.BOARDING && now != TrainState.STORED ? TrainState.STOPPED : now;
    }

    /** The speed of the fastest train. */
    double speed() {
        double most = 0;
        for (Traffic.Train train : traffic.trains()) {
            most = Math.max(most, state(train) == TrainState.RUNNING ? Math.abs(train.motion().speed) : 0);
        }
        return most;
    }

    int riders() {
        int count = 0;
        for (Crew crew : crews) {
            count += crew.riders();
        }
        return count;
    }

    /** Whether somebody sits in a train that is out on the track. */
    boolean busy() {
        for (Crew crew : crews) {
            if (crew.train.state() != TrainState.BOARDING && crew.riders() > 0) {
                return true;
            }
        }
        return false;
    }

    /** Whether a train in a station could leave now. */
    boolean ready() {
        for (Traffic.Train train : traffic.trains()) {
            if (train.state() == TrainState.BOARDING && traffic.clear(train)) {
                return true;
            }
        }
        return false;
    }

    /** Sends every train out that can leave a station now; false when there is none. */
    boolean send() {
        boolean any = false;
        for (Traffic.Train train : List.copyOf(traffic.trains())) {
            any |= traffic.send(train);
        }
        return any;
    }

    /** Whether a train stood still where nothing drives it for so long that all of them have to start again. */
    boolean over() {
        return over;
    }

    /** One game tick. {@code hold} keeps everything where it is; {@code fit} is whether a train gets round at all. */
    void tick(List<RidePower.Inlet> inlets, boolean hold, boolean fit) {
        power(inlets, hold);
        if (held != hold) {
            held = hold;
            changed = true;
        }
        if (!held) {
            if (powered && fit) {
                dispatch();
            }
            traffic.tick(powered, train -> crew(train).riders() > 0 && !ahead(train), train -> crew(train).riders() > 0);
            settle();
        }
        for (Crew crew : crews) {
            changed |= crew.train.takeChanged();
            place(crew);
        }
        for (Traffic.Moving moving : traffic.movers()) {
            changed |= moving.takeChanged();
        }
        if (traffic.awayBits() != ride.away()) {
            RideStore.get(level).setAway(ride, traffic.awayBits());
        }
    }

    private Crew crew(Traffic.Train train) {
        return crews.get(train.number());
    }

    /** Whether the world where the leading car goes next is loaded, so a train with riders never outruns it. */
    private boolean ahead(Traffic.Train train) {
        TrainMotion motion = train.motion();
        Vec next = track.path().position(motion.distance + motion.speed);
        return level.isLoaded(BlockPos.containing(next.x(), next.y(), next.z()));
    }

    // ---- when trains leave ------------------------------------------------------------------------------------

    private void dispatch() {
        if (ride.works().reopen()) {
            if (ride.open()) {
                reopen(true);
            } else if (lap < 0 && riders() == 0) {
                for (Traffic.Train train : traffic.trains()) {
                    if (traffic.send(train)) {
                        lap = train.number();
                        break;
                    }
                }
            }
        }
        boolean stuck = lap >= 0 || behind();
        for (Traffic.Train train : List.copyOf(traffic.trains())) {
            Crew crew = crew(train);
            if (train.state() != TrainState.BOARDING) {
                crew.waited = 0;
                continue;
            }
            int riders = crew.riders();
            boolean full = riders >= crew.cars.size() * ride.livery().family().seats().size();
            Dispatch when = ride.dispatch();
            boolean goes = ride.open() && (when == Dispatch.NON_STOP || when == Dispatch.TIMER
                    || when == Dispatch.WITH_RIDERS && riders > 0 || when == Dispatch.WHEN_FULL && full && riders > 0);
            // It makes room for the trains that wait behind it.
            boolean pressed = stuck && train.number() != lap && traffic.pressed(train);
            crew.waited = goes || pressed ? crew.waited + 1 : 0;
            if (when == Dispatch.TIMER && goes && !pressed) {
                if (crew.waited >= ride.park().every() * 20) {
                    traffic.send(train);
                }
                continue;
            }
            if (crew.waited >= WAIT || crew.waited >= WAIT_FULL && (full || pressed && riders == 0)) {
                traffic.send(train);
            }
        }
    }

    /** Whether somebody sits in a train that waits out on the track. */
    private boolean behind() {
        for (Crew crew : crews) {
            if (crew.train.state() == TrainState.WAITING && crew.riders() > 0) {
                return true;
            }
        }
        return false;
    }

    /** After the trains moved: the end of an empty lap, and trains that are stuck. */
    private void settle() {
        if (lap >= 0 && crews.get(lap).train.state() == TrainState.BOARDING) {
            reopen(true);
        }
        for (Traffic.Train train : traffic.trains()) {
            if (train.state() == TrainState.STALLED && train.still() > STALL_RETURN && riders() == 0) {
                if (lap >= 0) {
                    reopen(false);
                }
                over = true;
            }
        }
    }

    /** The empty lap after a repair is over: the ride opens again when the train came round. */
    private void reopen(boolean round) {
        lap = -1;
        RideStore store = RideStore.get(level);
        store.setWorks(ride, ride.works().withReopen(false));
        if (round) {
            store.setOpen(ride, true);
        }
    }

    // ---- power ------------------------------------------------------------------------------------------------

    private void power(List<RidePower.Inlet> inlets, boolean hold) {
        if (ride.show()) {
            powered = true;
            return;
        }
        int cost = hold ? 0 : cost();
        long stored = RidePower.stored(inlets);
        // No train leaves for a launch that would run dry under it.
        boolean start = !powered || needed > ENOUGH && !hold && cost == 0;
        boolean now = stored >= (start ? needed : Math.max(cost, LIFT_COST));
        if (now && cost > 0) {
            RidePower.take(inlets, cost);
        }
        if (now != powered) {
            powered = now;
            changed = true;
        }
    }

    private int cost() {
        TrackPath path = track.path();
        RideForces forces = track.forces();
        int sum = 0;
        for (Traffic.Train train : traffic.trains()) {
            if (train.state() == TrainState.RUNNING) {
                TrainMotion motion = train.motion();
                sum += motion.touches(path, forces, Section.LAUNCH) ? LAUNCH_COST
                        : motion.touches(path, forces, Section.BOOSTER) ? BOOSTER_COST
                        : motion.touches(path, forces, Section.LIFT) || motion.touches(path, forces, Section.CABLE)
                        ? LIFT_COST : RUNNING_COST;
            }
        }
        for (Traffic.Moving moving : traffic.movers()) {
            sum += moving.way() != 0 ? MOVING_COST : 0;
        }
        return sum;
    }

    // ---- the cars ---------------------------------------------------------------------------------------------

    private void place(Crew crew) {
        Traffic.Train train = crew.train;
        CarPlaces seats = places.posed(traffic.phases(train), train.motion().turns);
        int count = track.forces().cars();
        boolean locked = state(train).locked();
        for (int i = 0; i < count; i++) {
            double s = train.motion().car(i, track.forces());
            CarEntity car = i < crew.cars.size() ? crew.cars.get(i) : null;
            if (car == null || car.isRemoved()) {
                Vec at = seats.position(s);
                if (!level.isPositionEntityTicking(BlockPos.containing(at.x(), at.y(), at.z()))) {
                    if (car == null) {
                        return;
                    }
                    continue;
                }
                car = new CarEntity(level, ride.id(), train.number(), i);
                car.put(seats, s, s);
                car.setLocked(locked);
                level.addFreshEntity(car);
                if (i < crew.cars.size()) {
                    crew.cars.set(i, car);
                } else {
                    crew.cars.add(car);
                }
            }
            car.put(seats, s, s);
            car.setLocked(locked);
        }
    }

    /** Where to look for a place to stand for somebody who leaves a train: beside their car, or beside the station. */
    double exit(CarEntity car) {
        Crew crew = car.train() < crews.size() ? crews.get(car.train()) : null;
        return crew == null || crew.train.state() == TrainState.BOARDING ? car.at()
                : track.stops()[0] - car.index() * track.forces().spacing();
    }

    /** Takes every car out of the world. */
    void clear() {
        for (Crew crew : crews) {
            for (CarEntity car : crew.cars) {
                car.ejectPassengers();
                car.discard();
            }
            crew.cars.clear();
        }
    }

    // ---- for the viewers --------------------------------------------------------------------------------------

    /** Whether the viewers have to be told at once, asked once. */
    boolean takeChanged() {
        boolean was = changed;
        changed = false;
        return was;
    }

    /** Whether anything moves. */
    boolean moving() {
        return state().locked() || traffic.movers().stream().anyMatch(moving -> moving.way() != 0);
    }

    RidePayloads.TrafficSync sync() {
        List<RidePayloads.Run> runs = new ArrayList<>();
        for (Crew crew : crews) {
            Traffic.Train train = crew.train;
            TrainMotion motion = train.motion();
            runs.add(new RidePayloads.Run(train.number(), state(train), motion.distance, motion.speed, motion.turns,
                    train.stopAt()));
        }
        List<RidePayloads.Move> moves = new ArrayList<>();
        for (Traffic.Moving moving : traffic.movers()) {
            moves.add(new RidePayloads.Move(moving.time(), moving.way()));
        }
        return new RidePayloads.TrafficSync(ride.id(), powered, held, runs, moves);
    }
}
