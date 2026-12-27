package za.co.neroland.nerocoasters.physics;

import za.co.neroland.nerocoasters.track.TrackPath;
import za.co.neroland.nerocoasters.track.Vec;

/**
 * What a rider feels, as multiples of their weight at home.
 *
 * @param seat pressed into the seat when positive, lifted out of it when negative; about 0 is airtime
 * @param side pushed to the left or right
 */
public record Force(double seat, double side) {

    /** The force at a point of the track, passed at {@code speed} blocks a second. */
    public static Force at(TrackPath track, double distance, double speed, double gravity) {
        Vec push = push(track, distance, speed, gravity);
        Vec up = track.up(distance);
        Vec right = track.direction(distance).cross(up);
        return new Force(push.dot(up) / RideForces.EARTH, push.dot(right) / RideForces.EARTH);
    }

    /** What the seat has to push with: the bend of the track at this speed, plus holding the rider up. */
    static Vec push(TrackPath track, double distance, double speed, double gravity) {
        return track.bend(distance).times(speed * speed).plus(new Vec(0, gravity, 0));
    }
}
