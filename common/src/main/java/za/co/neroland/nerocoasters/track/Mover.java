package za.co.neroland.nerocoasters.track;

/**
 * A piece of track that moves with a train on it.
 *
 * @param kind   {@link Section#DROP}, {@link Section#TURNTABLE} or {@link Section#TRANSFER}
 * @param node   the node it starts at
 * @param from   where it starts, in blocks from the first node
 * @param to     where it ends
 * @param value  the depth in blocks or the angle in degrees
 * @param middle the middle of the piece, from {@link TrackPath#origin()}
 * @param side   the level direction to the right of travel
 */
public record Mover(Section kind, int node, double from, double to, int value, Vec middle, Vec side) {

    /** Game ticks it takes to move from one end to the other. */
    public int ticks() {
        return switch (kind) {
            // Falls nearly freely.
            case DROP -> (int) Math.ceil(Math.sqrt(2.0 * value / 7.5) * 20) + 6;
            case TURNTABLE -> 30 + Math.abs(value) / 2;
            default -> 60;
        };
    }

    /** How far it has moved after a share {@code time} of its {@link #ticks()}, from 0 to 1. */
    public double phase(double time) {
        double t = Math.max(0, Math.min(1, time));
        if (kind != Section.DROP) {
            return t * t * (3 - 2 * t);
        }
        // Falls faster and faster and is caught softly at the bottom.
        return t < 0.8 ? 1.25 * t * t : 1 - 5 * (1 - t) * (1 - t);
    }

    /** Where a point of the piece is, from the path's origin, once it has moved by {@code phase}. */
    public Vec place(Vec local, double phase) {
        return switch (kind) {
            case DROP -> new Vec(local.x(), local.y() - value * phase, local.z());
            case TURNTABLE -> middle.plus(turn(local.minus(middle), phase));
            default -> local.plus(side.times(Section.LANE * phase));
        };
    }

    /** A direction of the piece, once it has moved by {@code phase}. */
    public Vec turn(Vec direction, double phase) {
        return kind == Section.TURNTABLE ? direction.turned(Vec.UP, -Math.toRadians(value * phase)) : direction;
    }

    /** The degrees its riders have turned, to the right when positive. */
    public double turned(double phase) {
        return kind == Section.TURNTABLE ? value * phase : 0;
    }

    /**
     * The phases to look at to see all of its way, at most {@code apart} blocks from one to the next, without the one at
     * rest. A transfer track counts from -1: that is where its second lane stands.
     */
    public double[] sweep(double apart) {
        double way = switch (kind) {
            case DROP -> value;
            case TURNTABLE -> Math.toRadians(Math.abs(value)) * (to - from) / 2;
            default -> Section.LANE;
        };
        int steps = Math.max(1, (int) Math.ceil(way / apart));
        int back = kind == Section.TRANSFER ? steps : 0;
        double[] out = new double[steps + back];
        for (int i = 0; i < steps; i++) {
            out[i] = (i + 1.0) / steps;
        }
        for (int i = 0; i < back; i++) {
            out[steps + i] = -(i + 1.0) / steps;
        }
        return out;
    }

    /** Whether the piece itself, and not the track after it, is at {@code s}. */
    boolean carries(double s) {
        return s > from - 1.0E-6 && s < to - 1.0E-6;
    }

    public boolean holds(double s) {
        return s >= from && s <= to;
    }
}
