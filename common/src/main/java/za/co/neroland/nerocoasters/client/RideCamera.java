package za.co.neroland.nerocoasters.client;

import org.jetbrains.annotations.Nullable;
import org.joml.Quaternionf;
import org.joml.Vector3f;

import net.minecraft.client.Minecraft;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

import za.co.neroland.nerocoasters.entity.CarEntity;
import za.co.neroland.nerocoasters.flat.FlatKind;
import za.co.neroland.nerocoasters.flat.FlatPlaces;
import za.co.neroland.nerocoasters.ride.CarPlaces;
import za.co.neroland.nerocoasters.ride.SeatPlaces;
import za.co.neroland.nerocoasters.track.Vec;

/**
 * What riding a car does to a view and to a body. A rider looks around freely, but in the car: when the car turns, dives
 * or rolls, their view goes with it, seen from their seat or from outside ({@link ChaseCamera}). Yaw follows the
 * heading of their seat, which keeps counting on through a loop, so the view never flips at the top of one.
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
    /** Room kept between the camera and a wall behind it, as Minecraft does. */
    private static final double WALL = 0.1;

    /** The roll of this frame's view in degrees; 0 when nobody rides. */
    private static float roll;
    /** The track or cabin the local player was carried along with at the end of the last tick, and its heading there. */
    private static @Nullable Object carried;
    private static double carriedHeading;
    /** Whether the local player sat in a car at the end of the last tick. */
    private static boolean seated;

    /** Where a rider is seen from, and how. */
    public record View(Vec3 eye, Quaternionf turn, RideView.Angles angles) {
    }

    /**
     * How a rider is drawn: moved from their own position by this much, turned with the car, head turned in it, and whether
     * their arms are up.
     */
    public record Pose(double x, double y, double z, Quaternionf turn, float head, boolean arms) {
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

    /**
     * The view of {@code entity}, or null when it is not in a car on a track.
     *
     * @param detached whether the camera looks at the rider instead of out of their eyes
     */
    public static @Nullable View view(@Nullable Entity entity, boolean detached, float partial) {
        roll = 0;
        CarEntity car = car(entity);
        SeatPlaces places = car == null ? null : car.places(partial);
        if (places == null) {
            return null;
        }
        double s = car.at(partial);
        int seat = car.seat(entity);
        // The local player's own head turns at once with the mouse; it is only carried round once a tick.
        float yaw = entity == Minecraft.getInstance().player
                ? (float) (entity.getYRot() - car.places().heading(car.at(), seat))
                : (float) (entity.getViewYRot(partial) - places.heading(s, seat));
        float pitch = entity == Minecraft.getInstance().player ? entity.getXRot() : entity.getViewXRot(partial);
        if (detached && places instanceof CarPlaces cars) {
            return outside(car, cars, entity, seat, yaw, pitch, partial);
        }
        Vec up = places.up(s);
        Vec eye = places.hip(s, seat).plus(up.times(entity.getEyeHeight() - SeatPlaces.HIP_ABOVE_FEET));
        if (detached && places instanceof FlatPlaces cabin) {
            return outside(cabin.program().flat().kind(), entity, eye, (float) places.heading(s, seat) + yaw, pitch);
        }
        if (RideSettings.on(RideSettings.Option.LEVEL_HORIZON)) {
            return view(vec3(eye), RideView.upright((float) places.heading(s, seat) + yaw, places.facing(s, seat), pitch));
        }
        return view(vec3(eye), RideView.look(frame(places.facing(s, seat), up), yaw, pitch));
    }

    /** The frame a view turns with, as this player likes it. */
    private static Quaternionf frame(Vec along, Vec up) {
        Quaternionf frame = RideView.frame(along, up);
        return RideSettings.on(RideSettings.Option.SOFT_ROLL) ? RideView.softer(frame) : frame;
    }

    private static View view(Vec3 eye, Quaternionf turn) {
        RideView.Angles angles = RideView.angles(turn);
        roll = angles.roll();
        return new View(eye, turn, angles);
    }

    private static View outside(CarEntity car, CarPlaces places, Entity rider, int seat, float yaw, float pitch,
            float partial) {
        boolean mirrored = Minecraft.getInstance().options.getCameraType().isMirrored();
        ClientRide ride = ClientRides.ride(car.ride());
        ClientTrain train = ride == null ? null : ride.train(car.train());
        CarPlaces drawn = train == null ? null : train.places();
        double[] cars = {car.at(partial)};
        int index = 0;
        if (drawn != null && drawn.track() == places.track() && car.index() < train.cars()) {
            cars = new double[train.cars()];
            index = car.index();
            for (int i = 0; i < cars.length; i++) {
                cars[i] = train.car(i, partial);
            }
        }
        ChaseCamera.Shot shot = ChaseCamera.of(places, cars, index, seat, Mth.wrapDegrees(mirrored ? yaw + 180 : yaw),
                mirrored ? -pitch : pitch);
        Vec3 from = beforeWalls(rider, vec3(shot.eyes()), vec3(shot.from()));
        if (RideSettings.on(RideSettings.Option.LEVEL_HORIZON)) {
            float to = (float) places.heading(car.at(partial), seat) + (mirrored ? yaw + 180 : yaw);
            Quaternionf upright = RideView.level(to, mirrored ? -pitch : pitch);
            Vector3f way = upright.transform(new Vector3f(0, 0, (float) ChaseCamera.DISTANCE));
            return view(beforeWalls(rider, from, from.add(way.x, way.y, way.z)), upright);
        }
        Quaternionf turn = RideView.look(frame(shot.along(), shot.up()), (float) shot.yaw(), (float) shot.pitch());
        return view(beforeWalls(rider, from, vec3(shot.at())), turn);
    }

    /** Upright round a rider without a track, whose look goes round with their cabin. */
    private static View outside(FlatKind kind, Entity rider, Vec eye, float yaw, float pitch) {
        boolean mirrored = Minecraft.getInstance().options.getCameraType().isMirrored();
        ChaseCamera.Round round = ChaseCamera.round(kind);
        float to = yaw + (float) round.turn() + (mirrored ? 180 : 0);
        float down = (float) Math.max(-80, Math.min(80, (mirrored ? -pitch : pitch) + round.above()));
        Vec3 at = beforeWalls(rider, vec3(eye), vec3(ChaseCamera.outside(eye, to, down, round.away())));
        return view(at, RideView.level(to, down));
    }

    /** As far from {@code from} to {@code to} as the blocks of the world let a camera go. */
    private static Vec3 beforeWalls(Entity rider, Vec3 from, Vec3 to) {
        Vec3 way = to.subtract(from);
        double whole = way.length();
        double free = whole;
        for (int corner = 0; corner < 8; corner++) {
            Vec3 start = from.add(((corner & 1) * 2 - 1) * WALL, ((corner >> 1 & 1) * 2 - 1) * WALL,
                    ((corner >> 2 & 1) * 2 - 1) * WALL);
            HitResult hit = rider.level().clip(new ClipContext(start, start.add(way), ClipContext.Block.VISUAL,
                    ClipContext.Fluid.NONE, rider));
            if (hit.getType() != HitResult.Type.MISS) {
                free = Math.min(free, hit.getLocation().distanceTo(start));
            }
        }
        return whole < 1.0E-6 ? to : from.add(way.scale(free / whole));
    }

    private static Vec3 vec3(Vec at) {
        return new Vec3(at.x(), at.y(), at.z());
    }

    /** How to draw a rider, or null for anybody else. */
    public static @Nullable Pose pose(LivingEntity entity, float partial) {
        CarEntity car = car(entity);
        SeatPlaces places = car == null ? null : car.places(partial);
        if (places == null || doll(entity, partial)) {
            return null;
        }
        double s = car.at(partial);
        int seat = car.seat(entity);
        Vec hip = places.hip(s, seat);
        Vec3 at = entity.getPosition(partial);
        float head = (float) (entity.getViewYRot(partial) - places.heading(s, seat));
        return new Pose(hip.x() - at.x, hip.y() - at.y, hip.z() - at.z,
                RideView.frame(places.facing(s, seat), places.up(s)), neck(Mth.wrapDegrees(head)),
                (car.arms() >> seat & 1) != 0);
    }

    //? if <1.21.2 {
    /*// Whether to draw this rider with their arms up: not the hand the local player sees in front of them.
    public static boolean armsUp(LivingEntity entity) {
        CarEntity car = car(entity);
        Minecraft minecraft = Minecraft.getInstance();
        return car != null && (car.arms() >> car.seat(entity) & 1) != 0
                && (entity != minecraft.player || !minecraft.options.getCameraType().isFirstPerson());
    }
    *///?}

    /** The player as a doll in their own inventory, which is drawn exactly at a tick and must stand upright. */
    private static boolean doll(LivingEntity entity, float partial) {
        Minecraft minecraft = Minecraft.getInstance();
        return partial == 1.0F && entity == minecraft.player && minecraft.gui.screen() != null;
    }

    private static @Nullable CarEntity car(@Nullable Entity entity) {
        return entity != null && entity.getVehicle() instanceof CarEntity car ? car : null;
    }

    /** At the end of a client tick: the local player's look goes round with the car, and every rider's body faces it. */
    static void tick(Minecraft minecraft) {
        CarEntity mine = car(minecraft.player);
        Object under = mine == null ? null : under(mine);
        if (under != null) {
            double heading = mine.places().heading(mine.at(), mine.seat(minecraft.player));
            boolean other = under instanceof FlatPlaces cabin && carried instanceof FlatPlaces last && !cabin.continues(last);
            if (!seated || other) {
                // Whoever sits down looks ahead, wherever they boarded from.
                minecraft.player.setYRot((float) heading);
                minecraft.player.setXRot(0);
                minecraft.player.setYHeadRot((float) heading);
                seated = true;
            } else if (under == carried || under instanceof FlatPlaces && carried instanceof FlatPlaces) {
                minecraft.player.setYRot(minecraft.player.getYRot()
                        + (float) Mth.wrapDegrees(heading - carriedHeading));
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
            SeatPlaces places = car == null ? null : car.places();
            if (places == null) {
                continue;
            }
            int seat = car.seat(player);
            player.yBodyRotO = body(player.yHeadRotO, places.heading(car.at(0), seat));
            player.yBodyRot = body(player.yHeadRot, places.heading(car.at(), seat));
        }
    }

    /** What carries whoever sits in {@code car} along: its track, or the cabin of a ride without one. */
    private static @Nullable Object under(CarEntity car) {
        return car.track() != null ? car.track() : car.places() instanceof FlatPlaces cabin ? cabin : null;
    }

    private static float neck(float turn) {
        return Math.max(-NECK, Math.min(NECK, turn));
    }

    /** A body that faces along the car as nearly as the neck lets it. */
    private static float body(float head, double heading) {
        return head - neck(Mth.wrapDegrees((float) (head - heading)));
    }
}
