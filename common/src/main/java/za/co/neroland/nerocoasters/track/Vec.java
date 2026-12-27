package za.co.neroland.nerocoasters.track;

/** An immutable vector in blocks. Plain Java, so all track maths can be tested without a game. */
public record Vec(double x, double y, double z) {

    public static final Vec ZERO = new Vec(0, 0, 0);
    public static final Vec UP = new Vec(0, 1, 0);

    public Vec plus(Vec o) {
        return new Vec(x + o.x, y + o.y, z + o.z);
    }

    public Vec minus(Vec o) {
        return new Vec(x - o.x, y - o.y, z - o.z);
    }

    public Vec times(double s) {
        return new Vec(x * s, y * s, z * s);
    }

    public double dot(Vec o) {
        return x * o.x + y * o.y + z * o.z;
    }

    public Vec cross(Vec o) {
        return new Vec(y * o.z - z * o.y, z * o.x - x * o.z, x * o.y - y * o.x);
    }

    public double length() {
        return Math.sqrt(dot(this));
    }

    /** This vector at length 1; a vector without a length comes back unchanged. */
    public Vec unit() {
        double l = length();
        return l < 1.0E-9 ? this : times(1 / l);
    }

    /** The part of this vector at right angles to the unit vector {@code n}. */
    public Vec without(Vec n) {
        return minus(n.times(dot(n)));
    }

    /** This vector turned about the unit vector {@code axis} by {@code radians}, right-handed. */
    public Vec turned(Vec axis, double radians) {
        double c = Math.cos(radians);
        return times(c).plus(axis.cross(this).times(Math.sin(radians))).plus(axis.times(axis.dot(this) * (1 - c)));
    }

    /** The angle from {@code from} to {@code to} about the unit vector {@code axis}, in radians, -pi to pi. */
    public static double angle(Vec from, Vec to, Vec axis) {
        return Math.atan2(from.cross(to).dot(axis), from.dot(to));
    }
}
