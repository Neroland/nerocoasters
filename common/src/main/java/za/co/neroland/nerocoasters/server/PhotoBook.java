package za.co.neroland.nerocoasters.server;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Containers;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.ItemStack;

import org.jetbrains.annotations.Nullable;

import za.co.neroland.nerocoasters.entity.CarEntity;
import za.co.neroland.nerocoasters.item.PhotoItem;
import za.co.neroland.nerocoasters.physics.Force;
import za.co.neroland.nerocoasters.progression.CoasterMilestones;
import za.co.neroland.nerocoasters.ride.CarPlaces;
import za.co.neroland.nerocoasters.ride.Photo;
import za.co.neroland.nerocoasters.ride.PhotoRolls;
import za.co.neroland.nerocoasters.ride.Ride;
import za.co.neroland.nerocoasters.ride.RideStore;
import za.co.neroland.nerocoasters.ride.RideTrack;
import za.co.neroland.nerocoasters.track.TrackPath;
import za.co.neroland.nerocoasters.track.Vec;

/**
 * The photos riders can pick up at a Photo Booth. Each rider only ever gets their own, for ten minutes. Server thread
 * only, memory only, never logged.
 */
public final class PhotoBook {

    private static final PhotoRolls ROLLS = new PhotoRolls();
    private static final int PRUNE_EVERY = 200;
    private static final long DAY = 24_000;
    private static final long DUSK = 13_000;
    private static final long DAWN = 23_000;

    private PhotoBook() {
    }

    /** The photos {@code player} can take, the oldest first. */
    public static List<Photo> of(ServerPlayer player) {
        return ROLLS.of(player.getUUID(), now(player));
    }

    /** What photo {@code index} of {@link #of} costs {@code player} now: never more than when it was taken. */
    public static int price(ServerPlayer player, int index) {
        PhotoRolls.Bill bill = ROLLS.bill(player.getUUID(), index, now(player));
        RideStore store = store(player, bill);
        Ride ride = store == null ? null : store.ride(bill.ride());
        return ride == null ? 0 : Math.min(bill.price(), Tickets.photoPrice(player, ride));
    }

    /** The rides of the world {@code bill} is from, which need not be the one its player is in. */
    private static @Nullable RideStore store(ServerPlayer player, PhotoRolls.Bill bill) {
        for (ServerLevel level : player.level().getServer().getAllLevels()) {
            if (level.dimension().identifier().toString().equals(bill.world())) {
                return RideStore.get(level);
            }
        }
        return null;
    }

    /**
     * Gives {@code player} photo {@code index} of {@link #of}, with their own name on it when {@code signed}, and has
     * them pay for it. False when there is no such photo or they cannot pay.
     */
    public static boolean take(ServerPlayer player, int index, boolean signed) {
        int price = price(player, index);
        if (price > 0) {
            PhotoRolls.Bill bill = ROLLS.bill(player.getUUID(), index, now(player));
            RideStore store = store(player, bill);
            if (!Tickets.payPhoto(player, store, store.ride(bill.ride()), price)) {
                return false;
            }
        }
        Photo photo = ROLLS.take(player.getUUID(), index, now(player));
        if (photo == null) {
            return false;
        }
        CoasterMilestones.record(player.level().getServer(), player.getUUID(), CoasterMilestones.FIRST_PHOTO);
        ItemStack stack = PhotoItem.of(photo.signed(signed
                ? Optional.of(player.getGameProfile().name()) : Optional.empty()));
        if (!player.getInventory().add(stack)) {
            Containers.dropItemStack(player.level(), player.getX(), player.getY(), player.getZ(), stack);
        }
        return true;
    }

    /** A camera caught {@code car}: every player in it gets a photo of themselves. */
    static void shoot(ServerLevel level, Ride ride, RideTrack track, CarEntity car, double speed) {
        List<Entity> seated = car.getPassengers();
        if (!(car.places() instanceof CarPlaces places)) {
            return;
        }
        for (int seat = 0; seat < seated.size(); seat++) {
            if (seated.get(seat) instanceof ServerPlayer player) {
                ROLLS.add(player.getUUID(), photo(level, ride, track, car, places, seat, speed),
                        new PhotoRolls.Bill(level.dimension().identifier().toString(), ride.id(), Tickets.photoPrice(ride)),
                        now(player));
            }
        }
    }

    private static Photo photo(ServerLevel level, Ride ride, RideTrack track, CarEntity car, CarPlaces places, int seat,
            double speed) {
        TrackPath path = track.path();
        double s = car.at();
        double lowest = 0;
        for (int i = 0; i < path.size(); i++) {
            lowest = Math.min(lowest, path.localOf(i).y());
        }
        Vec along = places.along(s).times(speed < 0 ? -1 : 1);
        Vec up = places.up(s);
        long time = time(level);
        long hour = Math.floorMod(time, DAY);
        return new Photo(ride.name(), ride.livery(), car.index(), seat, (1 << car.getPassengers().size()) - 1, car.arms(),
                (float) Math.abs(speed), (float) Force.at(path, s, speed, track.forces().gravity()).seat(),
                (float) (places.position(s).y() - path.origin().y() - lowest), pitch(along), roll(along, up),
                Math.floorDiv(time, DAY), hour >= DUSK && hour < DAWN, Optional.empty());
    }

    /** How steep {@code along} goes up, in degrees. */
    static float pitch(Vec along) {
        return (float) Math.toDegrees(Math.asin(Math.max(-1, Math.min(1, along.y()))));
    }

    /** How far a rider who looks {@code along} leans to their right, in degrees from -180 to 180. */
    static float roll(Vec along, Vec up) {
        Vec level = new Vec(-along.z(), 0, along.x());
        double size = Math.sqrt(level.dot(level));
        if (size < 1.0E-3) {
            return 0;
        }
        Vec right = level.times(1 / size);
        return (float) Math.toDegrees(Math.atan2(up.dot(right), up.dot(right.cross(along))));
    }

    private static long time(ServerLevel level) {
        //? if >=26.1 {
        return level.getOverworldClockTime();
        //?} else {
        /*return level.getDayTime();
        *///?}
    }

    private static long now(ServerPlayer player) {
        return player.level().getServer().getTickCount();
    }

    static void tick(long now) {
        if (now % PRUNE_EVERY == 0) {
            ROLLS.prune(now);
        }
    }

    public static void forget(UUID player) {
        ROLLS.forget(player);
    }

    public static boolean mentions(UUID player) {
        return ROLLS.mentions(player);
    }

    static void clear() {
        ROLLS.clear();
    }

    /** The rolls themselves, for tests. */
    static PhotoRolls rolls() {
        return ROLLS;
    }
}
