package za.co.neroland.nerocoasters.server;

import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.function.Predicate;

import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.memory.MemoryModuleType;
import net.minecraft.world.entity.ai.memory.MemoryStatus;
import net.minecraft.world.entity.ai.memory.WalkTarget;
import net.minecraft.world.item.trading.Merchant;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import za.co.neroland.nerocoasters.NeroCoastersCommon;
import za.co.neroland.nerocoasters.config.NeroCoastersConfig;
import za.co.neroland.nerocoasters.entity.CarEntity;
import za.co.neroland.nerocoasters.progression.CoasterMilestones;
import za.co.neroland.nerocoasters.ride.Ride;

/**
 * Mobs that ride. Villagers and their like walk to a train by themselves, small animals are led to it on a leash or
 * pushed into it. After a round they get off and do something else for a minute. Server thread only, memory only.
 */
public final class MobRiders {

    /** Those that come by themselves. */
    public static final TagKey<EntityType<?>> GUESTS = tag("guests");
    /** The animals that fit a seat. */
    public static final TagKey<EntityType<?>> PASSENGERS = tag("passengers");

    static final int REST = 1200;
    private static final int LOOK_EVERY = 10;
    private static final double REACH = 12;
    /** How close a mob comes before it climbs in. */
    private static final double STEP = 1.6;
    private static final double LEASH = 10;
    private static final float PACE = 0.6F;
    private static final double WIDEST = 1.01;
    private static final double TALLEST = 2.01;

    private static final Map<UUID, Long> RESTING = new HashMap<>();

    private MobRiders() {
    }

    private static TagKey<EntityType<?>> tag(String name) {
        return TagKey.create(Registries.ENTITY_TYPE, Identifier.fromNamespaceAndPath(NeroCoastersCommon.MOD_ID, name));
    }

    /** Whether {@code entity} is of a kind in {@code tag}. */
    public static boolean is(Entity entity, TagKey<EntityType<?>> tag) {
        //? if >=26.1 {
        return entity.typeHolder().is(tag);
        //?} else {
        /*return entity.getType().is(tag);
        *///?}
    }

    /** Whether {@code entity} is a mob that a seat has room for. */
    public static boolean fits(Entity entity) {
        return entity instanceof Mob mob && NeroCoastersConfig.mobRiders() && mob.isAlive() && !mob.isVehicle()
                && mob.getBbWidth() <= WIDEST && mob.getBbHeight() <= TALLEST
                && (is(mob, GUESTS) || is(mob, PASSENGERS));
    }

    /**
     * Puts the mobs {@code player} leads on a leash into {@code car}, as many as fit. False when there are none; else the
     * click was meant for them and not for the player.
     */
    public static boolean lead(ServerPlayer player, CarEntity car) {
        List<Mob> led = player.level().getEntitiesOfClass(Mob.class, player.getBoundingBox().inflate(LEASH),
                mob -> mob.getLeashHolder() == player && !mob.isPassenger() && fits(mob));
        for (Mob mob : led) {
            if (car.free() > 0) {
                mob.startRiding(car);
            }
        }
        return !led.isEmpty();
    }

    /** Lets mobs into the free seats of {@code cars}, which stand in a station with the bars up. */
    static void look(ServerLevel level, Ride ride, List<CarEntity> cars) {
        long now = level.getServer().getTickCount();
        if (now % LOOK_EVERY != 0 || !ride.park().mobs() || !NeroCoastersConfig.mobRiders()) {
            return;
        }
        Set<Mob> coming = new HashSet<>();
        for (CarEntity car : cars) {
            AABB box = car.getBoundingBox();
            Predicate<Mob> willing = mob -> fits(mob) && !mob.isPassenger() && !mob.isLeashed() && !mob.isSleeping()
                    && !RESTING.containsKey(mob.getUUID()) && !coming.contains(mob)
                    && !(mob instanceof Merchant merchant && merchant.getTradingPlayer() != null);
            for (Mob mob : level.getEntitiesOfClass(Mob.class, box.inflate(0.1),
                    mob -> willing.test(mob) && is(mob, PASSENGERS))) {
                if (car.free() > 0) {
                    mob.startRiding(car);
                }
            }
            int free = car.free();
            if (free == 0) {
                continue;
            }
            List<Mob> guests = level.getEntitiesOfClass(Mob.class, box.inflate(REACH),
                    mob -> willing.test(mob) && is(mob, GUESTS));
            guests.sort(Comparator.comparingDouble(mob -> mob.distanceToSqr(car)));
            for (Mob mob : guests.subList(0, Math.min(free, guests.size()))) {
                coming.add(mob);
                come(level, ride, mob, car);
            }
        }
    }

    /** One more step of {@code mob} to {@code car}, or into it. */
    private static void come(ServerLevel level, Ride ride, Mob mob, CarEntity car) {
        Vec3 beside = car.beside(mob);
        if (beside == null) {
            return;
        }
        if (mob.position().distanceTo(beside) < STEP) {
            if (mob.startRiding(car) && !ride.show()) {
                CoasterMilestones.record(level.getServer(), ride.owner(), CoasterMilestones.FIRST_VILLAGER_GUEST);
            }
        } else if (mob.getBrain().checkMemory(MemoryModuleType.WALK_TARGET, MemoryStatus.REGISTERED)) {
            mob.getBrain().setMemory(MemoryModuleType.WALK_TARGET, new WalkTarget(beside, PACE, 0));
        } else {
            mob.getNavigation().moveTo(beside.x, beside.y, beside.z, PACE);
        }
    }

    /** Sets the mobs of {@code car} down. They have had enough for now. */
    static void off(CarEntity car) {
        for (Entity rider : List.copyOf(car.getPassengers())) {
            if (rider instanceof Mob) {
                RESTING.put(rider.getUUID(), (long) ((ServerLevel) car.level()).getServer().getTickCount() + REST);
                rider.stopRiding();
            }
        }
    }

    static void tick(long now) {
        RESTING.values().removeIf(until -> now > until);
    }

    static void clear() {
        RESTING.clear();
    }
}
