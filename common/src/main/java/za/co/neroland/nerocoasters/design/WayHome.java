package za.co.neroland.nerocoasters.design;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import org.jetbrains.annotations.Nullable;

import za.co.neroland.nerocoasters.physics.RideForces;
import za.co.neroland.nerocoasters.physics.TestRun;
import za.co.neroland.nerocoasters.ride.Family;
import za.co.neroland.nerocoasters.ride.RideTrack;
import za.co.neroland.nerocoasters.track.Cell;
import za.co.neroland.nerocoasters.track.Section;
import za.co.neroland.nerocoasters.track.TrackNode;
import za.co.neroland.nerocoasters.track.TrackPath;
import za.co.neroland.nerocoasters.track.TrackShape;
import za.co.neroland.nerocoasters.track.Vec;

/**
 * Finds the way from the end of a plan back to its start: straight on, a turn, straight on, a second turn and straight
 * into the brakes before the station. It draws many such ways and takes the shortest that keeps clear of the ride.
 */
final class WayHome {

    private static final double[] RADII = {1, 0.75, 1.35, 0.55};
    private static final double[] LEADS = {0, 10, 25, 50, 90};
    private static final double[] APPROACHES = {0, 10, 30, 60};
    private static final double[] BRAKES = {16, 24, 8, 0};
    /** The share of the way over which the height changes. */
    private static final double[][] CLIMBS = {{0, 1}, {0, 0.65}, {0.35, 1}};
    /** The steepest slope and the sharpest change of slope on the way. */
    private static final double STEEPEST = 0.7;
    private static final double SHARPEST = 0.035;
    /** How far the way keeps from other track. A train passes above or below it a little further away. */
    private static final double CLEAR = 3.2;
    private static final double TALLNESS = 0.7;
    /** The ride and the way start side by side, which is no crossing. */
    private static final double JOIN = 9;
    /** How many ways are looked at closely, and how many of the clear ones are tried with a train. */
    private static final int LOOKS = 600;
    private static final int TRIALS = 6;
    /** The way presses at least this much less than the family's riders can bear. */
    private static final double SPARE = 0.5;
    /** The radius of a turn for every block the train could climb, and the widest turn made for that. */
    private static final double PRESS = 0.68;
    private static final double WIDEST = 48;
    /** Where a turn of every whole number of degrees ends, for a radius of one block: to the side, ahead. */
    private static final double[][] TURNED = turned();

    /** A way: the turns are in radians, to the right when positive. */
    private record Way(double lead, double first, double run, double second, double approach, double brakes, double radius,
            double nextRadius) {

        double length() {
            return lead + arc(first) * radius + run + arc(second) * nextRadius + approach;
        }
    }

    /** One sample of a way seen from above. */
    private record Spot(double x, double z, double heading, double run) {
    }

    /** A way to {@code goal} with the profile of its height and what speaks against it. */
    private record Option(Way way, double[] climb, Vec goal, double cost) {
    }

    /** The ride that is there already. */
    private record There(TrackPath path, Map<Cell, List<Integer>> boxes) {
    }

    private WayHome() {
    }

    /**
     * {@code plan} closed; {@code size} is the least radius of the turns, which are wider when the train is fast.
     *
     * @param gravity the share of Earth's gravity
     */
    static @Nullable RidePlan lay(RidePlan plan, TrackNode end, double size, double gravity) {
        TrackPath path = TrackShape.of(plan.nodes(), false);
        TrackNode first = plan.nodes().get(0);
        Vec into = path.directionOf(0);
        double level = Math.hypot(into.x(), into.z());
        if (level < 0.3) {
            return null;
        }
        double yaw = Math.atan2(-into.x(), into.z());
        double turn = yaw - Math.toRadians(end.yaw());
        // The train comes this fast to the end, and faster still after the way down.
        Family family = plan.livery().family();
        double heavy = family.limits().mostSeat() - SPARE;
        double wider = PRESS * Elements.ease(family);
        RideForces forces = family.forces(gravity, plan.cars());
        List<double[]> stations = RideTrack.stations(path);
        double speed = stations.isEmpty() ? 0 : TestRun.reached(path, forces,
                (stations.get(0)[0] + stations.get(0)[1]) / 2 + forces.reach() / 2)[path.size() - 1];
        // Both as heights on Earth: riders bear as much on every world, but a way down makes a train less fast there.
        double climb = speed * speed / (2 * RideForces.EARTH);
        double down = speed > 0 ? gravity * (end.pos().y() - first.pos().y()) : 0;
        double radius = Math.max(size, Math.min(WIDEST, wider * (climb + 0.35 * Math.max(0, down))));
        double nextRadius = Math.max(size, Math.min(WIDEST, wider * (climb + down)));
        There there = there(path);
        List<Option> options = new ArrayList<>();
        for (double brakes : BRAKES) {
            if (brakes > 0 && first.section() != Section.STATION) {
                continue;
            }
            Vec goal = local(first.pos().minus(new Vec(-Math.sin(yaw), 0, Math.cos(yaw)).times(brakes)), end);
            for (double share : RADII) {
                for (double lead : LEADS) {
                    for (double approach : APPROACHES) {
                        for (Way way : ways(goal, turn, lead, approach, brakes, share * radius, share * nextRadius)) {
                            options.addAll(options(way, goal, share));
                        }
                    }
                }
            }
        }
        options.sort(Comparator.comparingDouble(Option::cost));
        RidePlan clear = null;
        Option nearly = null;
        int fewest = Integer.MAX_VALUE;
        double lightest = Double.MAX_VALUE;
        int trials = 0;
        for (Option option : options.subList(0, Math.min(LOOKS, options.size()))) {
            int hits = hits(option, there, end, fewest);
            if (hits > 0) {
                nearly = hits < fewest ? option : nearly;
                fewest = Math.min(fewest, hits);
                continue;
            }
            RidePlan closed = close(plan, end, option);
            if (closed == null) {
                continue;
            }
            if (speed <= 0) {
                return closed;
            }
            RideTrack ride = RideTrack.of(closed.nodes(), true, forces);
            TestRun run = ride == null ? null : ride.test();
            double press = run == null || !run.finished() ? 1000 : run.mostSeat();
            if (press < lightest) {
                lightest = press;
                clear = closed;
            }
            if (press <= heavy || ++trials >= TRIALS) {
                break;
            }
        }
        return clear != null || nearly == null ? clear : close(plan, end, nearly);
    }

    private static There there(TrackPath path) {
        Map<Cell, List<Integer>> boxes = new HashMap<>();
        for (int i = 0; i < path.size(); i += 4) {
            boxes.computeIfAbsent(box(path.localOf(i).plus(path.origin())), b -> new ArrayList<>()).add(i);
        }
        return new There(path, boxes);
    }

    private static Cell box(Vec at) {
        return Cell.of(new Vec(at.x(), at.y() * TALLNESS, at.z()).times(1 / CLEAR));
    }

    /** {@code at} as seen from {@code end}. */
    private static Vec local(Vec at, TrackNode end) {
        Vec off = at.minus(end.pos());
        double a = Math.toRadians(end.yaw());
        return new Vec(off.x() * Math.cos(a) + off.z() * Math.sin(a), off.y(),
                off.z() * Math.cos(a) - off.x() * Math.sin(a));
    }

    private static Vec world(Vec at, TrackNode end) {
        double a = Math.toRadians(end.yaw());
        return end.pos().plus(new Vec(at.x() * Math.cos(a) - at.z() * Math.sin(a), at.y(),
                at.x() * Math.sin(a) + at.z() * Math.cos(a)));
    }

    /** Every way with these measures from zero towards +z to {@code goal}, where it has turned by {@code turn}. */
    private static List<Way> ways(Vec goal, double turn, double lead, double approach, double brakes, double radius,
            double nextRadius) {
        List<Way> out = new ArrayList<>();
        double x = goal.x() + Math.sin(turn) * approach;
        double z = goal.z() - Math.cos(turn) * approach - lead;
        for (int one = -1; one <= 1; one += 2) {
            for (int two = -1; two <= 1; two += 2) {
                double[] before = miss(0, one, two, x, z, turn, radius, nextRadius);
                if (Math.abs(before[0]) < 1.0E-3 && before[1] >= 0) {
                    out.add(new Way(lead, 0, before[1], two * before[2], approach, brakes, radius, nextRadius));
                }
                int parts = 90;
                for (int i = 1; i <= parts; i++) {
                    double low = 2 * Math.PI * (i - 1) / parts;
                    double high = 2 * Math.PI * i / parts;
                    double[] after = miss(high, one, two, x, z, turn, radius, nextRadius);
                    if (before[0] * after[0] < 0) {
                        boolean up = after[0] > 0;
                        for (int k = 0; k < 40; k++) {
                            double mid = (low + high) / 2;
                            if (miss(mid, one, two, x, z, turn, radius, nextRadius)[0] > 0 == up) {
                                high = mid;
                            } else {
                                low = mid;
                            }
                        }
                        double[] found = miss(low, one, two, x, z, turn, radius, nextRadius);
                        // Where the second turn jumps from none to a full one there is no way.
                        if (Math.abs(found[0]) < 0.01 && found[1] >= 0) {
                            out.add(new Way(lead, one * low, found[1], two * found[2], approach, brakes, radius, nextRadius));
                        }
                    }
                    before = after;
                }
            }
        }
        return out;
    }

    /**
     * After a first turn by {@code angle}: how far the straight then passes beside where it should go, how long it is,
     * and the second turn.
     */
    private static double[] miss(double angle, int one, int two, double x, double z, double turn, double radius,
            double nextRadius) {
        double heading = one * angle;
        double rest = two * (turn - heading) % (2 * Math.PI);
        rest = rest < -1.0E-6 ? rest + 2 * Math.PI : Math.max(0, rest);
        double[] a = turned(angle);
        double[] b = turned(rest);
        double s = Math.sin(heading);
        double c = Math.cos(heading);
        double bx = -two * b[0] * nextRadius;
        double bz = b[1] * nextRadius;
        double dx = x + one * a[0] * radius - (bx * c - bz * s);
        double dz = z - a[1] * radius - (bx * s + bz * c);
        return new double[] {dx * c + dz * s, dz * c - dx * s, rest};
    }

    private static double[] turned(double angle) {
        double f = Math.toDegrees(angle);
        int i = Math.min(TURNED.length - 2, (int) f);
        double t = f - i;
        return new double[] {TURNED[i][0] * (1 - t) + TURNED[i + 1][0] * t, TURNED[i][1] * (1 - t) + TURNED[i + 1][1] * t};
    }

    private static double[][] turned() {
        double[][] out = new double[362][];
        for (int i = 0; i < out.length; i++) {
            List<Spot> spots = new ArrayList<>();
            spots.add(new Spot(0, 0, 0, 0));
            turn(spots, Math.toRadians(i), 1, 200);
            Spot last = spots.get(spots.size() - 1);
            out[i] = new double[] {-last.x(), last.z()};
        }
        return out;
    }

    /** The share of a turn over which it builds up, at either end. */
    private static double ramp(double angle) {
        return Math.min(Curve.RAMP, Math.toRadians(45) / Math.max(1.0E-9, Math.abs(angle)));
    }

    /** The length of a turn for every block of its radius. */
    private static double arc(double angle) {
        return Math.abs(angle) / (1 - ramp(angle));
    }

    private static void turn(List<Spot> spots, double angle, double radius, int steps) {
        double ramp = ramp(angle);
        double length = arc(angle) * radius / steps;
        Spot at = spots.get(spots.size() - 1);
        for (int i = 0; i < steps; i++) {
            double by = angle / (1 - ramp) / steps * Curve.strength((i + 0.5) / steps, ramp);
            double mid = at.heading() + by / 2;
            at = new Spot(at.x() - Math.sin(mid) * length, at.z() + Math.cos(mid) * length, at.heading() + by,
                    at.run() + length);
            spots.add(at);
        }
    }

    /** The way seen from above, sampled about every half block; {@code marks} gets the samples that become nodes. */
    private static List<Spot> drawn(Way way, Vec goal, boolean sloping, List<Integer> marks) {
        List<Spot> spots = new ArrayList<>();
        spots.add(new Spot(0, 0, 0, 0));
        double piece = sloping ? 18 : 60;
        straight(spots, way.lead(), piece, marks);
        curve(spots, way.first(), way.radius(), marks);
        straight(spots, way.run(), piece, marks);
        curve(spots, way.second(), way.nextRadius(), marks);
        straight(spots, way.approach(), piece, marks);
        // What the table of turns is off by is spread over the way.
        Spot last = spots.get(spots.size() - 1);
        double dx = goal.x() - last.x();
        double dz = goal.z() - last.z();
        for (int i = 0; i < spots.size(); i++) {
            Spot s = spots.get(i);
            double t = s.run() / last.run();
            spots.set(i, new Spot(s.x() + dx * t, s.z() + dz * t, s.heading(), s.run()));
        }
        return spots;
    }

    private static void straight(List<Spot> spots, double length, double piece, List<Integer> marks) {
        if (length < 1.0E-3) {
            return;
        }
        int pieces = (int) Math.ceil(length / piece);
        int each = Math.max(1, (int) Math.ceil(2 * length / pieces));
        for (int k = 0; k < pieces; k++) {
            for (int i = 0; i < each; i++) {
                Spot at = spots.get(spots.size() - 1);
                double by = length / pieces / each;
                spots.add(new Spot(at.x() - Math.sin(at.heading()) * by, at.z() + Math.cos(at.heading()) * by,
                        at.heading(), at.run() + by));
            }
            // A short straight only makes its neighbours longer.
            if (length > 4 || spots.size() < 4) {
                marks.add(spots.size() - 1);
            }
        }
    }

    private static void curve(List<Spot> spots, double angle, double radius, List<Integer> marks) {
        if (Math.abs(angle) < 1.0E-6) {
            return;
        }
        int pieces = (int) Math.ceil(Math.toDegrees(Math.abs(angle)) / 40 - 1.0E-6);
        int each = Math.max(6, (int) Math.ceil(2 * arc(angle) * radius / pieces));
        int from = spots.size() - 1;
        turn(spots, angle, radius, pieces * each);
        for (int k = 1; k <= pieces; k++) {
            marks.add(from + k * each);
        }
    }

    private static double height(double[] climb, double t) {
        return Curve.smoother((t - climb[0]) / (climb[1] - climb[0]));
    }

    /** {@code flat} with every height profile that suits it, also with full turns more when it has far to go. */
    private static List<Option> options(Way flat, Vec goal, double share) {
        List<Option> out = new ArrayList<>();
        // A full turn more changes nothing about where a turn of at least a half ends.
        int most = Math.abs(flat.second()) < Math.PI ? 0 : 3;
        for (int more = 0; more <= most && out.isEmpty(); more++) {
            Way way = new Way(flat.lead(), flat.first(), flat.run(),
                    flat.second() + Math.signum(flat.second()) * more * 2 * Math.PI, flat.approach(), flat.brakes(),
                    flat.radius(), flat.nextRadius());
            double length = way.length();
            if (length < 6) {
                continue;
            }
            for (double[] climb : CLIMBS) {
                double over = length * (climb[1] - climb[0]);
                double high = Math.abs(goal.y());
                if (1.875 * high / over > STEEPEST || 5.8 * high / (over * over) > SHARPEST) {
                    continue;
                }
                double cost = length + 6 * (Math.abs(way.first()) + Math.abs(way.second()))
                        + 2.5 * Math.abs(way.brakes() - 16) + 25 * Math.abs(Math.log(share))
                        + 0.1 * (length - over);
                out.add(new Option(way, climb, goal, cost));
                if (high < 1) {
                    break;
                }
            }
        }
        return out;
    }

    /** How many blocks of a way are too close to the ride or to the way itself; it stops counting at {@code most}. */
    private static int hits(Option option, There there, TrackNode end, int most) {
        Way way = option.way();
        double[] climb = option.climb();
        Vec goal = option.goal();
        List<Spot> spots = drawn(way, goal, true, new ArrayList<>());
        TrackPath path = there.path();
        double length = spots.get(spots.size() - 1).run();
        Map<Cell, List<Spot>> own = new HashMap<>();
        Map<Spot, Vec> placed = new HashMap<>();
        int hits = 0;
        for (int i = 0; i < spots.size() && hits < most; i += 2) {
            Spot spot = spots.get(i);
            Vec at = world(new Vec(spot.x(), goal.y() * height(climb, spot.run() / length), spot.z()), end);
            Cell box = box(at);
            boolean hit = false;
            for (int x = -1; x <= 1 && !hit; x++) {
                for (int y = -1; y <= 1 && !hit; y++) {
                    for (int z = -1; z <= 1 && !hit; z++) {
                        Cell near = new Cell(box.x() + x, box.y() + y, box.z() + z);
                        for (int j : there.boxes().getOrDefault(near, List.of())) {
                            double s = j * path.step();
                            boolean joins = spot.run() + path.length() - s < JOIN || length - spot.run() + way.brakes() + s < JOIN;
                            hit |= !joins && close(at, path.localOf(j).plus(path.origin()));
                        }
                        for (Spot other : own.getOrDefault(near, List.of())) {
                            hit |= spot.run() - other.run() > 2 * JOIN && close(at, placed.get(other));
                        }
                    }
                }
            }
            hits += hit ? 1 : 0;
            own.computeIfAbsent(box, b -> new ArrayList<>()).add(spot);
            placed.put(spot, at);
        }
        return hits;
    }

    private static boolean close(Vec a, Vec b) {
        double x = a.x() - b.x();
        double y = (a.y() - b.y()) * TALLNESS;
        double z = a.z() - b.z();
        return x * x + y * y + z * z < CLEAR * CLEAR;
    }

    /** {@code plan} closed by this way; null when a node has no block of its own. */
    private static @Nullable RidePlan close(RidePlan plan, TrackNode end, Option option) {
        Way way = option.way();
        Vec goal = option.goal();
        List<Integer> marks = new ArrayList<>();
        List<Spot> spots = drawn(way, goal, Math.abs(goal.y()) > 0.5, marks);
        double length = spots.get(spots.size() - 1).run();
        Curve curve = new Curve();
        for (int i = 1; i < spots.size(); i++) {
            Spot spot = spots.get(i);
            double t = spot.run() / length;
            double slope = goal.y() * (height(option.climb(), Math.min(1, t + 1.0E-3)) - height(option.climb(), Math.max(0, t - 1.0E-3)))
                    / (Math.min(1, t + 1.0E-3) - Math.max(0, t - 1.0E-3)) / length;
            Vec along = new Vec(-Math.sin(spot.heading()), slope, Math.cos(spot.heading())).unit();
            curve.point(new Vec(spot.x(), goal.y() * height(option.climb(), t), spot.z()), along, Vec.UP.without(along).unit());
        }
        int next = 0;
        for (int mark : marks) {
            // The way ends at the brakes, or at the first node, which is there already.
            if (mark < curve.last() && mark > next) {
                curve.marks.add(new Curve.Mark(mark, false, Section.TRACK));
                next = mark;
            }
        }
        if (way.brakes() > 0) {
            curve.mark(false);
        }
        RidePlan laid = curve.marks.isEmpty() ? plan : Elements.append(plan, end, curve, Part.FINISH, false);
        if (laid == null || laid.nodes().size() < 3) {
            return null;
        }
        List<TrackNode> nodes = new ArrayList<>(laid.nodes());
        List<Part> parts = new ArrayList<>(laid.parts());
        int last = nodes.size() - 1;
        nodes.set(last, nodes.get(last).withSection(way.brakes() > 0 ? Section.BRAKE : Section.TRACK));
        parts.set(last, Part.FINISH);
        return new RidePlan(nodes, true, parts, plan.cars(), plan.supports(), plan.livery(), plan.trains());
    }
}
