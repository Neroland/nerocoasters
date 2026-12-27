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
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.VoxelShape;

import org.jetbrains.annotations.Nullable;

import za.co.neroland.nerocoasters.registry.ModEntities;
import za.co.neroland.nerocoasters.ride.CarPlaces;
import za.co.neroland.nerocoasters.server.RideRun;
import za.co.neroland.nerocoasters.server.RideServer;
import za.co.neroland.nerocoasters.track.TrackPath;
import za.co.neroland.nerocoasters.track.Vec;

/**
 * One car of a train. It never moves by itself: the server's {@link RideRun} and, on a client, the client's copy of the
 * ride put it on the track every tick. It is never saved, and it keeps nothing about who sits in it.
 */
public class CarEntity extends Entity {

    public static final int SEATS = CarPlaces.SEATS;

    private static final EntityDataAccessor<Integer> RIDE =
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

    private @Nullable TrackPath track;
    private double at;
    private double before;

    public CarEntity(EntityType<? extends CarEntity> type, Level level) {
        super(type, level);
        this.noPhysics = true;
    }

    public CarEntity(ServerLevel level, int ride, int index) {
        this(ModEntities.CAR.get(), level);
        entityData.set(RIDE, ride);
        entityData.set(INDEX, index);
    }

    /** Client only: who moves the cars there. */
    public static void drive(Driver driver) {
        clientDriver = driver;
    }

    public int ride() {
        return entityData.get(RIDE);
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
        return track;
    }

    /** How far along the track it is. */
    public double at() {
        return at;
    }

    /** The same, {@code partial} of the way from the last tick to this one. */
    public double at(float partial) {
        return before + (at - before) * partial;
    }

    /** Puts it on {@code on} at {@code s}, once a tick. */
    public void put(TrackPath on, double s) {
        before = track == on && Math.abs(s - at) < 8 ? at : s;
        track = on;
        at = s;
        Vec p = on.position(s);
        setPos(p.x(), p.y(), p.z());
        Vec d = on.direction(s);
        setYRot((float) Math.toDegrees(Math.atan2(-d.x(), d.z())));
        setXRot((float) -Math.toDegrees(Math.asin(Math.max(-1, Math.min(1, d.y())))));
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
        if (player.isSecondaryUseActive() || locked() || getPassengers().size() >= SEATS || player.isPassenger()) {
            return InteractionResult.PASS;
        }
        if (!level().isClientSide() && !player.startRiding(this)) {
            return InteractionResult.PASS;
        }
        return InteractionResult.SUCCESS;
    }

    @Override
    protected boolean canAddPassenger(Entity passenger) {
        return passenger instanceof Player && getPassengers().size() < SEATS;
    }

    @Override
    protected void positionRider(Entity passenger, MoveFunction move) {
        if (track == null) {
            super.positionRider(passenger, move);
            return;
        }
        Vec hip = CarPlaces.hip(track, at, Math.max(0, getPassengers().indexOf(passenger)));
        move.accept(passenger, hip.x(), hip.y() - CarPlaces.HIP_ABOVE_FEET, hip.z());
    }

    @Override
    public Vec3 getDismountLocationForPassenger(LivingEntity passenger) {
        if (track == null) {
            return super.getDismountLocationForPassenger(passenger);
        }
        double s = at;
        if (level() instanceof ServerLevel server) {
            RideRun run = RideServer.run(server, ride());
            s = run == null ? at : run.exit(this);
        }
        Vec middle = track.position(s);
        Vec along = track.direction(s);
        Vec left = new Vec(along.z(), 0, -along.x()).unit();
        int seat = Math.max(0, getPassengers().indexOf(passenger));
        double side = seat % 2 == 0 ? 1 : -1;
        for (double aside : new double[] {1.6 * side, -1.6 * side, 2.4 * side, -2.4 * side}) {
            Vec beside = middle.plus(left.times(aside));
            for (int down = -1; down <= 3; down++) {
                Vec3 spot = standingSpot(passenger, BlockPos.containing(beside.x(), beside.y() - down, beside.z()));
                if (spot != null) {
                    return spot;
                }
            }
        }
        return new Vec3(middle.x(), middle.y() + 1, middle.z());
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
