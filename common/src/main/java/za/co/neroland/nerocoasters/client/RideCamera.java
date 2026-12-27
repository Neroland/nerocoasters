package za.co.neroland.nerocoasters.client;

import org.jetbrains.annotations.Nullable;
import org.joml.Quaternionf;

import net.minecraft.client.Minecraft;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;

import za.co.neroland.nerocoasters.entity.CarEntity;
import za.co.neroland.nerocoasters.ride.CarPlaces;
import za.co.neroland.nerocoasters.track.TrackPath;
import za.co.neroland.nerocoasters.track.Vec;

/**
 * What riding a car does to a view and to a body. A rider looks around freely, but in the car: when the car turns, dives
 * or rolls, their view goes with it. Yaw follows the track's heading, which keeps counting on through a loop, so the
 * view never flips at the top of one.
 */
public final class RideCamera {

    /** Which way along z a camera's own rotation faces: before 1.21 it is turned around. */
    //? if >=1.21 {
    public static final int FACING = -1;
    //?} else {
    /*public static final int FACING = 1;
    *///?}
    /** A head turns this far from the body, in degrees. */
    private static final float NECK = 85;

    /** The roll of this frame's view in degrees; 0 when nobody rides. */
    private static float roll;
    /** The track the local player was carried along at the end of the last tick, and its heading there. */
    private static @Nullable TrackPath carried;
    private static double carriedHeading;
    /** Whether the local player sat in a car at the end of the last tick. */
    private static boolean seated;

    /** Where a rider sees from, and how. */
    public record View(Vec3 eye, Quaternionf turn, RideView.Angles angles) {
    }

    /** How a rider is drawn: moved from their own position by this much, turned with the car, head turned in it. */
    public record Pose(double x, double y, double z, Quaternionf turn, float head) {
    }

    /** Carries a rider's pose from the entity to its drawing. */
    public interface Posed {
        @Nullable Pose nerocoasters$pose();

        void nerocoasters$pose(@Nullable Pose pose);
    }

    private RideCamera() {
    }

    public static float roll() {
        return roll;
    }

    /** The view of {@code entity} in the first person, or null when it is not in a car on a track. */
    public static @Nullable View view(@Nullable Entity entity, boolean detached, float partial) {
        roll = 0;
        CarEntity car = detached ? null : car(entity);
        TrackPath track = car == null ? null : car.track();
        if (track == null) {
            return null;
        }
        double s = car.at(partial);
        // The local player's own head turns at once with the mouse; it is only carried round once a tick.
        float yaw = entity == Minecraft.getInstance().player
                ? (float) (entity.getYRot() - track.heading(car.at()))
                : (float) (entity.getViewYRot(partial) - track.heading(s));
        float pitch = entity == Minecraft.getInstance().player ? entity.getXRot() : entity.getViewXRot(partial);
        Quaternionf turn = RideView.look(RideView.frame(track, s), yaw, pitch);
        RideView.Angles angles = RideView.angles(turn);
        roll = angles.roll();
        Vec eye = hip(car, track, s, entity).plus(track.up(s).times(entity.getEyeHeight() - CarPlaces.HIP_ABOVE_FEET));
        return new View(new Vec3(eye.x(), eye.y(), eye.z()), turn, angles);
    }

    /** How to draw a rider, or null for anybody else. */
    public static @Nullable Pose pose(LivingEntity entity, float partial) {
        CarEntity car = car(entity);
        TrackPath track = car == null ? null : car.track();
        if (track == null || doll(entity, partial)) {
            return null;
        }
        double s = car.at(partial);
        Vec hip = hip(car, track, s, entity);
        Vec3 at = entity.getPosition(partial);
        float head = (float) (entity.getViewYRot(partial) - track.heading(s));
        return new Pose(hip.x() - at.x, hip.y() - at.y, hip.z() - at.z, RideView.frame(track, s),
                neck(Mth.wrapDegrees(head)));
    }

    /** The player as a doll in their own inventory, which is drawn exactly at a tick and must stand upright. */
    private static boolean doll(LivingEntity entity, float partial) {
        Minecraft minecraft = Minecraft.getInstance();
        return partial == 1.0F && entity == minecraft.player && minecraft.gui.screen() != null;
    }

    private static Vec hip(CarEntity car, TrackPath track, double s, Entity rider) {
        return CarPlaces.hip(track, s, Math.max(0, car.getPassengers().indexOf(rider)));
    }

    private static @Nullable CarEntity car(@Nullable Entity entity) {
        return entity != null && entity.getVehicle() instanceof CarEntity car ? car : null;
    }

    /** At the end of a client tick: the local player's look goes round with the car, and every rider's body faces it. */
    static void tick(Minecraft minecraft) {
        CarEntity mine = car(minecraft.player);
        TrackPath under = mine == null ? null : mine.track();
        if (under != null) {
            double heading = under.heading(mine.at());
            if (!seated) {
                // Whoever sits down looks ahead, wherever they boarded from.
                minecraft.player.setYRot((float) heading);
                minecraft.player.setXRot(0);
                minecraft.player.setYHeadRot((float) heading);
                seated = true;
            } else if (under == carried) {
                minecraft.player.setYRot(minecraft.player.getYRot() + (float) (heading - carriedHeading));
                minecraft.player.setYHeadRot(minecraft.player.getYRot());
            }
            carriedHeading = heading;
        }
        carried = under;
        seated &= mine != null;
        if (minecraft.level == null) {
            return;
        }
        for (Player player : minecraft.level.players()) {
            CarEntity car = car(player);
            TrackPath track = car == null ? null : car.track();
            if (track == null) {
                continue;
            }
            player.yBodyRotO = body(player.yHeadRotO, track.heading(car.at(0)));
            player.yBodyRot = body(player.yHeadRot, track.heading(car.at()));
        }
    }

    private static float neck(float turn) {
        return Math.max(-NECK, Math.min(NECK, turn));
    }

    /** A body that faces along the car as nearly as the neck lets it. */
    private static float body(float head, double heading) {
        return head - neck(Mth.wrapDegrees((float) (head - heading)));
    }
}
