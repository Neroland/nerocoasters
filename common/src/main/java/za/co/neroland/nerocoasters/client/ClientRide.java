package za.co.neroland.nerocoasters.client;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.BitSet;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import org.jetbrains.annotations.Nullable;

import net.minecraft.core.BlockPos;

import za.co.neroland.nerocoasters.client.mesh.FlatLook;
import za.co.neroland.nerocoasters.client.mesh.RideLines;
import za.co.neroland.nerocoasters.client.mesh.RideSigns;
import za.co.neroland.nerocoasters.client.mesh.SupportModel;
import za.co.neroland.nerocoasters.client.mesh.TrackMesh;
import za.co.neroland.nerocoasters.client.mesh.TrackModel;
import za.co.neroland.nerocoasters.flat.Flat;
import za.co.neroland.nerocoasters.music.Music;
import za.co.neroland.nerocoasters.network.RidePayloads.FlatSync;
import za.co.neroland.nerocoasters.network.RidePayloads.RideSync;
import za.co.neroland.nerocoasters.network.RidePayloads.Run;
import za.co.neroland.nerocoasters.network.RidePayloads.TrafficSync;
import za.co.neroland.nerocoasters.physics.RideForces;
import za.co.neroland.nerocoasters.ride.CarPlaces;
import za.co.neroland.nerocoasters.ride.Family;
import za.co.neroland.nerocoasters.ride.Livery;
import za.co.neroland.nerocoasters.ride.RideTrack;
import za.co.neroland.nerocoasters.ride.Spin;
import za.co.neroland.nerocoasters.ride.TrainState;
import za.co.neroland.nerocoasters.track.Cell;
import za.co.neroland.nerocoasters.track.Mover;
import za.co.neroland.nerocoasters.track.Section;
import za.co.neroland.nerocoasters.track.TrackCells;
import za.co.neroland.nerocoasters.track.TrackPath;
import za.co.neroland.nerocoasters.track.TrackShape;
import za.co.neroland.nerocoasters.track.Vec;

/** One ride as this client knows it: its track, what the track looks like, and its trains. */
public final class ClientRide {

    /** A track with its look, as the background work hands it over. */
    private record Shape(RideSync sync, @Nullable TrackPath path, @Nullable TrackModel model,
            @Nullable SupportModel supports, @Nullable RideLines lines, @Nullable FlatLook look) {

        static Shape none(RideSync sync) {
            return new Shape(sync, null, null, null, null, null);
        }
    }

    private record Ask(RideSync sync, Vec eye) {
    }

    /** How far a drive wheel rolls in a tick. */
    private static final double DRIVE = 0.3;

    private RideSync sync;
    private Shape shape;
    private final Newest<Ask, Shape> work;
    private RideForces forces;
    private @Nullable CarPlaces places;

    private @Nullable TrafficSync last;
    private List<ClientTrain> trains = List.of();
    private Music music = Music.NONE;
    /** The moving track as the server sent it last, carried on every tick: ticks moved, and which way. */
    private int[] times = new int[0];
    private int[] ways = new int[0];
    private double[] phasesBefore = new double[0];
    private double[] phases = new double[0];
    private double chainBefore;
    private double chain;
    private @Nullable RideSigns signs;
    private double driveBefore;
    private double drive;
    private boolean moved;
    /** The program of a ride without a track; null for a coaster. */
    private @Nullable ClientFlat flat;

    ClientRide(RideSync sync, Vec eye) {
        this.shape = Shape.none(sync);
        this.work = new Newest<>(shape, ClientRide::build);
        take(sync, eye);
    }

    /** What the track and the train that are drawn now look like. New ones follow when they are worked out. */
    Livery drawn() {
        return shape.sync.livery();
    }

    /** What the ride is and how it is painted. */
    Livery livery() {
        return sync.livery();
    }

    /** The server sent the ride's track. */
    void take(RideSync next, Vec eye) {
        sync = next;
        Flat now = next.flat();
        if (now == null) {
            flat = null;
        } else if (flat == null || !flat.is(now, next.gravity())) {
            flat = new ClientFlat(now, next.gravity());
        }
        forces = next.livery().family().forces(next.gravity(), next.cars());
        work.ask(new Ask(next, eye));
    }

    /** The server sent how a ride without a track runs. */
    void take(FlatSync next) {
        if (flat != null) {
            flat.take(next.seed(), next.powered(), next.going(), next.state(), next.time(), next.rate());
        }
    }

    private static Shape build(Ask ask, Shape old) {
        RideSync sync = ask.sync;
        Set<Cell> broken = new HashSet<>();
        for (BlockPos pos : sync.broken()) {
            broken.add(new Cell(pos.getX(), pos.getY(), pos.getZ()));
        }
        if (sync.flat() != null) {
            return new Shape(sync, null, null, SupportModel.build(null, sync.supports(), broken, sync.livery()), null,
                    FlatLook.of(sync.flat(), sync.livery()));
        }
        TrackPath path = old.path;
        if (path == null || !sameTrack(sync, old.sync)) {
            TrackPath bare = TrackShape.of(sync.nodes(), sync.closed());
            path = bare == null ? null : bare.leaned(RideTrack.degrees(sync.lean()));
        }
        if (path == null) {
            return Shape.none(sync);
        }
        // A missing block of a support leaves the track above it whole.
        List<Cell> torn = new ArrayList<>(TrackCells.of(path, List.of()));
        torn.retainAll(broken);
        BitSet gone = TrackMesh.gone(path, torn);
        TrackModel model = TrackModel.build(path, gone, old.model, ask.eye,
                sync.building() ? TrackMesh.Style.laying(sync.livery()) : TrackMesh.Style.standing(sync.livery()));
        RideLines lines = path == old.path && old.lines != null && sync.supports().equals(old.sync.supports())
                ? old.lines : RideLines.of(path, new short[0], sync.supports(), Double.NaN);
        return new Shape(sync, path, model, SupportModel.build(path, sync.supports(), broken, sync.livery()), lines, null);
    }

    static boolean sameTrack(RideSync a, RideSync b) {
        return a.closed() == b.closed() && a.nodes().equals(b.nodes()) && Arrays.equals(a.lean(), b.lean());
    }

    /** Swaps in a finished track. */
    private void swap() {
        Shape next = work.poll();
        if (next == null) {
            return;
        }
        boolean other = next.path != shape.path;
        boolean longer = next.sync.cars() != shape.sync.cars() || next.sync.livery().family() != shape.sync.livery().family();
        shape = next;
        Family family = next.sync.livery().family();
        if (next.path == null) {
            places = null;
        } else if (other || places == null || places.family() != family) {
            places = CarPlaces.of(next.path, family);
        }
        if (next.path == null) {
            signs = null;
        } else if (other || longer || signs == null) {
            signs = new RideSigns(next.path, shown());
        }
        if (other) {
            trains.forEach(train -> train.moved(shown()));
            place();
        }
    }

    /** What the trains on the track that is drawn now are like. */
    private RideForces shown() {
        return shape.sync.livery().family().forces(shape.sync.gravity(), shape.sync.cars());
    }

    /** Puts the moving track where the server said it is. */
    private void place() {
        int count = shape.path == null ? 0 : shape.path.movers().size();
        times = new int[count];
        ways = new int[count];
        for (int i = 0; last != null && i < Math.min(count, last.movers().size()); i++) {
            times[i] = last.movers().get(i).time();
            ways[i] = last.movers().get(i).way();
        }
        if (phases.length != count) {
            phases = measured();
            phasesBefore = phases;
        }
    }

    private double[] measured() {
        double[] out = new double[times.length];
        for (int i = 0; i < out.length; i++) {
            Mover mover = shape.path.movers().get(i);
            out[i] = mover.phase((double) times[i] / mover.ticks());
        }
        return out;
    }

    /** The server sent where the trains are. */
    /** What it plays on board. */
    Music music() {
        return music;
    }

    void take(Music next) {
        music = next;
    }

    void take(TrafficSync next) {
        last = next;
        List<ClientTrain> now = new ArrayList<>();
        for (Run run : next.trains()) {
            ClientTrain known = train(run.number());
            if (known == null) {
                known = new ClientTrain(run, shown());
            } else {
                known.take(run, shape.path);
            }
            now.add(known);
        }
        trains = List.copyOf(now);
        place();
    }

    /** One client tick, however many cars ask for it. */
    void advance() {
        if (moved) {
            return;
        }
        moved = true;
        swap();
        if (flat != null) {
            flat.tick();
        }
        chainBefore = chain;
        driveBefore = drive;
        phasesBefore = phases;
        TrackPath path = shape.path;
        if (path == null || last == null || places == null) {
            return;
        }
        if (last.powered() && !last.held()) {
            for (int i = 0; i < times.length; i++) {
                times[i] = Math.max(0, Math.min(path.movers().get(i).ticks(), times[i] + ways[i]));
            }
        }
        phases = measured();
        boolean lifting = false;
        for (ClientTrain train : trains) {
            train.tick(path, last.powered(), places, under(train));
            lifting |= train.lifting();
        }
        if (lifting) {
            chain += forces.liftSpeed() / 20;
        }
        if (last.powered() && !last.held()) {
            drive += DRIVE;
        }
        if (signs != null) {
            signs.tick(trains.stream().filter(train -> train.state() != TrainState.STORED && train.state() != TrainState.NONE)
                    .map(train -> span(train, forces.spacing() / 2)).toList());
        }
    }

    private static RideSigns.Span span(ClientTrain train, double end) {
        double first = train.car(0);
        double last = train.car(train.cars() - 1);
        return new RideSigns.Span(Math.min(first, last) - end, Math.max(first, last) + end, train.state() == TrainState.WAITING,
                train.launching());
    }

    /** How far the moving track is for one train: a transfer track only moves the train it stores. */
    private double[] under(ClientTrain train) {
        double[] out = phases.clone();
        for (int i = 0; i < out.length; i++) {
            if (shape.path.movers().get(i).kind() == Section.TRANSFER && train.state() != TrainState.STORED && ways[i] >= 0) {
                out[i] = 0;
            }
        }
        return out;
    }

    /** At the end of a client tick: whatever did not ask for this tick yet gets it now. */
    void tick() {
        advance();
        moved = false;
    }

    int id() {
        return sync.id();
    }

    public @Nullable TrackPath path() {
        return shape.path;
    }

    /** Where riders are on its cars while no track has moved; null without a track. */
    @Nullable CarPlaces places() {
        return places;
    }

    /** How its cars turn on the way round. */
    Spin spin() {
        return places == null ? Spin.NONE : places.spin();
    }

    @Nullable TrackModel model() {
        return shape.model;
    }

    @Nullable SupportModel supports() {
        return shape.supports;
    }

    /** What a ride without a track does; null for a coaster. */
    @Nullable ClientFlat flat() {
        return flat;
    }

    /** What the moving parts of a ride without a track look like. */
    @Nullable FlatLook look() {
        return shape.look;
    }

    /** Whether all of its frame stands as it is drawn. */
    boolean whole() {
        return !shape.sync.building() && shape.sync.broken().isEmpty();
    }

    @Nullable RideLines lines() {
        return shape.lines;
    }

    /** What the server sent last, whether it is drawn yet or not. */
    RideSync sync() {
        return sync;
    }

    /** Its trains, the stored ones too; empty while there is no track to draw them on. */
    List<ClientTrain> trains() {
        return shape.path == null ? List.of() : trains;
    }

    @Nullable ClientTrain train(int number) {
        for (ClientTrain train : trains) {
            if (train.number() == number) {
                return train;
            }
        }
        return null;
    }

    /** How far a piece of {@link TrackPath#movers()} has moved, from 0 to 1. */
    double phase(int mover, float partial) {
        double from = mover < phasesBefore.length ? phasesBefore[mover] : 0;
        return mover < phases.length ? from + (phases[mover] - from) * partial : 0;
    }

    /** Which way its switches lie and what its signals show; null without a track. */
    @Nullable RideSigns signs() {
        return signs;
    }

    /** How far its drive wheels have rolled, in blocks. */
    double drive(float partial) {
        return driveBefore + (drive - driveBefore) * partial;
    }

    /** Which way a piece of {@link TrackPath#movers()} moved in the last tick: 1 out, -1 back, 0 when it stood still. */
    int moves(int mover) {
        return mover < phases.length && mover < phasesBefore.length
                ? (int) Math.signum(phases[mover] - phasesBefore[mover]) : 0;
    }

    /** How far the lift chain has run, in blocks. */
    double chain(float partial) {
        return chainBefore + (chain - chainBefore) * partial;
    }
}
