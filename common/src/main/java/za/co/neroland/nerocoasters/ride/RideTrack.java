package za.co.neroland.nerocoasters.ride;

import java.util.ArrayList;
import java.util.List;

import org.jetbrains.annotations.Nullable;

import za.co.neroland.nerocoasters.physics.RideForces;
import za.co.neroland.nerocoasters.physics.TestRun;
import za.co.neroland.nerocoasters.physics.TrainMotion;
import za.co.neroland.nerocoasters.track.Mover;
import za.co.neroland.nerocoasters.track.Section;
import za.co.neroland.nerocoasters.track.Spur;
import za.co.neroland.nerocoasters.track.TrackNode;
import za.co.neroland.nerocoasters.track.TrackPath;
import za.co.neroland.nerocoasters.track.TrackShape;

/**
 * Everything worked out from a ride's nodes. Plain Java and immutable; the server works it out on a background thread.
 *
 * @param path    the track, leaned
 * @param lean    the lean added to each block of track, in tenths of a degree (what a client is sent)
 * @param forces  the train these sums were done for
 * @param stops   where the first car stands with the train in the middle of each station, in blocks from the first node
 * @param holds   where trains can wait, in the order they pass them
 * @param weak    where one could, if it came away from there again
 * @param longest the most cars that fit every station, every piece of track that moves and every spur; 0 without a station
 * @param test    an empty train's trip round, or null when the track is no circuit or has no station
 */
public record RideTrack(TrackPath path, short[] lean, RideForces forces, double[] stops, List<Hold> holds, List<Hold> weak, int longest,
        @Nullable TestRun test) {

    /** The most cars on one train, whatever its kind. */
    public static final int MOST_CARS = 8;
    /** The most trains on one ride. */
    public static final int MOST_TRAINS = 8;
    private static final short[] LEVEL = new short[0];

    /** Works out the track through {@code nodes}; null with fewer than two of them. */
    public static @Nullable RideTrack of(List<TrackNode> nodes, boolean closed, RideForces forces) {
        TrackPath flat = TrackShape.of(nodes, closed);
        if (flat == null) {
            return null;
        }
        List<double[]> stations = closed ? stations(flat) : List.of();
        if (stations.isEmpty()) {
            return new RideTrack(flat, LEVEL, forces, new double[0], List.of(), List.of(), 0, null);
        }
        double[] stops = new double[stations.size()];
        double shortest = Double.MAX_VALUE;
        for (int i = 0; i < stops.length; i++) {
            double[] station = stations.get(i);
            stops[i] = (station[0] + station[1]) / 2 + forces.reach() / 2;
            shortest = Math.min(shortest, station[1] - station[0]);
        }
        for (Mover mover : flat.movers()) {
            shortest = Math.min(shortest, mover.to() - mover.from());
        }
        for (Spur spur : flat.spurs()) {
            shortest = Math.min(shortest, spur.end() - spur.enter() - TrainMotion.BUFFER);
        }
        int longest = longest(shortest, forces);
        short[] lean = tenths(TestRun.lean(flat, forces, stops[0], fixed(flat, nodes)));
        TrackPath path = flat.leaned(degrees(lean));
        List<Hold> holds = new ArrayList<>(Hold.of(path, forces));
        List<Hold> weak = new ArrayList<>();
        // Without one of them the one before has further to go, so ask again.
        for (List<Hold> found = Hold.weak(holds, path, forces); !found.isEmpty(); found = Hold.weak(holds, path, forces)) {
            weak.addAll(found);
            holds.removeAll(found);
        }
        return new RideTrack(path, lean, forces, stops, List.copyOf(holds), List.copyOf(weak), longest,
                TestRun.of(path, forces, stops[0]));
    }

    /** The most cars that fit a station of this length. */
    public static int longest(double station, RideForces forces) {
        return Math.min(forces.mostCars(), 1 + (int) Math.max(0, (station - forces.spacing()) / forces.spacing()));
    }

    /** The most trains that can go round at once. */
    public int mostTrains() {
        return Hold.mostTrains(holds);
    }

    /** The first stop after {@code distance}, as a distance that counts on over every lap; NaN without a station. */
    public double nextStop(double distance) {
        double best = Double.NaN;
        for (double stop : stops) {
            double laps = Math.floor((distance - stop) / path.length()) + 1;
            double at = stop + laps * path.length();
            if (at - distance < 0.5) {
                at += path.length();
            }
            if (Double.isNaN(best) || at < best) {
                best = at;
            }
        }
        return best;
    }

    /** The start and end of every station, in blocks from the first node; one across the first node ends past the length. */
    public static List<double[]> stations(TrackPath track) {
        return pieces(track, Section.STATION);
    }

    /** The same for any kind of section. */
    public static List<double[]> pieces(TrackPath track, Section kind) {
        List<double[]> out = new ArrayList<>();
        int size = track.size();
        int first = 0;
        while (track.closed() && first < size && track.sectionOf(first) == kind) {
            first++;
        }
        if (first == size) {
            return out;
        }
        int from = -1;
        for (int k = 0; k <= size; k++) {
            boolean on = (track.closed() || k < size) && track.sectionOf((first + k) % size) == kind;
            if (on && from < 0) {
                from = first + k;
            } else if (!on && from >= 0) {
                double start = from * track.step();
                double end = (first + k) * track.step();
                double back = start >= track.length() ? track.length() : 0;
                out.add(new double[] {start - back, end - back});
                from = -1;
            }
        }
        out.sort((a, b) -> Double.compare(a[0], b[0]));
        return out;
    }

    /** The samples beside a node with its own lean, which keep it. */
    public static boolean[] fixed(TrackPath track, List<TrackNode> nodes) {
        boolean[] fixed = new boolean[track.size()];
        int count = nodes.size();
        for (int n = 0; n < count; n++) {
            if (!nodes.get(n).leaning()) {
                continue;
            }
            double at = track.nodeAt(n);
            // An open track has nothing beyond its ends.
            double before = !track.closed() && n == 0 ? at - 1.0E-6 : track.nodeAt((n + count - 1) % count);
            double after = !track.closed() && n == count - 1 ? at + 1.0E-6 : track.nodeAt((n + 1) % count);
            double from = at - (at > before ? at - before : at - before + track.length()) / 2;
            double to = at + (after > at ? after - at : after - at + track.length()) / 2;
            for (double s = from; s < to; s += track.step() / 2) {
                fixed[track.index(s)] = true;
            }
        }
        return fixed;
    }

    /** What is sent, from a lean in degrees. */
    public static short[] tenths(float[] degrees) {
        short[] out = new short[degrees.length];
        for (int i = 0; i < out.length; i++) {
            out[i] = (short) Math.round(degrees[i] * 10);
        }
        return out;
    }

    /** What {@link TrackPath#leaned} takes, from what is sent. */
    public static float[] degrees(short[] tenths) {
        float[] out = new float[tenths.length];
        for (int i = 0; i < out.length; i++) {
            out[i] = tenths[i] / 10F;
        }
        return out;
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
        return "RideTrack[" + Math.round(path.length()) + " blocks, " + stops.length + " stations]";
    }
}
