package za.co.neroland.nerocoasters.track;

import java.util.List;

/**
 * A finished track: evenly spaced samples along the centre line, about {@link TrackShape#SPACING} apart. Each sample
 * holds the position, the direction of travel, the up direction (lean included), how sharply the track bends and what
 * the track does there. Distances are in blocks from the first node; on a closed track they wrap around.
 *
 * <p>The line can break off at a seam: where a drop track or a turntable takes the train to another place, and at the end
 * of a spur, where it turns back. Nothing is ever blended across a seam.
 */
public final class TrackPath {

    final int size;
    final double step;
    final boolean closed;
    /** Three values per sample. */
    final float[] pos;
    final float[] dir;
    final float[] up;
    final float[] bend;
    final byte[] section;
    /** What the section is set to at every sample; 0 for the usual. */
    final short[] value;
    /** Per sample: a heading in degrees that turns only as the rider's own heading does; it never flips in a loop. */
    final float[] heading;
    /** The distance of every node. */
    final double[] nodeAt;
    /** Positions are stored relative to this point, so they keep their precision far from the world's centre. */
    final Vec origin;
    /** Where the line breaks off, in order. */
    final double[] seams;
    final List<Mover> movers;
    final List<Spur> spurs;

    TrackPath(int size, double step, boolean closed, float[] pos, float[] dir, float[] up, float[] bend, byte[] section,
            short[] value, float[] heading, double[] nodeAt, Vec origin, double[] seams, List<Mover> movers,
            List<Spur> spurs) {
        this.size = size;
        this.step = step;
        this.closed = closed;
        this.pos = pos;
        this.dir = dir;
        this.up = up;
        this.bend = bend;
        this.section = section;
        this.value = value;
        this.heading = heading;
        this.nodeAt = nodeAt;
        this.origin = origin;
        this.seams = seams;
        this.movers = movers;
        this.spurs = spurs;
    }

    public int size() {
        return size;
    }

    /** The distance between two samples. */
    public double step() {
        return step;
    }

    public boolean closed() {
        return closed;
    }

    public double length() {
        return closed ? size * step : (size - 1) * step;
    }

    public double nodeAt(int node) {
        return nodeAt[node];
    }

    public int nodes() {
        return nodeAt.length;
    }

    public Vec origin() {
        return origin;
    }

    /** {@code s} brought onto the track: wrapped on a closed one, held at the ends of an open one. */
    public double onTrack(double s) {
        double l = length();
        if (!closed) {
            return Math.max(0, Math.min(l, s));
        }
        double w = s % l;
        return w < 0 ? w + l : w;
    }

    /** The sample at or just before {@code s}. */
    public int index(double s) {
        return Math.min(size - 1, (int) (onTrack(s) / step));
    }

    public Section sectionAt(double s) {
        return Section.byNumber(section[index(s)]);
    }

    public Section sectionOf(int sample) {
        return Section.byNumber(section[sample]);
    }

    /** The number the section at {@code s} works with, see {@link Section#setting}. */
    public int settingAt(double s) {
        int i = index(s);
        return Section.byNumber(section[i]).setting(value[i]);
    }

    /** The pieces of track that move, in the order a train passes them. */
    public List<Mover> movers() {
        return movers;
    }

    /** The dead ends, in the order a train passes them. */
    public List<Spur> spurs() {
        return spurs;
    }

    /** The places where the line breaks off, in order, in blocks from the first node. */
    public double[] seams() {
        return seams.clone();
    }

    /** Whether the line breaks off between two samples that follow each other. */
    public boolean seamAfter(int sample) {
        return seams.length > 0 && !Double.isNaN(seamIn(sample));
    }

    /** The first sample at or after a place on the track, so the first one behind a seam there. */
    public static int after(double seam, double step) {
        return (int) Math.ceil(seam / step - 1.0E-9);
    }

    /** The seam after {@code sample} and not after the next one, or NaN. */
    private double seamIn(int sample) {
        for (double seam : seams) {
            if (after(seam, step) == sample + 1) {
                return seam;
            }
        }
        return Double.NaN;
    }

    /** How steeply the track climbs at {@code s}: 1 straight up, -1 straight down. */
    public double climb(double s) {
        return at(dir, s, 1);
    }

    public Vec position(double s) {
        return new Vec(origin.x() + at(pos, s, 0), origin.y() + at(pos, s, 1), origin.z() + at(pos, s, 2));
    }

    /** The position from {@link #origin()}. */
    public Vec local(double s) {
        return new Vec(at(pos, s, 0), at(pos, s, 1), at(pos, s, 2));
    }

    public Vec direction(double s) {
        return new Vec(at(dir, s, 0), at(dir, s, 1), at(dir, s, 2)).unit();
    }

    public Vec up(double s) {
        Vec d = direction(s);
        return new Vec(at(up, s, 0), at(up, s, 1), at(up, s, 2)).without(d).unit();
    }

    /** The change of direction per block travelled. */
    public Vec bend(double s) {
        return new Vec(at(bend, s, 0), at(bend, s, 1), at(bend, s, 2));
    }

    public Vec localOf(int i) {
        return new Vec(pos[3 * i], pos[3 * i + 1], pos[3 * i + 2]);
    }

    public Vec directionOf(int i) {
        return new Vec(dir[3 * i], dir[3 * i + 1], dir[3 * i + 2]);
    }

    public Vec upOf(int i) {
        return new Vec(up[3 * i], up[3 * i + 1], up[3 * i + 2]);
    }

    /**
     * The rider's heading in degrees at a distance that has not been wrapped: it keeps counting over every lap, so the
     * difference between two distances is always how far the rider has turned.
     */
    public double heading(double s) {
        double l = length();
        double laps = closed ? Math.floor(s / l) : 0;
        double w = closed ? s - laps * l : onTrack(s);
        double f = w / step;
        int i = Math.min(size - 1, (int) f);
        float a = heading[i];
        float b = i + 1 < size ? heading[i + 1] : closed ? heading[0] + lapTurn() : a;
        double seam = seams.length == 0 ? Double.NaN : seamIn(i);
        if (!Double.isNaN(seam)) {
            return laps * lapTurn() + (w < seam ? a : b);
        }
        return laps * lapTurn() + a + (b - a) * (f - i);
    }

    /** The degrees turned in one full lap: whole turns, and half a turn for every spur. */
    private float lapTurn() {
        return heading[size];
    }

    private double at(float[] values, double s, int axis) {
        double f = onTrack(s) / step;
        int i = Math.min(size - 1, (int) f);
        int j = i + 1 < size ? i + 1 : closed ? 0 : i;
        double t = f - i;
        double seam = seams.length == 0 ? Double.NaN : seamIn(i);
        if (!Double.isNaN(seam)) {
            // On either side of a seam the line runs on straight.
            boolean before = f * step < seam;
            int k = before ? i : j;
            double on = values == pos ? (before ? t : t - 1) * step * dir[3 * k + axis] : 0;
            return values[3 * k + axis] + on;
        }
        return values[3 * i + axis] * (1 - t) + values[3 * j + axis] * t;
    }

    /**
     * This track with every sample leaned further by {@code degrees}, one value per {@link TrackShape#LEAN_SPACING}
     * blocks from the start.
     */
    public TrackPath leaned(float[] degrees) {
        if (degrees.length == 0) {
            return this;
        }
        float[] leaned = new float[up.length];
        for (int i = 0; i < size; i++) {
            double f = i * step / TrackShape.LEAN_SPACING;
            int a = (int) f;
            float p = degrees[Math.min(a, degrees.length - 1)];
            float q = a + 1 < degrees.length ? degrees[a + 1] : closed ? degrees[0] : p;
            Vec d = directionOf(i);
            TrackShape.put(leaned, i, upOf(i).turned(d, Math.toRadians(p + (q - p) * (f - a))).without(d).unit());
        }
        return new TrackPath(size, step, closed, pos, dir, leaned, bend, section, value, heading, nodeAt, origin, seams,
                movers, spurs);
    }
}
