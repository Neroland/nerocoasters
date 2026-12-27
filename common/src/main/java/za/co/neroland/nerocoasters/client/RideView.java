package za.co.neroland.nerocoasters.client;

import org.joml.Matrix3f;
import org.joml.Quaternionf;
import org.joml.Vector3f;

import za.co.neroland.nerocoasters.track.TrackPath;
import za.co.neroland.nerocoasters.track.Vec;

/**
 * The sums behind sitting in a car: its frame as a rotation, the view out of it, and that view as Minecraft's own yaw
 * and pitch with a roll. A rotation takes minus z to where something faces, y to its up and x to its right.
 */
public final class RideView {

    /** A view as angles in degrees: yaw and pitch as Minecraft counts them, roll clockwise tilt of the head's right. */
    public record Angles(float yaw, float pitch, float roll) {
    }

    private RideView() {
    }

    /** The frame of a car at {@code s}. */
    public static Quaternionf frame(TrackPath track, double s) {
        return frame(track.direction(s), track.up(s));
    }

    public static Quaternionf frame(Vec along, Vec up) {
        Vec right = along.cross(up);
        return new Quaternionf().setFromNormalized(new Matrix3f(
                (float) right.x(), (float) right.y(), (float) right.z(),
                (float) up.x(), (float) up.y(), (float) up.z(),
                (float) -along.x(), (float) -along.y(), (float) -along.z())).normalize();
    }

    /** The view from {@code frame} of somebody who looks {@code yaw} degrees to the right of its front. */
    public static Quaternionf look(Quaternionf frame, float yaw, float pitch) {
        return new Quaternionf(frame).rotateY((float) -Math.toRadians(yaw)).rotateX((float) -Math.toRadians(pitch));
    }

    /** A frame that leans to the side half as much; upright and upside down it stays as it is. */
    public static Quaternionf softer(Quaternionf frame) {
        float lean = frame.transform(new Vector3f(1, 0, 0)).y;
        return new Quaternionf(frame).rotateZ((float) (-0.5 * Math.asin(Math.max(-1, Math.min(1, lean)))));
    }

    /**
     * The view of somebody who looks {@code pitch} degrees down from the front of a seat, without ever leaning.
     *
     * @param yaw    where they look in the world, in degrees
     * @param facing the front of their seat
     */
    public static Quaternionf upright(float yaw, Vec facing, float pitch) {
        double dive = -Math.toDegrees(Math.asin(Math.max(-1, Math.min(1, facing.y()))));
        return level(yaw, (float) Math.max(-90, Math.min(90, dive + pitch)));
    }

    public static Angles angles(Quaternionf view) {
        Vector3f f = view.transform(new Vector3f(0, 0, -1));
        Vector3f u = view.transform(new Vector3f(0, 1, 0));
        float pitch = (float) -Math.toDegrees(Math.asin(Math.max(-1, Math.min(1, f.y))));
        double yaw;
        if (Math.abs(f.y) > 0.9999F) {
            // Straight up or down has no yaw of its own: the top of the picture shows it.
            double way = f.y < 0 ? 1 : -1;
            yaw = Math.atan2(-u.x * way, u.z * way);
        } else {
            yaw = Math.atan2(-f.x, f.z);
        }
        Quaternionf level = level((float) Math.toDegrees(yaw), pitch);
        Quaternionf roll = level.conjugate().mul(view);
        double turn = 2 * Math.atan2(roll.z, roll.w);
        return new Angles((float) Math.toDegrees(yaw), pitch, (float) Math.toDegrees(Math.IEEEremainder(turn, 2 * Math.PI)));
    }

    /** The view Minecraft itself has for these angles. */
    public static Quaternionf level(float yaw, float pitch) {
        return new Quaternionf().rotateY((float) (Math.PI - Math.toRadians(yaw)))
                .rotateX((float) -Math.toRadians(pitch));
    }
}
