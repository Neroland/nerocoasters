package za.co.neroland.nerocoasters.map;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.BitSet;
import java.util.Deque;
import java.util.List;

import za.co.neroland.nerocoasters.track.TrackNode;
import za.co.neroland.nerocoasters.track.TrackPath;
import za.co.neroland.nerocoasters.track.Vec;

/** A track seen from above, with no more points than a map needs. */
public final class TrackLine {

    /** The most points one ride takes. */
    public static final int MOST_POINTS = 384;
    /** How far the line may leave the track, in blocks, unless it needs too many points. */
    private static final double CLOSE = 0.75;

    private TrackLine() {
    }

    /** The line of {@code path}: x and z in turn, one list of points for each stretch between two gaps. */
    public static List<int[]> of(TrackPath path) {
        int every = Math.max(1, (int) Math.round(1 / path.step()));
        List<List<double[]>> stretches = new ArrayList<>();
        List<double[]> now = new ArrayList<>();
        int last = path.size() - 1;
        for (int i = 0; i <= last; i++) {
            boolean ends = path.seamAfter(i);
            if (i % every == 0 || i == last || ends || now.isEmpty()) {
                Vec at = path.origin().plus(path.localOf(i));
                now.add(new double[] {at.x(), at.z()});
            }
            if (ends) {
                stretches.add(now);
                now = new ArrayList<>();
            }
        }
        if (path.closed() && !now.isEmpty() && !path.seamAfter(last)) {
            Vec first = path.position(0);
            now.add(new double[] {first.x(), first.z()});
        }
        stretches.add(now);
        return thinned(stretches);
    }

    /** Straight from node to node, for a track whose shape is not worked out yet. */
    public static List<int[]> of(List<TrackNode> nodes, boolean closed) {
        List<double[]> points = new ArrayList<>();
        for (TrackNode node : nodes) {
            points.add(new double[] {node.pos().x(), node.pos().z()});
        }
        if (closed && !points.isEmpty()) {
            points.add(points.get(0));
        }
        return thinned(List.of(points));
    }

    private static List<int[]> thinned(List<List<double[]>> stretches) {
        for (double close = CLOSE;; close *= 2) {
            List<int[]> out = new ArrayList<>();
            int points = 0;
            for (List<double[]> stretch : stretches) {
                int[] line = thinned(stretch, close);
                if (line.length >= 4) {
                    out.add(line);
                    points += line.length / 2;
                }
            }
            if (points <= MOST_POINTS || close > 1.0E6) {
                return out;
            }
        }
    }

    /** Leaves out the points that lie within {@code close} blocks of the line without them. */
    private static int[] thinned(List<double[]> points, double close) {
        if (points.size() < 2) {
            return new int[0];
        }
        BitSet kept = new BitSet();
        kept.set(0);
        kept.set(points.size() - 1);
        Deque<int[]> open = new ArrayDeque<>();
        open.push(new int[] {0, points.size() - 1});
        while (!open.isEmpty()) {
            int[] span = open.pop();
            double most = close;
            int far = -1;
            for (int i = span[0] + 1; i < span[1]; i++) {
                double off = distance(points.get(i), points.get(span[0]), points.get(span[1]));
                if (off > most) {
                    most = off;
                    far = i;
                }
            }
            if (far > 0) {
                kept.set(far);
                open.push(new int[] {span[0], far});
                open.push(new int[] {far, span[1]});
            }
        }
        int[] out = new int[kept.cardinality() * 2];
        int n = 0;
        for (int i = kept.nextSetBit(0); i >= 0; i = kept.nextSetBit(i + 1)) {
            int x = (int) Math.floor(points.get(i)[0]);
            int z = (int) Math.floor(points.get(i)[1]);
            if (n == 0 || out[n - 2] != x || out[n - 1] != z) {
                out[n++] = x;
                out[n++] = z;
            }
        }
        return Arrays.copyOf(out, n);
    }

    private static double distance(double[] p, double[] a, double[] b) {
        double x = b[0] - a[0];
        double z = b[1] - a[1];
        double length = x * x + z * z;
        double t = length == 0 ? 0 : Math.max(0, Math.min(1, ((p[0] - a[0]) * x + (p[1] - a[1]) * z) / length));
        return Math.hypot(p[0] - a[0] - t * x, p[1] - a[1] - t * z);
    }

    /** {@code line} in pieces of at most {@code most} points, each starting where the one before it ends. */
    static List<int[]> pieces(int[] line, int most) {
        List<int[]> out = new ArrayList<>();
        int points = line.length / 2;
        for (int from = 0; from < points - 1; from += most - 1) {
            out.add(Arrays.copyOfRange(line, from * 2, Math.min(points, from + most) * 2));
        }
        return out;
    }
}
