package za.co.neroland.nerocoasters.client.mesh;

import java.util.List;

import org.jetbrains.annotations.Nullable;

import za.co.neroland.nerocoasters.track.Vec;

/** Something that stands at the track, and what of it turns, lights up or changes. Places are measured from its middle. */
public final class Prop {

    /** What sets the part of it that is not always the same. */
    public enum Kind {
        /** Nothing. */
        FIXED,
        /** The drum of a cable lift; it turns with the rope. */
        DRUM,
        /** A drive wheel. */
        WHEEL,
        /** A signal: its first look while the way ahead is free, its second while it is not. */
        SIGNAL,
        /** A lamp that is always lit. */
        LAMP
    }

    /** How far from their middle a drum's rope and a drive wheel's tyre are. */
    public static final double DRUM = 0.32;
    public static final double WHEEL = 0.24;
    /** Beyond this only what is large is drawn. */
    private static final double SEEN = 110;
    private static final double LARGE = 3;

    private final Kind kind;
    private final int number;
    private final Vec middle;
    private final Vec axis;
    private final Mesh fixed;
    private final List<Mesh> looks;
    private final Vec[] samples;
    private final double radius;
    /** One light value for each sample; null until it was looked up. The caller keeps it. */
    public int @Nullable [] light;

    /**
     * @param number  which signal it is, counted along the track
     * @param middle  in the world
     * @param axis    what its wheel turns about, right-handed when its train runs forwards
     * @param fixed   what never changes; it takes its light from {@code samples}
     * @param looks   what does change, one of them at a time
     * @param samples in the world
     */
    Prop(Kind kind, int number, Vec middle, Vec axis, Mesh fixed, List<Mesh> looks, Vec... samples) {
        this.kind = kind;
        this.number = number;
        this.middle = middle;
        this.axis = axis;
        this.fixed = fixed.trim();
        this.looks = looks.stream().map(Mesh::trim).toList();
        this.samples = samples;
        this.radius = Math.max(fixed.reach(), looks.stream().mapToDouble(Mesh::reach).max().orElse(0));
    }

    public Kind kind() {
        return kind;
    }

    public int number() {
        return number;
    }

    public Vec middle() {
        return middle;
    }

    public Vec axis() {
        return axis;
    }

    public Mesh fixed() {
        return fixed;
    }

    public List<Mesh> looks() {
        return looks;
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

    /** Whether it is worth drawing for a viewer this far away. */
    public boolean seen(double away) {
        return away < SEEN || radius > LARGE;
    }
}
