package za.co.neroland.nerocoasters.client.mesh;

import java.util.ArrayList;
import java.util.BitSet;
import java.util.EnumMap;
import java.util.EnumSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.CompletableFuture;

import org.jetbrains.annotations.Nullable;

import za.co.neroland.nerocoasters.client.mesh.TrackMesh.Built;
import za.co.neroland.nerocoasters.client.mesh.TrackMesh.Detail;
import za.co.neroland.nerocoasters.client.mesh.TrackMesh.Style;
import za.co.neroland.nerocoasters.ride.Livery;
import za.co.neroland.nerocoasters.track.Mover;
import za.co.neroland.nerocoasters.track.Section;
import za.co.neroland.nerocoasters.track.TrackPath;
import za.co.neroland.nerocoasters.track.Vec;

/**
 * A whole track cut into stretches, with the pieces that move and what stands at its sections apart from them. The simplest look of every stretch is always there; the finer ones are built in the
 * background when somebody comes near, and dropped again once nobody has been for a while.
 */
public final class TrackModel {

    /** How near the viewer a stretch is drawn at its finest, and how near at the middle look. */
    private static final double NEAR = 36;
    private static final double MIDDLE = 100;
    /** Beyond this what carries a moving piece is drawn plainly. */
    private static final double PLAIN = 72;

    private final TrackPath path;
    private final BitSet gone;
    private final Style style;
    private final Stretch[] stretches;
    private final List<Moving> moving = new ArrayList<>();
    private final List<Switch> switches = new ArrayList<>();
    private final List<Prop> props;
    private final List<Stretch> all = new ArrayList<>();

    private TrackModel(TrackPath path, BitSet gone, Style style, Stretch[] stretches, List<Prop> props) {
        this.path = path;
        this.gone = gone;
        this.style = style;
        this.stretches = stretches;
        this.props = props;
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
        TrackModel old = before != null && before.path == path && before.style.equals(style) ? before : null;
        for (int i = 0; i < out.length; i++) {
            Stretch same = old == null ? null : old.stretches[i];
            out[i] = fresh(new Stretch(path, gone, at[i], at[i + 1], style, path.local((at[i] + at[i + 1]) / 2), false), same, eye);
        }
        TrackParts parts = TrackParts.of(path);
        TrackModel model = new TrackModel(path, gone, style, out, TrackProps.of(path, gone, parts, style.livery()));
        for (int i = 0; i < path.movers().size(); i++) {
            Mover mover = path.movers().get(i);
            Stretch track = new Stretch(path, gone, mover.from(), mover.to(), style, mover.middle(), true);
            model.moving.add(new Moving(mover, i, fresh(track, old == null ? null : old.moving.get(i).track, eye),
                    style.livery()));
        }
        for (int i = 0; i < parts.switches.size(); i++) {
            TrackParts.Switch one = parts.switches.get(i);
            Switch same = old == null ? null : old.switches.get(i);
            Vec pivot = path.local(one.spur().enter());
            double from = one.spur().enter() - one.length();
            double to = one.spur().leave() + one.length();
            Stretch in = new Stretch(path, gone, from, one.spur().enter(), style, pivot, true);
            Stretch on = new Stretch(path, gone, one.spur().leave(), to, style, pivot, true);
            model.switches.add(new Switch(one.number(), fresh(in, same == null ? null : same.in, eye),
                    fresh(on, same == null ? null : same.on, eye), path.local(from).minus(pivot), path.local(to).minus(pivot)));
        }
        model.all.addAll(List.of(out));
        model.moving.forEach(piece -> model.all.add(piece.track));
        for (Switch one : model.switches) {
            model.all.add(one.in);
            model.all.add(one.on);
        }
        return model;
    }

    /** {@code old} when it still looks the same, or else the new stretch with the looks it needs right away. */
    private static Stretch fresh(Stretch stretch, @Nullable Stretch old, Vec eye) {
        if (old != null && same(stretch, old)) {
            return old;
        }
        Set<Detail> now = EnumSet.of(Detail.FAR);
        double away = stretch.middle.minus(eye).length() - stretch.radius;
        if (away < NEAR && stretch.style.finest() == Detail.NEAR) {
            now.add(Detail.NEAR);
        }
        if (away < MIDDLE && stretch.style.finest() != Detail.FAR) {
            now.add(Detail.MIDDLE);
        }
        for (Detail detail : now) {
            stretch.looks.put(detail, stretch.build(detail));
        }
        return stretch;
    }

    /** Whether the same of it is missing as before. */
    private static boolean same(Stretch a, Stretch b) {
        TrackPath path = a.path;
        for (double s = a.from - path.step(); s <= a.to + path.step(); s += path.step()) {
            int i = path.index(s);
            if (a.gone.get(i) != b.gone.get(i)) {
                return false;
            }
        }
        return true;
    }

    /** What always lies where it is. */
    public Stretch[] stretches() {
        return stretches;
    }

    public List<Moving> moving() {
        return moving;
    }

    public List<Switch> switches() {
        return switches;
    }

    /** What stands at the sections of the track. */
    public List<Prop> props() {
        return props;
    }

    /** Every stretch, those that move too. */
    public List<Stretch> all() {
        return all;
    }

    /** A piece of track that moves, measured from its middle, with what carries it and what it runs in. */
    public static final class Moving {

        private final Mover mover;
        private final int number;
        private final Stretch track;
        private final Mesh deck;
        private final Mesh frame;
        private final Mesh plainDeck;
        private final Mesh plainFrame;
        private final double radius;
        /** The light on it; null until it was looked up. The caller keeps it. */
        public int @Nullable [] light;

        private Moving(Mover mover, int number, Stretch track, Livery livery) {
            this.mover = mover;
            this.number = number;
            this.track = track;
            this.deck = MoverMesh.deck(mover, livery, true);
            this.frame = MoverMesh.frame(mover, livery, true);
            this.plainDeck = MoverMesh.deck(mover, livery, false);
            this.plainFrame = MoverMesh.frame(mover, livery, false);
            this.radius = Math.max(track.radius + (lanes() - 1) * Section.LANE, Math.max(deck.reach(), frame.reach()))
                    + travel();
        }

        private double travel() {
            return switch (mover.kind()) {
                case DROP -> mover.value();
                case TRANSFER -> Section.LANE;
                default -> 0;
            };
        }

        /** Its number among {@link TrackPath#movers()}. */
        public int number() {
            return number;
        }

        public Mover mover() {
            return mover;
        }

        public Stretch track() {
            return track;
        }

        /** What moves with it, for a viewer this far away. */
        public Mesh deck(double away) {
            return away < PLAIN ? deck : plainDeck;
        }

        /** What stays where it is. */
        public Mesh frame(double away) {
            return away < PLAIN ? frame : plainFrame;
        }

        /** How far any of it is ever from where its middle rests. */
        public double radius() {
            return radius;
        }

        /** How often its track lies on it; the second lane is on the side it comes from. */
        public int lanes() {
            return mover.kind() == Section.TRANSFER ? 2 : 1;
        }

        /** Where a lane is once the piece has moved, from where the middle of the first one rests. */
        public Vec shift(int lane, double phase) {
            return mover.place(mover.middle(), phase).minus(mover.middle()).minus(mover.side().times(lane * Section.LANE));
        }
    }

    /** Track that swings about the start of a spur: it leads there from the way in, or from there to the way on. */
    public static final class Switch {

        private final int number;
        private final Stretch in;
        private final Stretch on;
        private final Vec axis;
        private final double angle;

        private Switch(int number, Stretch in, Stretch on, Vec from, Vec to) {
            this.number = number;
            this.in = in;
            this.on = on;
            Vec turn = from.unit().cross(to.unit());
            this.angle = Math.atan2(turn.length(), from.unit().dot(to.unit()));
            this.axis = turn.length() < 1.0E-6 ? Vec.UP : turn.unit();
        }

        /** The number of its spur. */
        public int number() {
            return number;
        }

        /** What is seen of it, {@code thrown} from the way in at 0 to the way on at 1. */
        public Stretch track(double thrown) {
            return thrown < 0.5 ? in : on;
        }

        /** What it turns about. */
        public Vec axis() {
            return axis;
        }

        /** How far that track is turned, in radians. */
        public double angle(double thrown) {
            return thrown < 0.5 ? thrown * angle : (thrown - 1) * angle;
        }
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
        private final boolean apart;
        private final Map<Detail, Built> looks = new EnumMap<>(Detail.class);
        private final Map<Detail, CompletableFuture<Built>> coming = new EnumMap<>(Detail.class);
        private int used;
        /** One light value for each sample; null until it was looked up. The caller keeps it. */
        public int @Nullable [] light;

        private Stretch(TrackPath path, BitSet gone, double from, double to, Style style, Vec base, boolean apart) {
            this.path = path;
            this.gone = gone;
            this.from = from;
            this.to = to;
            this.style = style;
            this.base = base;
            this.middle = path.origin().plus(base);
            this.apart = apart;
            double far = 0;
            for (double s = from; s < to + path.step(); s += path.step()) {
                double at = Math.max(from + 1.0E-6, Math.min(to - 1.0E-6, s));
                far = Math.max(far, path.local(path.onTrack(at)).minus(base).length());
            }
            this.radius = far + TrackLook.of(style.livery()).reach;
        }

        public Vec middle() {
            return middle;
        }

        public double radius() {
            return radius;
        }

        /** Whether any of it lies between two distances, which count on past the length of the track. */
        public boolean meets(double start, double end) {
            for (int lap = -1; path.closed() ? lap <= 1 : lap < 0; lap++) {
                double off = path.closed() ? lap * path.length() : 0;
                if (from + off < end && to + off > start) {
                    return true;
                }
            }
            return false;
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
            return apart ? TrackMesh.apart(path, gone, from, to, detail, base, style)
                    : TrackMesh.build(path, gone, from, to, detail, base, style);
        }
    }
}
