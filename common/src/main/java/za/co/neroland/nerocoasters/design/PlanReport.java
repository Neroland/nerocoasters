package za.co.neroland.nerocoasters.design;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.EnumSet;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

import org.jetbrains.annotations.Nullable;

import za.co.neroland.nerocoasters.physics.Force;
import za.co.neroland.nerocoasters.physics.Rating;
import za.co.neroland.nerocoasters.physics.RideForces;
import za.co.neroland.nerocoasters.physics.TestRun;
import za.co.neroland.nerocoasters.ride.Family;
import za.co.neroland.nerocoasters.ride.RideTrack;
import za.co.neroland.nerocoasters.track.Cell;
import za.co.neroland.nerocoasters.track.TrackCells;
import za.co.neroland.nerocoasters.track.TrackPath;
import za.co.neroland.nerocoasters.track.TrackShape;
import za.co.neroland.nerocoasters.track.Vec;

/**
 * Everything the Ride Designer tells about a plan, worked out from the plan alone. Plain Java, so it runs in the
 * background; what the world is in the way of is found separately.
 *
 * @param path       the leaned track; null with fewer than two nodes
 * @param lean       as {@code RideTrack.lean()}
 * @param track      the blocks of track, without the nodes' own
 * @param run        an empty train's trip: all the way round, or on an open plan from the station as far as it goes;
 *                   null without a station
 * @param rating     of a ride that can be ridden, else {@link Rating#NONE}
 * @param seat       how hard riders are pressed into the seat, one value a block, in tenths of their weight; blocks the
 *                   train did not reach have {@link #UNREACHED}; empty without a run
 * @param endSpeed   the speed the train reaches the end of an open plan with, in blocks a second
 * @param height     from the lowest to the highest point of the track, in blocks
 * @param problems   heaviest first
 */
public record PlanReport(@Nullable TrackPath path, short[] lean, Set<Cell> track, @Nullable TestRun run, Rating rating,
        short[] seat, double endSpeed, double height, List<Found> problems) {

    public static final short UNREACHED = Short.MIN_VALUE;

    /** The longest ride, in blocks. */
    public static final double LONGEST = 4000;
    /** Two stretches of track closer than this run into each other, unless they are neighbours along the way. */
    private static final double CLEAR = 1.5;
    private static final double ELSEWHERE = 6;
    /** Track this far inside the room a train needs is in its way. */
    private static final double SLACK = 0.4;
    /** Track whose up points further down than this is upside down. */
    public static final double OVER = -0.1;
    /** The boxes that near track is looked for in, in blocks. */
    private static final double BOX = 4;

    /**
     * A problem and where it is.
     *
     * @param at    in blocks from the first node
     * @param value how bad it is, where that is a number
     */
    public record Found(Problem problem, double at, double value) {
    }

    /** @param gravity the share of Earth's gravity */
    public static PlanReport of(RidePlan plan, double gravity) {
        List<Found> found = new ArrayList<>();
        TrackPath flat = TrackShape.of(plan.nodes(), plan.closed());
        if (flat == null) {
            found.add(new Found(Problem.NO_STATION, 0, 0));
            found.add(new Found(Problem.OPEN, 0, 0));
            return new PlanReport(null, new short[0], Set.of(), null, Rating.NONE, new short[0], 0, 0, List.copyOf(found));
        }
        Family family = plan.livery().family();
        RideForces forces = family.forces(gravity, plan.cars());
        List<double[]> stations = RideTrack.stations(flat);
        if (!plan.closed()) {
            found.add(new Found(Problem.OPEN, flat.length(), 0));
        }
        if (flat.length() > LONGEST) {
            found.add(new Found(Problem.TOO_LONG, LONGEST, flat.length()));
        }
        TrackPath path = flat;
        short[] lean = new short[0];
        TestRun run = null;
        Rating rating = Rating.NONE;
        short[] seat = new short[0];
        double endSpeed = 0;
        if (stations.isEmpty()) {
            found.add(new Found(Problem.NO_STATION, 0, 0));
        } else {
            for (double[] station : stations) {
                int longest = RideTrack.longest(station[1] - station[0], forces);
                if (longest < plan.cars()) {
                    found.add(new Found(Problem.STATION_TOO_SHORT, flat.onTrack(station[0]), longest));
                    break;
                }
            }
            double start = (stations.get(0)[0] + stations.get(0)[1]) / 2 + forces.reach() / 2;
            lean = RideTrack.tenths(TestRun.lean(flat, forces, TestRun.reached(flat, forces, start),
                    RideTrack.fixed(flat, plan.nodes())));
            path = flat.leaned(RideTrack.degrees(lean));
            run = TestRun.of(path, forces, start);
            float[] speeds = run.finished() ? run.speeds() : TestRun.reached(path, forces, start);
            endSpeed = plan.closed() ? 0 : speeds[speeds.length - 1];
            if (!run.finished()) {
                found.add(new Found(Problem.STALLS, run.stalledAt(), 0));
            } else if (plan.closed()) {
                rating = Rating.of(path, run, kinds(plan), gravity);
            }
            seat = seats(path, forces, speeds, family.limits(), found);
        }
        Found crossing = crossing(path, family.room());
        if (crossing != null) {
            found.add(crossing);
        }
        double low = Double.MAX_VALUE;
        double high = -Double.MAX_VALUE;
        int top = 0;
        int over = -1;
        for (int i = 0; i < path.size(); i++) {
            double y = path.localOf(i).y();
            low = Math.min(low, y);
            if (y > high) {
                high = y;
                top = i;
            }
            over = over < 0 && path.upOf(i).y() < OVER ? i : over;
        }
        if (over >= 0 && !family.limits().inverts()) {
            found.add(new Found(Problem.NO_INVERSIONS, over * path.step(), 0));
        }
        if (high - low > family.limits().tallest() + 1) {
            found.add(new Found(Problem.TOO_TALL, top * path.step(), family.limits().tallest()));
        }
        found.sort(Comparator.comparingInt((Found f) -> -f.problem().weight()).thenComparingDouble(Found::at));
        return new PlanReport(path, lean, TrackCells.of(path, plan.nodes()), run, rating, seat, endSpeed, high - low,
                List.copyOf(found));
    }

    /** The different parts of a plan; plain track does not count. */
    private static int kinds(RidePlan plan) {
        Set<Part> kinds = EnumSet.copyOf(plan.parts());
        kinds.remove(Part.STRAIGHT);
        return kinds.size();
    }

    /** How hard riders are pressed at every block, and the worst spots as problems. */
    private static short[] seats(TrackPath path, RideForces forces, float[] speeds, Family.Limits limits,
            List<Found> found) {
        short[] seat = new short[(int) Math.ceil(path.length())];
        Arrays.fill(seat, UNREACHED);
        Found heavy = null;
        Found light = null;
        Found aside = null;
        for (int i = 0; i < speeds.length; i++) {
            if (speeds[i] <= 0) {
                continue;
            }
            double at = i * path.step();
            Force force = Force.at(path, at, speeds[i], forces.gravity());
            int block = Math.min(seat.length - 1, (int) at);
            if (seat[block] == UNREACHED) {
                seat[block] = (short) Math.max(-32_000, Math.min(32_000, Math.round(force.seat() * 10)));
            }
            if (force.seat() > limits.mostSeat() && (heavy == null || force.seat() > heavy.value())) {
                heavy = new Found(Problem.TOO_HEAVY, at, force.seat());
            }
            if (force.seat() < limits.leastSeat() && (light == null || force.seat() < light.value())) {
                light = new Found(Problem.TOO_LIGHT, at, force.seat());
            }
            double side = Math.abs(force.side());
            if (side > limits.mostSide() && (aside == null || side > aside.value())) {
                aside = new Found(Problem.TOO_SIDEWAYS, at, side);
            }
        }
        for (Found one : new Found[] {heavy, light, aside}) {
            if (one != null) {
                found.add(one);
            }
        }
        return seat;
    }

    /** The first spot where the track comes closer to an earlier part of itself than a train needs, or null. */
    private static @Nullable Found crossing(TrackPath path, Family.Room room) {
        // Every point is only compared with those in the boxes around its own.
        Map<Cell, List<Integer>> boxes = new HashMap<>();
        double length = path.length();
        for (int i = 0; i < path.size(); i += 2) {
            Vec at = path.localOf(i);
            Cell box = Cell.of(at.times(1 / BOX));
            for (int x = -1; x <= 1; x++) {
                for (int y = -1; y <= 1; y++) {
                    for (int z = -1; z <= 1; z++) {
                        for (int j : boxes.getOrDefault(new Cell(box.x() + x, box.y() + y, box.z() + z), List.of())) {
                            double along = (i - j) * path.step();
                            along = path.closed() ? Math.min(along, length - along) : along;
                            if (along <= ELSEWHERE) {
                                continue;
                            }
                            Vec way = path.localOf(j).minus(at);
                            if (way.length() < CLEAR || inRoom(path, i, way, room) || inRoom(path, j, way.times(-1), room)) {
                                return new Found(Problem.CROSSES, i * path.step(), way.length());
                            }
                        }
                    }
                }
            }
            boxes.computeIfAbsent(box, b -> new ArrayList<>()).add(i);
        }
        return null;
    }

    /** Whether what is {@code way} off sample {@code i} is where a train goes there. */
    private static boolean inRoom(TrackPath path, int i, Vec way, Family.Room room) {
        Vec up = path.upOf(i);
        double high = way.dot(up);
        return high < room.above() - SLACK && high > SLACK - Math.max(room.below(), CLEAR)
                && Math.abs(way.dot(path.directionOf(i).cross(up))) < room.beside() - SLACK
                && Math.abs(way.dot(path.directionOf(i))) < CLEAR;
    }

    /** Whether a train comes round and riders may be let on. */
    public boolean rideable() {
        return run != null && run.finished() && path != null && path.closed();
    }

    @Override
    public boolean equals(Object o) {
        return this == o;
    }

    @Override
    public int hashCode() {
        return System.identityHashCode(this);
    }

    @Override
    public String toString() {
        return "PlanReport[" + problems.size() + " problems]";
    }
}
