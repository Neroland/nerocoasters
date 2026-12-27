package za.co.neroland.nerocoasters.client;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.BitSet;
import java.util.List;
import java.util.concurrent.CompletableFuture;

import org.jetbrains.annotations.Nullable;

import net.minecraft.core.BlockPos;

import za.co.neroland.nerocoasters.client.mesh.TrackMesh;
import za.co.neroland.nerocoasters.client.mesh.TrackModel;
import za.co.neroland.nerocoasters.network.RidePayloads.RideSync;
import za.co.neroland.nerocoasters.network.RidePayloads.TrainSync;
import za.co.neroland.nerocoasters.physics.RideForces;
import za.co.neroland.nerocoasters.physics.TrainMotion;
import za.co.neroland.nerocoasters.ride.RideTrack;
import za.co.neroland.nerocoasters.ride.TrainState;
import za.co.neroland.nerocoasters.track.Cell;
import za.co.neroland.nerocoasters.track.Section;
import za.co.neroland.nerocoasters.track.TrackPath;
import za.co.neroland.nerocoasters.track.TrackShape;
import za.co.neroland.nerocoasters.track.Vec;

/** One ride as this client knows it: its track, what the track looks like, and its train. */
public final class ClientRide {

    /** A correction smaller than this many blocks, and this many seconds of travel, is eased out. */
    private static final double SNAP = 4;
    private static final double SNAP_SECONDS = 0.5;
    private static final double EASE = 0.8;

    /** A track with its look, as the background work hands it over. */
    private record Shape(RideSync sync, @Nullable TrackPath path, @Nullable TrackModel model) {
    }

    private RideSync sync;
    private Shape shape;
    private @Nullable CompletableFuture<Shape> building;
    private RideForces forces;

    private @Nullable TrainSync last;
    private final TrainMotion train = new TrainMotion(0, 0);
    /** Whole laps between the server's count and this one's, in blocks. */
    private double laps;
    /** How far the train is shown from where it should be. */
    private double ease;
    private double before;
    private double now;
    private double barsBefore;
    private double bars;
    private double chainBefore;
    private double chain;
    private boolean moved;
    private boolean lifting;
    private boolean braking;

    ClientRide(RideSync sync, Vec eye) {
        this.shape = new Shape(sync, null, null);
        take(sync, eye);
    }

    /** The server sent the ride's track. */
    void take(RideSync next, Vec eye) {
        sync = next;
        forces = RideForces.steel(next.gravity(), Math.max(1, next.cars()));
        Shape old = shape;
        building = CompletableFuture.supplyAsync(() -> build(next, old, eye));
    }

    private static Shape build(RideSync sync, Shape old, Vec eye) {
        TrackPath path = old.path;
        if (path == null || !sameTrack(sync, old.sync)) {
            TrackPath bare = TrackShape.of(sync.nodes(), sync.closed());
            path = bare == null ? null : bare.leaned(RideTrack.degrees(sync.lean()));
        }
        if (path == null) {
            return new Shape(sync, null, null);
        }
        List<Cell> broken = new ArrayList<>();
        for (BlockPos pos : sync.broken()) {
            broken.add(new Cell(pos.getX(), pos.getY(), pos.getZ()));
        }
        BitSet gone = TrackMesh.gone(path, broken);
        return new Shape(sync, path, TrackModel.build(path, gone, old.model, eye));
    }

    private static boolean sameTrack(RideSync a, RideSync b) {
        return a.closed() == b.closed() && a.nodes().equals(b.nodes()) && Arrays.equals(a.lean(), b.lean());
    }

    /** Swaps in a finished track. */
    private void swap() {
        if (building == null || !building.isDone()) {
            return;
        }
        Shape next = building.isCompletedExceptionally() ? new Shape(sync, null, null) : building.join();
        building = null;
        boolean other = next.path != shape.path;
        shape = next;
        if (other) {
            laps = 0;
            ease = 0;
            if (last != null) {
                train.distance = last.distance();
                train.speed = last.speed();
            }
            now = train.distance;
            before = now;
        }
    }

    /** The server sent where the train is. */
    void take(TrainSync next) {
        boolean appears = last == null || last.state() == TrainState.NONE;
        last = next;
        TrackPath path = shape.path;
        if (path == null) {
            return;
        }
        // The server may count from another lap; the nearest one is meant.
        laps = path.closed() ? Math.round((now - next.distance()) / path.length()) * path.length() : 0;
        train.distance = next.distance() + laps;
        train.speed = next.speed();
        double error = now - train.distance;
        if (appears || Math.abs(error) > SNAP + Math.abs(train.speed) * SNAP_SECONDS) {
            ease = 0;
            now = train.distance;
            before = now;
        } else {
            ease = error;
        }
    }

    /** One client tick, however many cars ask for it. */
    void advance() {
        if (moved) {
            return;
        }
        moved = true;
        swap();
        before = now;
        barsBefore = bars;
        chainBefore = chain;
        TrackPath path = shape.path;
        if (path == null || last == null || last.state() == TrainState.NONE) {
            lifting = false;
            braking = false;
            return;
        }
        boolean moving = switch (last.state()) {
            case RUNNING, NO_POWER, STALLED -> true;
            default -> false;
        };
        if (moving) {
            train.tick(path, forces, last.powered(), last.stopAt() + laps);
        }
        ease = Math.abs(ease) < 0.002 ? 0 : ease * EASE;
        now = train.distance + ease;
        double want = last.state().locked() ? 1 : 0;
        bars += Math.max(-0.08, Math.min(0.08, want - bars));
        boolean driven = moving && last.powered();
        lifting = driven && train.touches(path, forces, Section.LIFT);
        braking = moving && train.speed > forces.brakeSpeed() + 0.5 && train.touches(path, forces, Section.BRAKE);
        if (lifting) {
            chain += forces.liftSpeed() / 20;
        }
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

    @Nullable TrackModel model() {
        return shape.model;
    }

    /** How many cars there are to draw. */
    int cars() {
        return shape.path == null || last == null || last.state() == TrainState.NONE ? 0 : shape.sync.cars();
    }

    /** Where the middle of a car is along the track, after this tick. */
    double car(int index) {
        return now - index * forces.spacing();
    }

    double car(int index, float partial) {
        return before + (now - before) * partial - index * forces.spacing();
    }

    /** 1 when the lap bars are down, 0 when they are up. */
    double bars(float partial) {
        return barsBefore + (bars - barsBefore) * partial;
    }

    /** How far the lift chain has run, in blocks. */
    double chain(float partial) {
        return chainBefore + (chain - chainBefore) * partial;
    }

    /** The train's speed as it is seen, in blocks a second. */
    double speed() {
        return Math.abs(now - before) * 20;
    }

    boolean lifting() {
        return lifting;
    }

    boolean braking() {
        return braking;
    }
}
