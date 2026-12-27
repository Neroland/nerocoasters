package za.co.neroland.nerocoasters.design;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import org.jetbrains.annotations.Nullable;

import za.co.neroland.nerocoasters.physics.RideForces;
import za.co.neroland.nerocoasters.ride.Family;
import za.co.neroland.nerocoasters.ride.Livery;
import za.co.neroland.nerocoasters.track.Cell;
import za.co.neroland.nerocoasters.track.Mover;
import za.co.neroland.nerocoasters.track.Section;
import za.co.neroland.nerocoasters.track.TrackNode;
import za.co.neroland.nerocoasters.track.Vec;

/** Turns the cards of a Ride Designer into nodes. Plain Java. */
public final class Elements {

    /** A track that ends steeper than this, in degrees, is levelled out before the next part. */
    private static final double LEVEL = 1;
    /** What a new turntable turns by, in degrees. */
    private static final int QUARTER = 90;
    /** The speed a new launch is set to and how hard it pushes, see {@code TrainMotion}. */
    private static final int LAUNCH = Section.LAUNCH.setting(0);
    private static final double PUSH = 14;
    /** How hard a block brake stops a train. */
    private static final double STOP = 7;

    private Elements() {
    }

    /** A plan of only a station, {@code length} blocks long, that starts at {@code at} and runs towards {@code yaw}. */
    public static RidePlan station(Vec at, float yaw, int length, int cars) {
        return station(at, yaw, length, cars, Livery.PLAIN);
    }

    public static RidePlan station(Vec at, float yaw, int length, int cars, Livery livery) {
        TrackNode start = TrackNode.steered(at, yaw, 0, Section.STATION);
        TrackNode end = Curve.node(at.plus(start.direction().times(Math.max(2, length))), start.direction(), Vec.UP, false,
                yaw, Section.TRACK);
        return new RidePlan(List.of(start, end), false, List.of(Part.STATION, Part.STRAIGHT), cars, true, livery);
    }

    /** {@link #add(RidePlan, Part, int, boolean, double)} on Earth. */
    public static @Nullable RidePlan add(RidePlan plan, Part part, int size, boolean left) {
        return add(plan, part, size, left, 1);
    }

    /**
     * {@code plan} with {@code part} behind its last node; null when it does not fit there (the plan is closed, or a
     * station would not be level) or its family cannot have it. {@link Part#FINISH} lays the way back to the first node and closes the plan.
     *
     * @param left    which way a part that can go either way goes
     * @param gravity the share of Earth's gravity
     */
    public static @Nullable RidePlan add(RidePlan plan, Part part, int size, boolean left, double gravity) {
        Family family = plan.livery().family();
        if (plan.closed() || plan.nodes().size() < 2 || refused(part, family) != null) {
            return null;
        }
        TrackNode end = end(plan);
        RidePlan from = plan;
        if (Math.abs(end.pitch()) > LEVEL) {
            if (part == Part.STATION) {
                return null;
            }
            from = append(plan, end, levelling(end), Part.STRAIGHT, false);
            if (from == null) {
                return null;
            }
            end = end(from);
        }
        int[] sizes = sizes(part, family);
        if (part == Part.FINISH) {
            return WayHome.lay(from, end, Math.max(sizes[0], Math.min(sizes[2], size)), gravity);
        }
        double fitted = Math.max(sizes[0], Math.min(sizes[2], size));
        boolean toLeft = left && part.sided();
        // The size of a drop track is its depth: it is as long as the train.
        Curve curve = part == Part.DROP_TRACK ? Devices.level(train(from) + 2, Section.DROP) : Shapes.of(part, fitted);
        RidePlan next = append(from, end, curve, part, toLeft);
        int value = part == Part.DROP_TRACK ? (int) fitted : part == Part.TURNTABLE && toLeft ? -QUARTER : 0;
        if (next == null || value == 0) {
            return next;
        }
        List<TrackNode> nodes = new ArrayList<>(next.nodes());
        int first = nodes.size() - 2;
        nodes.set(first, nodes.get(first).withSection(nodes.get(first).section(), value));
        return new RidePlan(nodes, false, next.parts(), next.cars(), next.supports(), next.livery(), next.trains());
    }

    /** The length a train of {@code plan} takes up, in whole blocks. */
    private static int train(RidePlan plan) {
        return train(plan.livery().family(), plan.cars());
    }

    private static int train(Family family, int cars) {
        RideForces forces = family.forces(1, cars);
        return (int) Math.ceil(forces.cars() * forces.spacing());
    }

    /** A bend from the direction {@code end} has until the track is level. */
    private static Curve levelling(TrackNode end) {
        Curve c = new Curve();
        c.point(Vec.ZERO, new Vec(0, end.direction().y(), Math.hypot(end.direction().x(), end.direction().z())),
                TrackNode.steered(Vec.ZERO, 0, end.pitch(), Section.TRACK).up());
        c.bend(-end.pitch(), 12, Math.abs(end.pitch()) > 60 ? 2 : 1);
        return c;
    }

    /**
     * Where the track of an open plan ends: its last node with the direction the track has there, whatever fixes it.
     * Behind a piece that moves, that is where the piece ends once it has moved.
     */
    static TrackNode end(RidePlan plan) {
        List<TrackNode> nodes = plan.nodes();
        int count = nodes.size();
        Vec from = nodes.get(0).pos();
        Mover cut = null;
        for (int i = 0; i < count - 1; i++) {
            TrackNode node = nodes.get(i);
            Vec to = nodes.get(i + 1).pos();
            if (node.section() == Section.SPUR && i > 0) {
                from = nodes.get(i - 1).pos();
            }
            Vec along = to.minus(from);
            cut = node.section().cuts() && along.length() > 1.0E-6 ? new Mover(node.section(), i, 0, 0, node.setting(),
                    from.plus(along.times(0.5)), along.cross(Vec.UP).unit()) : null;
            if (i < count - 2) {
                from = cut == null ? to : cut.place(to, 1);
            }
        }
        TrackNode last = nodes.get(count - 1);
        TrackNode before = nodes.get(count - 2);
        if (last.steered() && !before.section().straight()) {
            return last;
        }
        Vec along = last.pos().minus(from).unit();
        if (cut != null) {
            along = cut.turn(along, 1);
        }
        double level = Math.hypot(along.x(), along.z());
        float yaw = level < 1.0E-3 ? last.yaw() : Curve.tidy(Math.toDegrees(Math.atan2(-along.x(), along.z())));
        TrackNode end = last.withDirection(true, yaw, Curve.tidy(Math.toDegrees(Math.atan2(along.y(), level))));
        return cut == null ? end : new TrackNode(cut.place(last.pos(), 1), end.steered(), end.yaw(), end.pitch(),
                end.leaning(), end.lean(), end.section(), end.value());
    }

    /** {@code plan} with a drawn part behind its last node, or null when a node would stand in another one's block. */
    static @Nullable RidePlan append(RidePlan plan, TrackNode end, Curve curve, Part part, boolean left) {
        List<TrackNode> nodes = new ArrayList<>(plan.nodes());
        List<Part> parts = new ArrayList<>(plan.parts());
        Set<Cell> taken = new HashSet<>();
        nodes.forEach(n -> taken.add(Cell.of(n.pos())));
        if (!nodes.get(nodes.size() - 2).section().cuts()) {
            nodes.set(nodes.size() - 1, end);
        }
        int count = curve.marks.size();
        for (int i = 0; i < count; i++) {
            Curve.Mark mark = curve.marks.get(i);
            int previous = nodes.size() - 1;
            nodes.set(previous, nodes.get(previous).withSection(mark.section()));
            parts.set(previous, part);
            TrackNode node = null;
            // A node in the block of another one moves a little along the track; the last one stays where it is.
            int reach = i == count - 1 || part == Part.SPUR ? 0 : curve.last() / 12;
            for (int k = 0; k <= 2 * reach && node == null; k++) {
                int at = mark.index() + (k % 2 == 0 ? k / 2 : -(k + 1) / 2);
                if (at > 0 && at < curve.at.size()) {
                    TrackNode tried = curve.node(at, mark.fixed(), Section.TRACK, end.pos(), end.yaw(), left);
                    node = taken.add(Cell.of(tried.pos())) ? tried : null;
                }
            }
            if (node == null) {
                return null;
            }
            nodes.add(node);
            parts.add(Part.STRAIGHT);
        }
        return new RidePlan(nodes, false, parts, plan.cars(), plan.supports(), plan.livery(), plan.trains());
    }

    /** {@code plan} without its last part, or opened again when it is closed; null when only the station is left. */
    public static @Nullable RidePlan removeLast(RidePlan plan) {
        List<TrackNode> nodes = plan.nodes();
        List<Part> parts = plan.parts();
        int stretches = plan.closed() ? nodes.size() : nodes.size() - 1;
        if (stretches < 1) {
            return null;
        }
        Part last = parts.get(stretches - 1);
        int run = 1;
        while (run < stretches && parts.get(stretches - 1 - run) == last) {
            run++;
        }
        int taken;
        if (last == Part.FINISH) {
            taken = run;
        } else if (plan.closed()) {
            // Closed by hand: only the last stretch goes.
            taken = 1;
        } else {
            // Two parts of a kind behind each other look like one long one: every part has its own number of nodes.
            int each = Shapes.of(last, sizes(last)[1]).marks.size();
            taken = run < 2 * each ? run : each + run % each;
        }
        int left = stretches - taken + 1;
        if (left < 2 || !plan.closed() && last == Part.STATION && run == stretches) {
            return null;
        }
        List<TrackNode> rest = new ArrayList<>(nodes.subList(0, left));
        rest.set(left - 1, rest.get(left - 1).withSection(Section.TRACK));
        List<Part> kinds = new ArrayList<>(parts.subList(0, left));
        kinds.set(left - 1, Part.STRAIGHT);
        return new RidePlan(rest, false, kinds, plan.cars(), plan.supports(), plan.livery(), plan.trains());
    }

    /** The smallest, the usual and the biggest size of a card, in blocks: a height, a radius or a length. */
    public static int[] sizes(Part part) {
        return switch (part) {
            case STRAIGHT -> new int[] {3, 10, 60};
            case STATION -> new int[] {6, 18, 40};
            case LIFT_HILL -> new int[] {8, 26, 100};
            case DROP -> new int[] {6, 20, 100};
            case TURN -> new int[] {6, 16, 60};
            case OVERBANK -> new int[] {8, 14, 40};
            case HILL -> new int[] {3, 10, 50};
            case LOOP -> new int[] {8, 18, 60};
            case CORKSCREW -> new int[] {5, 9, 24};
            case ZERO_G_ROLL -> new int[] {6, 14, 50};
            case HEARTLINE_ROLL -> new int[] {16, 30, 80};
            case IMMELMANN, DIVE_LOOP -> new int[] {10, 20, 60};
            case COBRA_ROLL -> new int[] {12, 20, 50};
            case HELIX -> new int[] {8, 14, 40};
            case TOP_HAT -> new int[] {14, 34, 120};
            case BRAKES -> new int[] {6, 16, 40};
            case FINISH -> new int[] {10, 16, 40};
            case CABLE_LIFT -> new int[] {16, 40, 120};
            case LAUNCH -> new int[] {8, 30, 90};
            case BOOSTER -> new int[] {4, 12, 40};
            case BLOCK_BRAKE, HOLDING_BRAKE -> new int[] {6, 16, 60};
            case DROP_TRACK -> new int[] {Section.DROP.least(), Section.DROP.setting(0), Section.DROP.most()};
            case TURNTABLE, TRANSFER -> new int[] {6, 16, 40};
            case SPUR -> new int[] {8, 20, 60};
        };
    }

    /** The sizes of a card on a ride of {@code family}, which is not tall enough for some. */
    public static int[] sizes(Part part, Family family) {
        int[] sizes = sizes(part);
        int most = switch (part) {
            case LIFT_HILL, DROP, HILL, LOOP, CORKSCREW, ZERO_G_ROLL, IMMELMANN, DIVE_LOOP, COBRA_ROLL, TOP_HAT,
                    CABLE_LIFT, SPUR -> Math.max(sizes[0], Math.min(sizes[2], family.limits().tallest()));
            default -> sizes[2];
        };
        return new int[] {sizes[0], Math.min(sizes[1], most), most};
    }

    /** Why {@code family} cannot have {@code part}, the end of a lang key; null when it can. */
    public static @Nullable String refused(Part part, Family family) {
        if (family.limits().inverts()) {
            return null;
        }
        return switch (part) {
            case LOOP, CORKSCREW, ZERO_G_ROLL, HEARTLINE_ROLL, IMMELMANN, DIVE_LOOP, COBRA_ROLL, OVERBANK -> "not_over";
            case TOP_HAT -> "not_steep";
            default -> null;
        };
    }

    /** How many blocks higher than on the ground a station of {@code family} stands, so its riders' legs have room. */
    public static int lift(Family family) {
        return (int) Math.max(0, Math.ceil(family.room().below() - 0.5));
    }

    /** {@code plan} on track of another family. A plan of nothing but a station moves to the height that suits it. */
    public static RidePlan with(RidePlan plan, Family family) {
        RidePlan next = plan.withLivery(plan.livery().with(family));
        int up = lift(family) - lift(plan.livery().family());
        if (up == 0 || plan.closed() || plan.parts().stream().anyMatch(p -> p != Part.STATION && p != Part.STRAIGHT)
                || plan.nodes().size() > 2) {
            return next;
        }
        List<TrackNode> nodes = plan.nodes().stream().map(n -> new TrackNode(n.pos().plus(new Vec(0, up, 0)), n.steered(),
                n.yaw(), n.pitch(), n.leaning(), n.lean(), n.section(), n.value())).toList();
        return new RidePlan(nodes, false, plan.parts(), plan.cars(), plan.supports(), next.livery(), plan.trains());
    }

    /** How much wider the bends of {@code family} are than those of a Steel Coaster, whose riders bear more. */
    static double ease(Family family) {
        return Math.max(1, Family.STEEL.limits().mostSeat() / family.limits().mostSeat());
    }

    /**
     * The size at which a train that arrives at {@code speed} blocks a second is pressed into its seats just right.
     *
     * @param gravity the share of Earth's gravity
     */
    public static int fitting(Part part, double speed, double gravity) {
        return fitting(part, speed, gravity, Family.STEEL);
    }

    /** As above, for the riders of {@code family}. */
    public static int fitting(Part part, double speed, double gravity, Family family) {
        return fitting(part, speed, gravity, family, 1);
    }

    /** As above, for a train of {@code cars}: what holds, moves or drives one has to be long enough for it. */
    public static int fitting(Part part, double speed, double gravity, Family family, int cars) {
        int[] sizes = sizes(part, family);
        double ease = ease(family);
        double g = Math.max(0.05, gravity) * RideForces.EARTH;
        // How high the train would climb before it stopped.
        double climb = speed * speed / (2 * g);
        // The wind takes its share, more of it the longer the way up.
        climb /= 1.02 + 0.0011 * climb;
        double size = switch (part) {
            case TURN, FINISH -> ease * 0.72 * climb;
            case OVERBANK -> ease * 0.6 * climb;
            case HELIX -> ease * 0.75 * climb;
            case HILL, ZERO_G_ROLL -> 0.5 * climb;
            case LOOP -> 0.74 * climb;
            case IMMELMANN -> 0.8 * climb;
            case COBRA_ROLL -> 0.72 * climb;
            case DIVE_LOOP -> 3 * climb;
            case CORKSCREW -> 0.45 * climb;
            case TOP_HAT -> 0.8 * climb;
            // Its press depends on the time it takes, not on its size.
            case HEARTLINE_ROLL -> 2.5 * speed;
            case LAUNCH -> 4 + train(family, cars) / 2.0 + Math.max(0, LAUNCH * LAUNCH - speed * speed) / (2 * PUSH);
            case BOOSTER -> 4 + train(family, cars);
            case BLOCK_BRAKE, HOLDING_BRAKE -> 3 + Math.max(train(family, cars), 1.1 * speed * speed / (2 * STOP));
            case TURNTABLE, TRANSFER -> 2 + train(family, cars);
            // Its first car is higher up than its middle, and it should come to rest before the buffer.
            case SPUR -> 1.05 * climb + 0.4 * train(family, cars) + 2;
            default -> sizes[1];
        };
        return (int) Math.max(sizes[0], Math.min(sizes[2], Math.round(size)));
    }
}
