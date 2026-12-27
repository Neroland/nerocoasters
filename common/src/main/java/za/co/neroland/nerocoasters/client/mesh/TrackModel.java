package za.co.neroland.nerocoasters.client.mesh;

import java.util.BitSet;
import java.util.EnumMap;
import java.util.EnumSet;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.CompletableFuture;

import org.jetbrains.annotations.Nullable;

import za.co.neroland.nerocoasters.client.mesh.TrackMesh.Built;
import za.co.neroland.nerocoasters.client.mesh.TrackMesh.Detail;
import za.co.neroland.nerocoasters.client.mesh.TrackMesh.Style;
import za.co.neroland.nerocoasters.ride.Livery;
import za.co.neroland.nerocoasters.track.Section;
import za.co.neroland.nerocoasters.track.TrackPath;
import za.co.neroland.nerocoasters.track.Vec;

/**
 * A whole track cut into stretches. The simplest look of every stretch is always there; the finer ones are built in the
 * background when somebody comes near, and dropped again once nobody has been for a while.
 */
public final class TrackModel {

    /** How near the viewer a stretch is drawn at its finest, and how near at the middle look. */
    private static final double NEAR = 36;
    private static final double MIDDLE = 100;

    private final TrackPath path;
    private final BitSet gone;
    private final Style style;
    private final Stretch[] stretches;

    private TrackModel(TrackPath path, BitSet gone, Style style, Stretch[] stretches) {
        this.path = path;
        this.gone = gone;
        this.style = style;
        this.stretches = stretches;
    }

    /**
     * Builds a track's model; slow, so never on the render thread.
     *
     * @param before the model this one replaces, whose unchanged stretches are kept if it is of the same path
     * @param eye    where the viewer is: what is near them is built at its finest right away
     */
    public static TrackModel build(TrackPath path, BitSet gone, @Nullable TrackModel before, Vec eye) {
        return build(path, gone, before, eye, Style.standing(Livery.PLAIN));
    }

    public static TrackModel build(TrackPath path, BitSet gone, @Nullable TrackModel before, Vec eye, Style style) {
        double[] at = TrackMesh.stretches(path);
        Stretch[] out = new Stretch[at.length - 1];
        boolean same = before != null && before.path == path && before.style.equals(style);
        for (int i = 0; i < out.length; i++) {
            if (same && same(path, gone, before.gone, at[i], at[i + 1])) {
                out[i] = before.stretches[i];
                continue;
            }
            Stretch stretch = new Stretch(path, gone, at[i], at[i + 1], style);
            Set<Detail> now = EnumSet.of(Detail.FAR);
            double away = Math.sqrt(stretch.middle.minus(eye).dot(stretch.middle.minus(eye))) - stretch.radius;
            if (away < NEAR && style.finest() == Detail.NEAR) {
                now.add(Detail.NEAR);
            }
            if (away < MIDDLE && style.finest() != Detail.FAR) {
                now.add(Detail.MIDDLE);
            }
            for (Detail detail : now) {
                stretch.looks.put(detail, stretch.build(detail));
            }
            out[i] = stretch;
        }
        return new TrackModel(path, gone, style, out);
    }

    private static boolean same(TrackPath path, BitSet a, BitSet b, double from, double to) {
        int first = Math.max(0, (int) (from / path.step()) - 1);
        int last = Math.min(path.size(), (int) (to / path.step()) + 2);
        boolean ends = from > 0 || a.get(path.size() - 1) == b.get(path.size() - 1);
        ends &= to < path.length() || a.get(0) == b.get(0);
        return ends && a.get(first, last).equals(b.get(first, last));
    }

    public Stretch[] stretches() {
        return stretches;
    }

    /** One piece of the track, about {@link TrackMesh#STRETCH} blocks long. */
    public static final class Stretch {

        private final TrackPath path;
        private final BitSet gone;
        private final double from;
        private final double to;
        private final Style style;
        private final Vec base;
        /** In the world. */
        private final Vec middle;
        private final double radius;
        private final boolean lift;
        private final Map<Detail, Built> looks = new EnumMap<>(Detail.class);
        private final Map<Detail, CompletableFuture<Built>> coming = new EnumMap<>(Detail.class);
        private int used;
        /** One light value for each sample; null until it was looked up. The caller keeps it. */
        public int @Nullable [] light;

        private Stretch(TrackPath path, BitSet gone, double from, double to, Style style) {
            this.path = path;
            this.gone = gone;
            this.from = from;
            this.to = to;
            this.style = style;
            this.base = path.local((from + to) / 2);
            this.middle = path.origin().plus(base);
            double far = 0;
            boolean lift = false;
            for (double s = from; s <= to; s += path.step()) {
                far = Math.max(far, path.local(Math.min(s, path.length() - 1.0E-6)).minus(base).length());
                lift |= path.sectionAt(s) == Section.LIFT;
            }
            this.radius = far + TrackLook.of(style.livery()).reach;
            this.lift = lift;
        }

        public Vec middle() {
            return middle;
        }

        public double radius() {
            return radius;
        }

        public boolean lift() {
            return lift;
        }

        public int samples() {
            return TrackMesh.slots(from, to);
        }

        /** The place of a light sample in the world. */
        public Vec sample(int i) {
            return path.position(Math.min(to - 0.1, from + (i + 0.5) * TrackMesh.LIGHT_EVERY));
        }

        /** The look for a viewer this far away; until it is built, the nearest there is. */
        public Built look(double away, int tick) {
            Detail near = away < NEAR ? Detail.NEAR : away < MIDDLE ? Detail.MIDDLE : Detail.FAR;
            Detail want = near.compareTo(style.finest()) < 0 ? style.finest() : near;
            if (want != Detail.FAR) {
                used = tick;
            }
            Built built = looks.get(want);
            if (built != null) {
                return built;
            }
            CompletableFuture<Built> job = coming.get(want);
            if (job == null) {
                coming.put(want, CompletableFuture.supplyAsync(() -> build(want)));
            } else if (job.isDone()) {
                coming.remove(want);
                built = job.isCompletedExceptionally() ? looks.get(Detail.FAR) : job.join();
                looks.put(want, built);
                return built;
            }
            Built other = looks.get(Detail.MIDDLE);
            return other != null ? other : looks.get(Detail.FAR);
        }

        /** Drops the finer looks when nobody has been near since {@code tick}. */
        public void rest(int tick) {
            if (used < tick) {
                looks.keySet().retainAll(EnumSet.of(Detail.FAR));
                coming.clear();
            }
        }

        Built build(Detail detail) {
            return TrackMesh.build(path, gone, from, to, detail, base, style);
        }
    }
}
