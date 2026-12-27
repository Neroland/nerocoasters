package za.co.neroland.nerocoasters.server;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.concurrent.CompletableFuture;

import net.minecraft.core.BlockPos;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Util;
import net.minecraft.world.phys.Vec3;

import org.jetbrains.annotations.Nullable;

import za.co.neroland.nerocoasters.design.Part;
import za.co.neroland.nerocoasters.design.RidePlan;
import za.co.neroland.nerocoasters.entity.CarEntity;
import za.co.neroland.nerocoasters.flat.Flat;
import za.co.neroland.nerocoasters.music.Music;
import za.co.neroland.nerocoasters.network.CoasterNetwork;
import za.co.neroland.nerocoasters.network.RidePayloads;
import za.co.neroland.nerocoasters.physics.Rating;
import za.co.neroland.nerocoasters.physics.RideForces;
import za.co.neroland.nerocoasters.physics.TestRun;
import za.co.neroland.nerocoasters.progression.CoasterMilestones;
import za.co.neroland.nerocoasters.ride.CarPlaces;
import za.co.neroland.nerocoasters.ride.Guide;
import za.co.neroland.nerocoasters.ride.Missing;
import za.co.neroland.nerocoasters.ride.Ride;
import za.co.neroland.nerocoasters.ride.RideStatus;
import za.co.neroland.nerocoasters.ride.RideStore;
import za.co.neroland.nerocoasters.ride.RideTrack;
import za.co.neroland.nerocoasters.ride.Traffic;
import za.co.neroland.nerocoasters.ride.TrainState;
import za.co.neroland.nerocoasters.track.Section;
import za.co.neroland.nerocoasters.track.TrackNode;
import za.co.neroland.nerocoasters.track.TrackPath;
import za.co.neroland.nerocoasters.track.Vec;

/**
 * One ride while the server is up: its worked-out track, its trains and who is shown it. The
 * track is worked out on a background thread; everything else happens on the server thread. A ride nobody is near does
 * nothing at all: its trains start from the station once somebody is. Memory only.
 */
public final class RideRun {

    private static final int SYNC_EVERY = 10;
    private static final int PAINT_EVERY = 4;
    private static final int LOOK_EVERY = 20;
    /** How often the world is asked for its gravity, and the smallest change that counts. */
    private static final int WEIGH_EVERY = 100;
    private static final double SAME = 0.005;
    /** How much further than their view distance a player may be from a ride they are still shown. */
    private static final int SLACK = 16;

    private final ServerLevel level;
    private final Ride ride;
    private @Nullable RideTrack track;
    /** Where the riders of its cars are; there whenever the track is. */
    private @Nullable CarPlaces places;
    private @Nullable CompletableFuture<RideTrack> planning;
    private boolean stale = true;

    /** Its trains or cabins while somebody is near and they can run; else null. */
    private @Nullable Runner runner;
    private boolean halted;
    /** Whether its owner was told of as the builder of a ride that works. */
    private boolean credited;
    private int clock;
    /** Whether blocks were laid or broke since the viewers were told. */
    private boolean untold;
    private boolean repaint;
    /** What the viewers know: the missing blocks, and whether they are being built. */
    private final Set<BlockPos> told = new HashSet<>();
    private boolean toldBuilding;
    private boolean moved = true;
    private final PlanWork plan;
    private final BuildRun build;
    private List<RidePower.Inlet> inlets = List.of();
    private final Set<ServerPlayer> viewers = new HashSet<>();
    /** What the viewers know of its music. */
    private Music toldMusic = Music.NONE;
    private Vec low = Vec.ZERO;
    private Vec high = Vec.ZERO;
    /** The share of Earth's gravity it runs with, and what the world said last. */
    private double gravity;
    private double weighed;
    /** The track is being worked out for another gravity: until then nothing leaves. */
    private boolean reweighing;
    /** How it feels; null until somebody asks. */
    private @Nullable Rating rating;

    RideRun(ServerLevel level, Ride ride) {
        this.level = level;
        this.ride = ride;
        this.clock = ride.id();
        this.weighed = weigh();
        this.gravity = weighed;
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

    /** What its trains are doing, as one. */
    public TrainState state() {
        return runner == null ? TrainState.NONE : runner.state();
    }

    /** The speed of its fastest train. */
    public double speed() {
        return runner == null ? 0 : runner.speed();
    }

    /** Its trains and its moving track; null while there are none. */
    public @Nullable Traffic traffic() {
        RideTrains trains = trains();
        return trains == null ? null : trains.traffic();
    }

    public long energy() {
        return RidePower.stored(inlets);
    }

    /** How many loaded Power Inlets feed it. */
    public int inlets() {
        return inlets.size();
    }

    /** Whether a train stands ready in a station and nothing keeps it there. */
    public boolean ready() {
        return runner != null && settled() && status().well() && ride.broken().isEmpty() && runner.ready();
    }

    public boolean halted() {
        return halted;
    }

    public int riders() {
        return runner == null ? 0 : runner.riders();
    }

    /** Whether somebody sits in a train that is out on the track; the track cannot be changed then. */
    public boolean busy() {
        return runner != null && runner.busy();
    }

    public RideStatus status() {
        if (BuildRun.building(ride)) {
            return RideStatus.BUILDING;
        }
        Flat flat = ride.flat();
        if (flat != null) {
            return status(flat);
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
        if (runner != null && !runner.powered()) {
            return RideStatus.NO_POWER;
        }
        TrainState state = state();
        if (state == TrainState.STALLED) {
            return RideStatus.STALLED;
        }
        if (state == TrainState.BOARDING && track.test() != null && !track.test().finished()) {
            return RideStatus.TOO_SLOW;
        }
        if (state != TrainState.BOARDING && state != TrainState.NONE) {
            return RideStatus.RUNNING;
        }
        return ride.open() ? RideStatus.BOARDING : RideStatus.CLOSED;
    }

    private RideStatus status(Flat flat) {
        if (!ride.broken().isEmpty()) {
            return RideStatus.BROKEN;
        }
        if (halted) {
            return RideStatus.STOPPED;
        }
        if (runner != null && !runner.powered()) {
            return RideStatus.NO_POWER;
        }
        if (state() == TrainState.RUNNING && !(flat.kind().flows() && ride.open())) {
            return RideStatus.RUNNING;
        }
        // Guests get on a wheel while it turns.
        return ride.open() ? RideStatus.BOARDING : RideStatus.CLOSED;
    }

    /** The nodes, the lean, the number of cars or the size changed: work it out again and start from the beginning. */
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

    /** Sends every train round that is ready to go. */
    public boolean send() {
        return ready() && runner.send();
    }

    /** Whether {@code car} stands in a station with the bars up. */
    public boolean boarding(CarEntity car) {
        return runner != null && runner.boarding(car);
    }

    /** Every car of it that is in the world. */
    List<CarEntity> cars() {
        return runner == null ? List.of() : runner.cars();
    }

    /** What the riders of {@code car}, which stands in a station, wait for. */
    Guide leaves(CarEntity car, boolean runs) {
        return runner == null ? Guide.NONE : runner.leaves(car, runs);
    }

    /** About how many whole seconds until a train is in that a guest can leave with. */
    int secondsAway() {
        return runner == null ? 0 : (int) Math.ceil(runner.seconds());
    }

    /** Its trains, for what watches the track; null while none run, and on a flat ride. */
    @Nullable RideTrains trains() {
        return runner instanceof RideTrains trains ? trains : null;
    }

    /** About how many seconds until a guest can leave with a train; 0 when one stands ready or none run. */
    public int wait(int step) {
        return runner == null || !ride.open() ? 0 : (int) Math.ceil(runner.seconds() / step) * step;
    }

    /** What a sign says of it: a ride that is not open is closed, unless something is wrong with it. */
    public RideStatus signStatus() {
        RideStatus now = status();
        return now.well() && now != RideStatus.BUILDING && !ride.open() ? RideStatus.CLOSED : now;
    }

    /** How the ride as it stands feels. */
    public Rating rating() {
        Flat flat = ride.flat();
        if (flat != null) {
            return flat.kind().rating(flat.size());
        }
        if (rating == null) {
            TestRun test = track == null ? null : track.test();
            rating = test == null ? Rating.NONE
                    : Rating.of(track.path(), test, kinds(), track.forces().gravity() / RideForces.EARTH);
        }
        return rating;
    }

    /** How many different parts it has: those of its plan, or the kinds of its track when it was laid by hand. */
    private int kinds() {
        RidePlan drawn = ride.works().plan();
        return drawn != null ? (int) drawn.parts().stream().filter(part -> part != Part.STRAIGHT).distinct().count()
                : (int) ride.nodes().stream().map(TrackNode::section).distinct().count();
    }

    /** The block of track nearest to {@code at} and no further than {@code reach}; NaN when there is none. */
    double nearest(Vec at, double reach) {
        return nearest(at, reach, false);
    }

    /** The same, of the track in its stations. */
    double station(Vec at, double reach) {
        return nearest(at, reach, true);
    }

    /** How far {@code at} is from a station, or from the edge of a flat ride; endless when that is over {@code reach}. */
    double atStation(Vec at, double reach) {
        Flat flat = ride.flat();
        if (flat != null) {
            Vec off = at.minus(flat.middle());
            double away = Math.max(0, new Vec(off.x(), 0, off.z()).length() - flat.reach());
            return away <= reach && Math.abs(off.y()) <= reach ? away : Double.MAX_VALUE;
        }
        double s = station(at, reach);
        return Double.isNaN(s) || track == null ? Double.MAX_VALUE : track.path().position(s).minus(at).length();
    }

    private double nearest(Vec at, double reach, boolean stations) {
        if (track == null || at.x() < low.x() - reach || at.x() > high.x() + reach || at.y() < low.y() - reach
                || at.y() > high.y() + reach || at.z() < low.z() - reach || at.z() > high.z() + reach) {
            return Double.NaN;
        }
        TrackPath path = track.path();
        Vec local = at.minus(path.origin());
        double best = reach * reach;
        double found = Double.NaN;
        for (int i = 0; i < path.size(); i++) {
            Vec off = path.localOf(i).minus(local);
            double d = off.dot(off);
            if (d <= best && (!stations || path.sectionOf(i) == Section.STATION)) {
                best = d;
                found = i * path.step();
            }
        }
        return found;
    }

    /** Asks for the next empty train to be stored on a transfer track, or takes that back. */
    public boolean store() {
        Traffic traffic = traffic();
        return traffic != null && traffic.store();
    }

    /** Puts a stored train back on the ride. */
    public boolean bringBack() {
        Traffic traffic = traffic();
        return traffic != null && runner.powered() && traffic.bringBack();
    }

    void tick() {
        clock++;
        gravitate();
        // Every tick: a client that saw another world in between has forgotten the ride and needs all of it again.
        viewers.removeIf(player -> player.isRemoved() || player.level() != level);
        if (clock % LOOK_EVERY == 0) {
            look();
        }
        rework();
        reweighing &= !settled();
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
        Flat flat = ride.flat();
        boolean runs = flat != null || track != null && places != null && track.stops().length > 0 && ride.cars() > 0;
        if (!runs || building) {
            rest();
            return;
        }
        if (runner != null && runner.over()) {
            rest();
        }
        if (runner == null) {
            runner = flat != null ? new FlatRun(level, ride, flat, gravity, inlets)
                    : new RideTrains(level, ride, track, places, inlets);
        }
        if (reweighing) {
            return;
        }
        runner.tick(inlets, halted || !ride.broken().isEmpty(),
                track == null || track.test() == null || track.test().finished());
        if (!credited && clock % LOOK_EVERY == 0) {
            credit();
        }
        if (runner.takeChanged() || clock % SYNC_EVERY == 0 && runner.moving()) {
            sendTrains(viewers);
        }
    }

    /** The ride works: a milestone of whoever owns it, and another when they have a whole park. */
    private void credit() {
        if (ride.owner() == null || ride.show() || !ride.broken().isEmpty() || !status().well()) {
            return;
        }
        credited = true;
        CoasterMilestones.record(level.getServer(), ride.owner(), CoasterMilestones.FIRST_RIDE_BUILT);
        long whole = RideStore.get(level).ownedBy(ride.owner()).stream()
                .filter(other -> other.broken().isEmpty() && (other.flat() != null || other.closed() && other.cars() > 0))
                .count();
        if (whole >= CoasterMilestones.BIG_PARK_RIDES) {
            CoasterMilestones.record(level.getServer(), ride.owner(), CoasterMilestones.BIG_PARK);
        }
    }

    /** No cars, no sums: nobody is near, or no train can run. */
    private void rest() {
        if (runner != null) {
            runner.clear();
            runner = null;
            sendTrains(viewers);
        }
    }

    // ---- the world --------------------------------------------------------------------------------------------

    /** The share of Earth's gravity the ride runs with. */
    public double gravity() {
        return gravity;
    }

    /** Asks the world now and then, and follows it once nobody is out on the ride: nothing jumps under a rider. */
    private void gravitate() {
        if (clock % WEIGH_EVERY == 0) {
            weighed = weigh();
        }
        if (Math.abs(weighed - gravity) > SAME && !busy()) {
            gravity = weighed;
            stale = true;
            reweighing = true;
            plan.changed();
        }
    }

    /** Rounded as the viewers get it, so their sums are the same. */
    private double weigh() {
        BlockPos at = home();
        return at == null ? 1 : (float) WorldGravity.at(level, at);
    }

    /** Its station or base; null while it has no place. */
    private @Nullable BlockPos home() {
        Flat flat = ride.flat();
        if (flat != null) {
            return Ride.pos(flat.base());
        }
        RidePlan drawn = ride.works().plan();
        List<TrackNode> nodes = ride.nodes().isEmpty() && drawn != null ? drawn.nodes() : ride.nodes();
        return nodes.stream().filter(node -> node.section() == Section.STATION).findFirst()
                .or(() -> nodes.stream().findFirst()).map(Ride::at).orElse(null);
    }

    // ---- the track --------------------------------------------------------------------------------------------

    private void rework() {
        if (ride.flat() != null) {
            if (stale) {
                stale = false;
                take(null);
            }
            return;
        }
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
            RideForces forces = ride.forces(gravity);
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
        rating = null;
        if (next != null && next.longest() > 0) {
            TrackWork.fewerTrains(level, ride, next.mostTrains());
        }
        places = next == null ? null : CarPlaces.of(next.path(), ride.livery().family());
        rest();
        moved = true;
        untold = false;
        look();
        tellAll();
    }

    /** Whether there is anything to show of it. */
    private boolean visible() {
        return track != null || ride.flat() != null || plan.shown();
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
        Flat flat = ride.flat();
        if (flat != null) {
            points.addAll(List.of(flat.box()));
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

    /** Where to look for a place to stand for somebody who leaves {@code car}. */
    public double exit(CarEntity car) {
        return runner == null ? car.at() : runner.exit(car);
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
        if (!toldMusic.equals(ride.music())) {
            toldMusic = ride.music();
            sendMusic(viewers);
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
            sendTrains(fresh);
            if (toldMusic.choice() != Music.OWN) {
                sendMusic(fresh);
            }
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

    private void sendMusic(Iterable<ServerPlayer> to) {
        RidePayloads.RideMusic sync = new RidePayloads.RideMusic(ride.id(), toldMusic.heard());
        for (ServerPlayer player : to) {
            CoasterNetwork.send(player, sync);
        }
    }

    private void sendTrack(Iterable<ServerPlayer> to) {
        // A ride that is only a plan has no track to send yet, but its plan and its cart need a ride to belong to.
        RidePayloads.RideSync sync = new RidePayloads.RideSync(ride.id(), ride.closed(), ride.nodes(),
                track == null ? new short[0] : track.lean(), ride.works().supports(), List.copyOf(ride.broken()),
                ride.works().building(), track == null ? 1 : track.forces().cars(),
                (float) (track == null ? gravity : track.forces().gravity() / RideForces.EARTH),
                ride.livery(), ride.flat());
        for (ServerPlayer player : to) {
            CoasterNetwork.send(player, sync);
        }
    }

    private void sendTrains(Iterable<ServerPlayer> to) {
        CustomPacketPayload sync = runner != null ? runner.sync() : ride.flat() != null
                ? new RidePayloads.FlatSync(ride.id(), false, false, false, TrainState.NONE, 0, 0, 0)
                : new RidePayloads.TrafficSync(ride.id(), false, false, List.of(), List.of());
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
        rest();
        forget();
    }

    /** Whether this run still belongs to the saved ride. */
    boolean current(RideStore store) {
        return store.ride(ride.id()) == ride;
    }
}
