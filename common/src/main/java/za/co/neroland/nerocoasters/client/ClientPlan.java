package za.co.neroland.nerocoasters.client;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;

import org.jetbrains.annotations.Nullable;

import net.minecraft.core.BlockPos;

import za.co.neroland.nerocoasters.client.mesh.Marks;
import za.co.neroland.nerocoasters.client.mesh.Mesh;
import za.co.neroland.nerocoasters.client.mesh.RideLines;
import za.co.neroland.nerocoasters.client.mesh.SeatColour;
import za.co.neroland.nerocoasters.client.mesh.SupportModel;
import za.co.neroland.nerocoasters.client.mesh.TrackMesh;
import za.co.neroland.nerocoasters.client.mesh.TrackModel;
import za.co.neroland.nerocoasters.network.RidePayloads.PlanSync;
import za.co.neroland.nerocoasters.ride.RideTrack;
import za.co.neroland.nerocoasters.ride.Spin;
import za.co.neroland.nerocoasters.track.Cell;
import za.co.neroland.nerocoasters.track.TrackPath;
import za.co.neroland.nerocoasters.track.TrackShape;
import za.co.neroland.nerocoasters.track.Vec;

/** A plan that is not built yet: the ghost of its track, and the ghost train of a test. */
public final class ClientPlan {

    private static final float FULL = 0.45F;
    private static final float FADE = 0.03F;
    /** A plan that changed dips to this and comes back. */
    private static final float DIP = 0.3F;
    /** Track the train has not weighed yet. */
    private static final int BARE = 0xFFDCE6EC;

    /** What a plan looks like, as the background work hands it over. */
    record Look(@Nullable PlanSync sync, @Nullable TrackPath path, @Nullable TrackModel model,
            @Nullable SupportModel supports, @Nullable RideLines lines, Mesh blocked, Vec blockedAt) {

        static final Look NONE = new Look(null, null, null, null, null, new Mesh().trim(), Vec.ZERO);
    }

    private record Ask(PlanSync sync, Vec eye) {
    }

    private final Newest<Ask, Look> work = new Newest<>(Look.NONE, ClientPlan::build);
    private PlanSync sync;
    private Look look = Look.NONE;
    private Spin spin = Spin.NONE;
    private float alpha;
    private float alphaBefore;
    private boolean testing;
    private @Nullable GhostRun run;

    ClientPlan(PlanSync sync, Vec eye) {
        this.sync = sync;
        work.ask(new Ask(sync, eye));
    }

    void take(PlanSync next, Vec eye) {
        sync = next;
        run = null;
        testing = false;
        work.ask(new Ask(next, eye));
    }

    private static Look build(Ask ask, Look before) {
        PlanSync sync = ask.sync;
        TrackPath bare = TrackShape.of(sync.nodes(), sync.closed());
        if (bare == null) {
            return Look.NONE;
        }
        TrackPath path = bare.leaned(RideTrack.degrees(sync.lean()));
        short[] seat = sync.seat();
        TrackMesh.Style style =
                new TrackMesh.Style(sync.livery(), s -> SeatColour.at(seat, s, BARE), false, TrackMesh.Detail.MIDDLE);
        List<Cell> cells = new ArrayList<>();
        Vec middle = Vec.ZERO;
        for (BlockPos pos : sync.blocked()) {
            cells.add(new Cell(pos.getX(), pos.getY(), pos.getZ()));
        }
        if (!cells.isEmpty()) {
            middle = cells.get(0).middle();
        }
        return new Look(sync, path, TrackModel.build(path, TrackMesh.gone(path, List.of()), null, ask.eye, style),
                SupportModel.build(path, sync.supports(), Set.of(), sync.livery()),
                RideLines.of(path, seat, sync.supports(), sync.stalledAt()), Marks.blocked(cells, middle), middle);
    }

    /** Sends the ghost train round, as soon as the ghost of the track is there. */
    void test() {
        testing = true;
        run = null;
    }

    /** How its cars turn on the way round. */
    Spin spin() {
        return spin;
    }

    void tick() {
        alphaBefore = alpha;
        Look next = work.poll();
        if (next != null) {
            look = next;
            spin = next.path == null || next.sync == null ? Spin.NONE
                    : Spin.of(next.path, next.sync.livery().family());
            alpha = Math.min(alpha, DIP);
        }
        alpha = look.path == null ? 0 : Math.min(FULL, alpha + FADE);
        if (testing && look.path != null && look.sync == sync) {
            testing = false;
            run = new GhostRun(look.path, sync.livery().family().forces(sync.gravity(), sync.cars()));
        }
        if (run != null) {
            run.tick();
            if (run.over()) {
                run = null;
            }
        }
    }

    Look look() {
        return look;
    }

    /** How solid the ghost is, from 0 to 1. */
    float alpha(float partial) {
        return alphaBefore + (alpha - alphaBefore) * partial;
    }

    /** The train of a test that is under way, or null. */
    @Nullable GhostRun run() {
        return run;
    }
}
