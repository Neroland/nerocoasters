package za.co.neroland.nerocoasters.client.mesh;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;

import org.jetbrains.annotations.Nullable;

import za.co.neroland.nerocoasters.ride.Livery;
import za.co.neroland.nerocoasters.track.Cell;
import za.co.neroland.nerocoasters.track.Support;
import za.co.neroland.nerocoasters.track.TrackPath;
import za.co.neroland.nerocoasters.track.Vec;

/**
 * The supports of a ride. Each kind of coaster has its own: steel posts with a fork that holds the track by its spine,
 * wooden posts on stone feet, trestles with braces, or posts beside the track that reach over it. A few make a group
 * that is drawn together, near by with everything and far away as plain posts. Slow to build, so never on the render
 * thread.
 */
public final class SupportModel {

    /** Supports to a group. */
    static final int TOGETHER = 16;
    private static final double NEAR = 72;

    private final Group[] groups;

    private SupportModel(Group[] groups) {
        this.groups = groups;
    }

    /**
     * @param path   null for the posts of a ride without a track
     * @param broken blocks of supports that are not there
     */
    public static SupportModel build(@Nullable TrackPath path, List<Support> supports, Set<Cell> broken, Livery livery) {
        List<Group> out = new ArrayList<>();
        TrackLook track = TrackLook.of(livery);
        SupportPost.Look look = SupportPost.Look.of(livery);
        for (int i = 0; i < supports.size(); i += TOGETHER) {
            out.add(new Group(path, supports.subList(i, Math.min(supports.size(), i + TOGETHER)), broken, track, look));
        }
        return new SupportModel(out.toArray(Group[]::new));
    }

    public Group[] groups() {
        return groups;
    }

    /** Some supports beside each other. */
    public static final class Group {

        private final Vec middle;
        private final double radius;
        private final Vec[] samples;
        private final Mesh near;
        private final Mesh far;
        /** One light value for each sample; null until it was looked up. The caller keeps it. */
        public int @Nullable [] light;

        private Group(@Nullable TrackPath path, List<Support> supports, Set<Cell> broken, TrackLook track, SupportPost.Look look) {
            Vec sum = Vec.ZERO;
            for (Support support : supports) {
                sum = sum.plus(new Vec(support.x(), (support.bottom() + support.top()) / 2, support.z()));
            }
            middle = sum.times(1.0 / supports.size());
            samples = new Vec[supports.size() * 2];
            Mesh fine = new Mesh();
            Mesh plain = new Mesh();
            for (int i = 0; i < supports.size(); i++) {
                Support support = supports.get(i);
                samples[2 * i] = new Vec(support.x(), support.bottom() + 0.5, support.z());
                samples[2 * i + 1] = new Vec(support.x(), support.top() - 0.5, support.z());
                SupportPost.of(path, support, broken, middle, 2 * i, track, look).build(fine, plain);
            }
            near = fine.trim();
            far = plain.trim();
            radius = Math.max(near.reach(), far.reach());
        }

        /** In the world. */
        public Vec middle() {
            return middle;
        }

        public double radius() {
            return radius;
        }

        public int samples() {
            return samples.length;
        }

        /** The place of a light sample in the world. */
        public Vec sample(int i) {
            return samples[i];
        }

        public Mesh look(double away) {
            return away < NEAR ? near : far;
        }
    }
}
