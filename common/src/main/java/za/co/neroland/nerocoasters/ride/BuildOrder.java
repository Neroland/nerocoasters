package za.co.neroland.nerocoasters.ride;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Predicate;

import org.jetbrains.annotations.Nullable;

import za.co.neroland.nerocoasters.track.Cell;
import za.co.neroland.nerocoasters.track.Section;
import za.co.neroland.nerocoasters.track.Support;
import za.co.neroland.nerocoasters.track.TrackNode;
import za.co.neroland.nerocoasters.track.TrackPath;
import za.co.neroland.nerocoasters.track.TrackShape;
import za.co.neroland.nerocoasters.track.Vec;

/**
 * Every block of a ride in the order a Builder Cart lays them: along the track from the station, and the support of a
 * spot before the track on it. Plain Java, so it can be worked out in the background. Immutable.
 *
 * @param start  how far the station is from the first node, along the track
 * @param length of the track
 */
public record BuildOrder(List<Step> steps, double start, double length, boolean closed) {

    /** One block, and how far from the station it is along the track. */
    public record Step(Cell cell, double at) {
    }

    private record Post(double at, List<Cell> cells) {
    }

    /** The first step from number {@code from} on whose block is {@code wanted}; null when there is none. */
    public @Nullable Step next(int from, Predicate<Cell> wanted) {
        for (int i = from; i < steps.size(); i++) {
            if (wanted.test(steps.get(i).cell())) {
                return steps.get(i);
            }
        }
        return null;
    }

    public static BuildOrder of(List<TrackNode> nodes, boolean closed, List<Support> supports) {
        TrackPath path = TrackShape.of(nodes, closed);
        double length = path == null ? 0 : path.length();
        boolean round = path != null && path.closed();
        double start = 0;
        if (round) {
            for (int i = 0; i < nodes.size(); i++) {
                if (nodes.get(i).section() == Section.STATION) {
                    start = path.nodeAt(i);
                    break;
                }
            }
        }
        Map<Cell, Double> track = new LinkedHashMap<>();
        for (int i = 0; i < nodes.size(); i++) {
            track.put(Cell.of(nodes.get(i).pos()), path == null ? 0 : from(start, path.nodeAt(i), length, round));
        }
        if (path != null) {
            for (int i = 0; i < path.size(); i++) {
                track.putIfAbsent(Cell.of(path.origin().plus(path.localOf(i))),
                        from(start, i * path.step(), length, round));
            }
        }
        List<Step> along = new ArrayList<>();
        track.forEach((cell, at) -> along.add(new Step(cell, at)));
        along.sort(Comparator.comparingDouble(Step::at));

        if (along.isEmpty()) {
            return upwards(supports);
        }
        List<Post> posts = new ArrayList<>();
        for (Support support : supports) {
            posts.add(new Post(spot(support, along), support.cells().stream().filter(c -> !track.containsKey(c)).toList()));
        }
        posts.sort(Comparator.comparingDouble(Post::at));
        List<Step> steps = new ArrayList<>();
        int next = 0;
        for (Step step : along) {
            for (; next < posts.size() && posts.get(next).at <= step.at; next++) {
                Post post = posts.get(next);
                post.cells.forEach(cell -> steps.add(new Step(cell, post.at)));
            }
            steps.add(step);
        }
        return new BuildOrder(List.copyOf(steps), start, length, round);
    }

    /** A frame without a track, from the ground up; how far a block is from the start is how high it is. */
    private static BuildOrder upwards(List<Support> supports) {
        int bottom = supports.stream().mapToInt(Support::bottom).min().orElse(0);
        List<Step> steps = new ArrayList<>();
        for (Support support : supports) {
            support.cells().forEach(cell -> steps.add(new Step(cell, cell.y() - bottom)));
        }
        steps.sort(Comparator.comparingDouble(Step::at));
        return new BuildOrder(List.copyOf(steps), 0, steps.isEmpty() ? 0 : steps.get(steps.size() - 1).at(), false);
    }

    private static double from(double start, double at, double length, boolean round) {
        double d = at - start;
        return round && d < 0 ? d + length : d;
    }

    /** Where along the track the block over {@code support} is. */
    private static double spot(Support support, List<Step> along) {
        double nearest = Double.MAX_VALUE;
        double at = 0;
        for (Step step : along) {
            Vec m = step.cell.middle();
            double dx = m.x() - support.x();
            double dy = m.y() - support.top();
            double dz = m.z() - support.z();
            double d = dx * dx + dy * dy + dz * dz;
            if (d < nearest) {
                nearest = d;
                at = step.at;
            }
        }
        return at;
    }
}
