package za.co.neroland.nerocoasters.entity;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.VoxelShape;

import org.jetbrains.annotations.Nullable;

import za.co.neroland.nerocoasters.flat.FlatPlaces;
import za.co.neroland.nerocoasters.registry.ModBlocks;
import za.co.neroland.nerocoasters.registry.ModEntities;
import za.co.neroland.nerocoasters.ride.CarPlaces;
import za.co.neroland.nerocoasters.ride.Family;
import za.co.neroland.nerocoasters.ride.SeatPlaces;
import za.co.neroland.nerocoasters.server.Boarding;
import za.co.neroland.nerocoasters.server.MobRiders;
import za.co.neroland.nerocoasters.server.RideRun;
import za.co.neroland.nerocoasters.server.RideServer;
import za.co.neroland.nerocoasters.track.TrackPath;
import za.co.neroland.nerocoasters.track.Vec;

/**
 * One car of a train, or one cabin of a flat ride. It never moves by itself: the server's {@link RideRun} and, on a client, the client's copy of the
 * ride put it on the track every tick. It keeps nothing about who sits in it, and it is saved only while a mob does, so
 * the mob is never lost: a car that comes back from a save belongs to no train, sets everybody down and is gone.
 */
public class CarEntity extends Entity {

    private static final EntityDataAccessor<Integer> RIDE =
            SynchedEntityData.defineId(CarEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> TRAIN =
            SynchedEntityData.defineId(CarEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> INDEX =
            SynchedEntityData.defineId(CarEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Boolean> LOCKED =
            SynchedEntityData.defineId(CarEntity.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Integer> ARMS =
            SynchedEntityData.defineId(CarEntity.class, EntityDataSerializers.INT);

    /** Riders this tall sit up; the others are on the seat with their feet. */
    private static final double SITS_FROM = 1.3;
    private static final double LIES_BELOW_HIP = 0.1;
    /** A car that moved less than this in a tick stands. */
    private static final double STANDS = 1.0E-4;
    /** The furthest somebody is moved out of the way in a tick, in blocks. */
    private static final double SHOVE = 0.6;

    /** Puts a client's car where its train is. */
    public interface Driver {
        void place(CarEntity car);
    }

    private static volatile Driver clientDriver = car -> { };

    private @Nullable SeatPlaces places;
    private @Nullable SeatPlaces placesBefore;
    private double at;
    private double before;
    /** Whether it stood where it is a tick ago too. */
    private boolean still;
    /** Who got off last, by entity number, and the seat they had. */
    private int left = -1;
    private int leftSeat;
    /** Server only: whether a running train has it. */
    private boolean coupled;
    /** Where somebody got in last: a place to stand when its station is not there. */
    private @Nullable Vec3 boarded;

    public CarEntity(EntityType<? extends CarEntity> type, Level level) {
        super(type, level);
        this.noPhysics = true;
    }

    public CarEntity(ServerLevel level, int ride, int train, int index) {
        this(ModEntities.CAR.get(), level);
        entityData.set(RIDE, ride);
        entityData.set(TRAIN, train);
        entityData.set(INDEX, index);
        coupled = true;
    }

    /** Client only: who moves the cars there. */
    public static void drive(Driver driver) {
        clientDriver = driver;
    }

    public int ride() {
        return entityData.get(RIDE);
    }

    /** The number of its train. */
    public int train() {
        return entityData.get(TRAIN);
    }

    /** 0 for the first car. */
    public int index() {
        return entityData.get(INDEX);
    }

    /** Whether the bars are down. */
    public boolean locked() {
        return entityData.get(LOCKED);
    }

    public void setLocked(boolean locked) {
        entityData.set(LOCKED, locked);
    }

    /** The seats whose riders have their arms up, a bit for each. */
    public int arms() {
        return entityData.get(ARMS);
    }

    /** {@code rider} raises their arms or takes them down; nothing happens when they do not sit here. */
    public void setArms(Entity rider, boolean up) {
        int seat = getPassengers().indexOf(rider);
        if (seat >= 0) {
            entityData.set(ARMS, up ? arms() | 1 << seat : arms() & ~(1 << seat));
        }
    }

    /** The track it is on; null for a cabin, and on a client that has not been told of the ride yet. */
    public @Nullable TrackPath track() {
        return places instanceof CarPlaces cars ? cars.track() : null;
    }

    /** Where its riders are; null on a client that has not been told of the ride yet. */
    public @Nullable SeatPlaces places() {
        return places;
    }

    /** The same, {@code partial} of the way from the last tick to this one. */
    public @Nullable SeatPlaces places(float partial) {
        return places == null || placesBefore == null ? places : places.between(placesBefore, partial);
    }

    /** The number of the seat {@code rider} has, or had until they got off just now. */
    public int seat(Entity rider) {
        return rider.getId() == left ? leftSeat : Math.max(0, getPassengers().indexOf(rider));
    }

    private int seats() {
        return places == null ? Family.MOST_SEATS : places.seats();
    }

    /** How many seats are free. */
    public int free() {
        return Math.max(0, seats() - getPassengers().size());
    }

    /** How far along the track it is, or how far into its program. */
    public double at() {
        return at;
    }

    /** The same, {@code partial} of the way from the last tick to this one. */
    public double at(float partial) {
        return before + (at - before) * partial;
    }

    /**
     * Puts it where {@code next} says for {@code s}, once a tick.
     *
     * @param from where it was a tick ago, counted like {@code s}
     */
    public void put(SeatPlaces next, double from, double s) {
        placesBefore = places != null && next.continues(places) ? places : next;
        before = from;
        places = next;
        at = s;
        // Setting the position resets the box.
        AABB old = getBoundingBox();
        Vec p = next.position(s);
        setPos(p.x(), p.y(), p.z());
        Vec d = next.along(s);
        setYRot((float) Math.toDegrees(Math.atan2(-d.x(), d.z())));
        setXRot((float) -Math.toDegrees(Math.asin(Math.max(-1, Math.min(1, d.y())))));
        // Around the seats, wherever they are: that is what a player clicks and what must be within their reach.
        Vec[] box = next.bounds(s);
        AABB now = new AABB(box[0].x(), box[0].y(), box[0].z(), box[1].x(), box[1].y(), box[1].z());
        still = Math.abs(from - s) < STANDS && Math.abs(old.minX - now.minX) + Math.abs(old.minY - now.minY)
                + Math.abs(old.minZ - now.minZ) + Math.abs(old.maxX - now.maxX) + Math.abs(old.maxY - now.maxY)
                + Math.abs(old.maxZ - now.maxZ) < STANDS;
        setBoundingBox(now);
        if (!still && level() instanceof ServerLevel) {
            for (Mob mob : level().getEntitiesOfClass(Mob.class, now)) {
                makeWay(mob);
            }
        }
    }

    /** Whether it can be walked into like a wall. A car that moves, or stands askew, pushes instead. */
    private boolean solid() {
        return still && places != null && places.square(at);
    }

    /** Moves {@code who} aside when they stand where this car is. The side that moves them calls it, every tick. */
    public void makeWay(LivingEntity who) {
        if (places == null || solid() || who.noPhysics || who.isPassenger()) {
            return;
        }
        Vec aside = places.aside(at, new Vec(who.getX(), who.getY(), who.getZ()), who.getBbWidth(), who.getBbHeight());
        if (aside != null) {
            Vec step = aside.length() > SHOVE ? aside.unit().times(SHOVE) : aside;
            who.move(MoverType.SELF, new Vec3(step.x(), 0, step.z()));
        }
    }

    //? if >=1.21.6 {
    @Override
    public boolean canBeCollidedWith(@Nullable Entity other) {
        return solid() && !(other != null && other.getVehicle() instanceof CarEntity);
    }
    //?} else {
    /*@Override
    public boolean canBeCollidedWith() {
        return solid();
    }
    *///?}

    @Override
    public void tick() {
        super.tick();
        if (level().isClientSide()) {
            clientDriver.place(this);
        } else if (!coupled || RideServer.run((ServerLevel) level(), ride()) == null) {
            ejectPassengers();
            discard();
        }
    }

    @Override
    public InteractionResult interact(Player player, InteractionHand hand, Vec3 location) {
        if (player.isSecondaryUseActive() || player.isPassenger()) {
            return InteractionResult.PASS;
        }
        if (player instanceof ServerPlayer guest) {
            Boarding.click(guest, this);
        }
        return InteractionResult.SUCCESS;
    }

    @Override
    protected boolean canAddPassenger(Entity passenger) {
        return (passenger instanceof Player || MobRiders.fits(passenger)) && free() > 0;
    }

    @Override
    protected void addPassenger(Entity passenger) {
        left = -1;
        if (coupled) {
            boarded = passenger.position();
        }
        super.addPassenger(passenger);
        if (!level().isClientSide()) {
            // A player goes before the mobs, who move down a seat with their arms.
            int seat = getPassengers().indexOf(passenger);
            int before = (1 << seat) - 1;
            entityData.set(ARMS, arms() & before | (arms() & ~before) << 1);
        }
    }

    /** Minecraft takes a rider off before it asks where they go, so their seat is kept until then. */
    @Override
    protected void removePassenger(Entity passenger) {
        int seat = seat(passenger);
        super.removePassenger(passenger);
        if (!level().isClientSide()) {
            int before = (1 << seat) - 1;
            entityData.set(ARMS, arms() & before | arms() >> 1 & ~before);
        }
        left = passenger.getId();
        leftSeat = seat;
    }

    @Override
    protected void positionRider(Entity passenger, MoveFunction move) {
        if (places == null) {
            super.positionRider(passenger, move);
            return;
        }
        Vec hip = places.hip(at, seat(passenger));
        boolean sits = passenger.getBbHeight() > SITS_FROM;
        move.accept(passenger, hip.x(), hip.y() - (sits ? SeatPlaces.HIP_ABOVE_FEET : LIES_BELOW_HIP), hip.z());
    }

    @Override
    public Vec3 getDismountLocationForPassenger(LivingEntity passenger) {
        RideRun run = coupled && level() instanceof ServerLevel server ? RideServer.run(server, ride()) : null;
        boolean cabin = places instanceof FlatPlaces;
        // A mob that cannot get off at a station goes back to where it came from, whatever happened to the ride. So does
        // everybody in a cabin that is up in the air.
        if (boarded != null && (run == null || (cabin || !(passenger instanceof Player)) && !run.boarding(this))) {
            return boarded;
        }
        if (places == null) {
            return super.getDismountLocationForPassenger(passenger);
        }
        double s = run == null ? at : run.exit(this);
        int seat = seat(passenger);
        Vec3 beside = beside(passenger, s, seat);
        if (beside != null) {
            return beside;
        }
        if (boarded != null && (cabin || !(passenger instanceof Player))) {
            return boarded;
        }
        Vec middle = places.position(s);
        double above = places.hangs() ? places.seat(seat).up() - SeatPlaces.HIP_ABOVE_FEET : 1;
        return new Vec3(middle.x(), middle.y() + above, middle.z());
    }

    /** Where {@code mob} can stand to climb into the next free seat; null when there is no such place. */
    public @Nullable Vec3 beside(LivingEntity mob) {
        if (places == null) {
            return null;
        }
        Vec3 best = null;
        for (Vec exit : places.exits(at, getPassengers().size())) {
            Vec3 spot = standingSpot(mob, BlockPos.containing(exit.x(), exit.y(), exit.z()));
            if (spot != null && (best == null || mob.distanceToSqr(spot) < mob.distanceToSqr(best))) {
                best = spot;
            }
        }
        return best;
    }

    private @Nullable Vec3 beside(LivingEntity who, double s, int seat) {
        for (Vec exit : places.exits(s, seat)) {
            Vec3 spot = standingSpot(who, BlockPos.containing(exit.x(), exit.y(), exit.z()));
            if (spot != null) {
                return spot;
            }
        }
        return null;
    }

    /** Standing on the floor under {@code pos}, if there is one and the passenger fits there. */
    private @Nullable Vec3 standingSpot(LivingEntity passenger, BlockPos pos) {
        BlockPos floor = pos.below();
        BlockState under = level().getBlockState(floor);
        VoxelShape shape = under.getCollisionShape(level(), floor);
        // Nobody is put down on the rails, where the next train comes.
        if (shape.isEmpty() || ModBlocks.isTrack(under)) {
            return null;
        }
        Vec3 spot = new Vec3(pos.getX() + 0.5, floor.getY() + shape.max(Direction.Axis.Y), pos.getZ() + 0.5);
        // Only blocks count: a train that stands beside the spot does not make it a bad one.
        for (VoxelShape wall : level().getBlockCollisions(passenger,
                passenger.getDimensions(Pose.STANDING).makeBoundingBox(spot))) {
            if (!wall.isEmpty()) {
                return null;
            }
        }
        return spot;
    }

    /** Only for the mobs in it. Vanilla saves a car with a single player in it with that player. */
    @Override
    public boolean shouldBeSaved() {
        return super.shouldBeSaved() && getPassengers().stream().anyMatch(rider -> !(rider instanceof Player));
    }

    @Override
    public boolean isPickable() {
        return (still || !locked()) && !isRemoved();
    }

    @Override
    public boolean isPushable() {
        return false;
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        builder.define(RIDE, 0);
        builder.define(TRAIN, 0);
        builder.define(INDEX, 0);
        builder.define(LOCKED, false);
        builder.define(ARMS, 0);
    }

    @Override
    public boolean hurtServer(ServerLevel level, DamageSource source, float amount) {
        return false;
    }

    //? if >=1.21.6 {
    @Override
    protected void readAdditionalSaveData(ValueInput input) {
        boarded = input.read("boarded", Vec3.CODEC).orElse(null);
    }

    @Override
    protected void addAdditionalSaveData(ValueOutput output) {
        output.storeNullable("boarded", Vec3.CODEC, boarded);
    }
    //?} else {
    /*@Override
    protected void readAdditionalSaveData(net.minecraft.nbt.CompoundTag tag) {
        boarded = tag.contains("boarded")
                ? Vec3.CODEC.parse(net.minecraft.nbt.NbtOps.INSTANCE, tag.get("boarded")).result().orElse(null) : null;
    }

    @Override
    protected void addAdditionalSaveData(net.minecraft.nbt.CompoundTag tag) {
        if (boarded != null) {
            Vec3.CODEC.encodeStart(net.minecraft.nbt.NbtOps.INSTANCE, boarded).result()
                    .ifPresent(at -> tag.put("boarded", at));
        }
    }
    *///?}
}
