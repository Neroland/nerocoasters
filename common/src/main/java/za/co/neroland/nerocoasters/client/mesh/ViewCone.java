package za.co.neroland.nerocoasters.client.mesh;

/** What a camera at the centre can see: a cone around the way it looks, a little wider than the picture. */
public record ViewCone(double x, double y, double z, double sin, double cos, double far) {

    /**
     * @param fov    the picture's height in degrees
     * @param aspect its width over its height
     * @param far    how far away anything is drawn
     */
    public static ViewCone of(double x, double y, double z, double fov, double aspect, double far) {
        double up = Math.tan(Math.toRadians(Math.min(140, fov) / 2));
        double corner = Math.atan(up * Math.sqrt(1 + aspect * aspect));
        double half = Math.min(Math.toRadians(80), corner);
        double l = Math.sqrt(x * x + y * y + z * z);
        return new ViewCone(x / l, y / l, z / l, Math.sin(half), Math.cos(half), far);
    }

    /** Whether any of a ball around this place, measured from the camera, may be in the picture. */
    public boolean sees(double bx, double by, double bz, double radius) {
        double squared = bx * bx + by * by + bz * bz;
        if (squared <= radius * radius) {
            return true;
        }
        if (squared > (far + radius) * (far + radius)) {
            return false;
        }
        double ahead = bx * x + by * y + bz * z;
        double aside = Math.sqrt(Math.max(0, squared - ahead * ahead));
        return aside * cos - ahead * sin <= radius;
    }
}
