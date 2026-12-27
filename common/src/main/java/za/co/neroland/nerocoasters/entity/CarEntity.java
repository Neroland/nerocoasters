package za.co.neroland.nerocoasters.entity;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.VoxelShape;

import org.jetbrains.annotations.Nullable;

import za.co.neroland.nerocoasters.registry.ModEntities;
import za.co.neroland.nerocoasters.ride.CarPlaces;
import za.co.neroland.nerocoasters.ride.Family;
import za.co.neroland.nerocoasters.server.RideRun;
import za.co.neroland.nerocoasters.server.RideServer;
import za.co.neroland.nerocoasters.track.TrackPath;
import za.co.neroland.nerocoasters.track.Vec;

/**
 * One car of a train. It never moves by itself: the server's {@link RideRun} and, on a client, the client's copy of the
 * ride put it on the track every tick. It is never saved, and it keeps nothing about who sits in it.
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

    /** Puts a client's car where its train is. */
    public interface Driver {
        void place(CarEntity car);
    }

    private static volatile Driver clientDriver = car -> { };

    private @Nullable CarPlaces places;
    private @Nullable CarPlaces placesBefore;
    private double at;
    private double before;
    /** Who got off last, by entity number, and the seat they had. */
    private int left = -1;
    private int leftSeat;

    public CarEntity(EntityType<? extends CarEntity> type, Level level) {
        super(type, level);
        this.noPhysics = true;
    }

    public CarEntity(ServerLevel level, int ride, int train, int index) {
        this(ModEntities.CAR.get(), level);
        entityData.set(RIDE, ride);
        entityData.set(TRAIN, train);
        entityData.set(INDEX, index);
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

    /** The track it is on; null on a client that has not been told of the ride yet. */
    public @Nullable TrackPath track() {
        return places == null ? null : places.track();
    }

    /** Where its riders are on that track; null while there is none. */
    public @Nullable CarPlaces places() {
        return places;
    }

    /** The same, {@code partial} of the way from the last tick to this one. */
    public @Nullable CarPlaces places(float partial) {
        return places == null || placesBefore == null ? places : places.between(placesBefore, partial);
    }

    /** The number of the seat {@code rider} has, or had until they got off just now. */
    public int seat(Entity rider) {
        return rider.getId() == left ? leftSeat : Math.max(0, getPassengers().indexOf(rider));
    }

    private int seats() {
        return places == null ? Family.MOST_SEATS : places.seats();
    }

    /** How far along the track it is. */
    public double at() {
        return at;
    }

    /** The same, {@code partial} of the way from the last tick to this one. */
    public double at(float partial) {
        return before + (at - before) * partial;
    }

    /**
     * Puts it on the track of {@code next} at {@code s}, once a tick.
     *
     * @param from where it was a tick ago, counted like {@code s}
     */
    public void put(CarPlaces next, double from, double s) {
        placesBefore = track() == next.track() ? places : next;
        before = from;
        places = next;
        at = s;
        Vec p = next.position(s);
        setPos(p.x(), p.y(), p.z());
        Vec d = next.along(s);
        setYRot((float) Math.toDegrees(Math.atan2(-d.x(), d.z())));
        setXRot((float) -Math.toDegrees(Math.asin(Math.max(-1, Math.min(1, d.y())))));
        // Around the seats, wherever they are: that is what a player clicks and what must be within their reach.
        Vec[] box = next.bounds(s);
        setBoundingBox(new AABB(box[0].x(), box[0].y(), box[0].z(), box[1].x(), box[1].y(), box[1].z()));
    }

    @Override
    public void tick() {
        super.tick();
        if (level().isClientSide()) {
            clientDriver.place(this);
        } else if (RideServer.run((ServerLevel) level(), ride()) == null) {
            ejectPassengers();
            discard();
        }
    }

    @Override
    public InteractionResult interact(Player player, InteractionHand hand, Vec3 location) {
        if (player.isSecondaryUseActive() || locked() || getPassengers().size() >= seats() || player.isPassenger()) {
            return InteractionResult.PASS;
        }
        if (!level().isClientSide() && !player.startRiding(this)) {
            return InteractionResult.PASS;
        }
        return InteractionResult.SUCCESS;
    }

    @Override
    protected boolean canAddPassenger(Entity passenger) {
        return passenger instanceof Player && getPassengers().size() < seats();
    }

    @Override
    protected void addPassenger(Entity passenger) {
        left = -1;
        super.addPassenger(passenger);
    }

    /** Minecraft takes a rider off before it asks where they go, so their seat is kept until then. */
    @Override
    protected void removePassenger(Entity passenger) {
        int seat = seat(passenger);
        super.removePassenger(passenger);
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
        move.accept(passenger, hip.x(), hip.y() - CarPlaces.HIP_ABOVE_FEET, hip.z());
    }

    @Override
    public Vec3 getDismountLocationForPassenger(LivingEntity passenger) {
        if (places == null) {
            return super.getDismountLocationForPassenger(passenger);
        }
        double s = at;
        if (level() instanceof ServerLevel server) {
            RideRun run = RideServer.run(server, ride());
            s = run == null ? at : run.exit(this);
        }
        int seat = seat(passenger);
        for (Vec exit : places.exits(s, seat)) {
            Vec3 spot = standingSpot(passenger, BlockPos.containing(exit.x(), exit.y(), exit.z()));
            if (spot != null) {
                return spot;
            }
        }
        Vec middle = places.position(s);
        double above = places.family().hangs() ? places.seat(seat).up() - CarPlaces.HIP_ABOVE_FEET : 1;
        return new Vec3(middle.x(), middle.y() + above, middle.z());
    }

    /** Standing on the floor under {@code pos}, if there is one and the passenger fits there. */
    private @Nullable Vec3 standingSpot(LivingEntity passenger, BlockPos pos) {
        BlockPos floor = pos.below();
        VoxelShape shape = level().getBlockState(floor).getCollisionShape(level(), floor);
        if (shape.isEmpty()) {
            return null;
        }
        Vec3 spot = new Vec3(pos.getX() + 0.5, floor.getY() + shape.max(Direction.Axis.Y), pos.getZ() + 0.5);
        return level().noCollision(passenger, passenger.getDimensions(Pose.STANDING).makeBoundingBox(spot)) ? spot : null;
    }

    @Override
    public boolean shouldBeSaved() {
        return false;
    }

    @Override
    public boolean isPickable() {
        return !locked() && !isRemoved();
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
    }

    @Override
    public boolean hurtServer(ServerLevel level, DamageSource source, float amount) {
        return false;
    }

    //? if >=1.21.6 {
    @Override
    protected void readAdditionalSaveData(ValueInput input) {
    }

    @Override
    protected void addAdditionalSaveData(ValueOutput output) {
    }
    //?} else {
    /*@Override
    protected void readAdditionalSaveData(net.minecraft.nbt.CompoundTag tag) {
    }

    @Override
    protected void addAdditionalSaveData(net.minecraft.nbt.CompoundTag tag) {
    }
    *///?}
}
