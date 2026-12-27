package za.co.neroland.nerocoasters.block;

import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;

import org.jetbrains.annotations.Nullable;

import za.co.neroland.nerocoasters.physics.Rating;
import za.co.neroland.nerocoasters.registry.ModBlockEntities;
import za.co.neroland.nerocoasters.ride.Ride;
import za.co.neroland.nerocoasters.ride.RideStatus;
import za.co.neroland.nerocoasters.server.RidePower;
import za.co.neroland.nerocoasters.server.RideRun;
import za.co.neroland.nerocoasters.server.RideServer;
import za.co.neroland.nerocoasters.server.Tickets;

/** What a Ride Sign shows, for its renderer. Worked out again every two seconds, sent when it changed, never saved. */
public class RideSignBlockEntity extends BlockEntity {

    private static final int LOOK_EVERY = 40;
    /** The wait is told in steps of this many seconds, so the sign does not count. */
    private static final int WAIT_STEP = 10;

    /**
     * What the sign tells of its ride: its name, empty while it has none, what kind of ride it is ({@link #look}), its
     * ratings, what a guest pays, about how long until they can leave, and its {@link RideStatus} by number.
     */
    public record Shown(String name, int family, float excitement, float intensity, float nausea, int price,
            int waitSeconds, int state) {

        public RideStatus status() {
            return RideStatus.byNumber(state);
        }
    }

    private @Nullable Shown shown;
    private int clock;

    public RideSignBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.RIDE_SIGN.get(), pos, state);
    }

    /** Null while there is no ride near it. */
    public @Nullable Shown shown() {
        return shown;
    }

    void tick(ServerLevel server) {
        if (clock++ % LOOK_EVERY != 0) {
            return;
        }
        Shown now = read(server);
        if (now == null ? shown != null : !now.equals(shown)) {
            shown = now;
            server.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), Block.UPDATE_CLIENTS);
        }
    }

    /** The kind of a ride as one number: its coaster family, or below zero for a flat ride ({@code -1 - kind}). */
    private static int look(Ride ride) {
        return ride.flat() == null ? ride.livery().family().ordinal() : -1 - ride.flat().kind().ordinal();
    }

    private @Nullable Shown read(ServerLevel server) {
        Ride ride = RidePower.rideNear(server, worldPosition, RidePower.PARK_REACH);
        RideRun run = RideServer.run(server, ride);
        if (run == null) {
            return null;
        }
        Rating rating = run.rating();
        return new Shown(ride.name(), look(ride), (float) rating.excitement(),
                (float) rating.intensity(), (float) rating.nausea(), Tickets.price(ride), run.wait(WAIT_STEP),
                run.signStatus().ordinal());
    }

    // ---- to the client ----------------------------------------------------------------------------------------

    @Override
    public Packet<ClientGamePacketListener> getUpdatePacket() {
        return ClientboundBlockEntityDataPacket.create(this);
    }

    private CompoundTag write() {
        CompoundTag tag = new CompoundTag();
        // Always something: a client does not read an empty tag.
        tag.putBoolean("ride", shown != null);
        if (shown != null) {
            tag.putString("name", shown.name());
            tag.putInt("family", shown.family());
            tag.putFloat("excitement", shown.excitement());
            tag.putFloat("intensity", shown.intensity());
            tag.putFloat("nausea", shown.nausea());
            tag.putInt("price", shown.price());
            tag.putInt("wait", shown.waitSeconds());
            tag.putInt("state", shown.state());
        }
        return tag;
    }

    //? if >=26.4 {
    @Override
    public CompoundTag getUpdateTag(net.minecraft.core.HolderGetter.Provider registries) {
        return write();
    }
    //?} else if >=1.20.5 {
    /*@Override
    public CompoundTag getUpdateTag(net.minecraft.core.HolderLookup.Provider registries) {
        return write();
    }
    *///?} else {
    /*@Override
    public CompoundTag getUpdateTag() {
        return write();
    }
    *///?}

    //? if >=1.21.6 {
    @Override
    protected void loadAdditional(ValueInput input) {
        super.loadAdditional(input);
        shown = !input.getBooleanOr("ride", false) ? null : new Shown(input.getStringOr("name", ""),
                input.getIntOr("family", 0), input.getFloatOr("excitement", 0), input.getFloatOr("intensity", 0),
                input.getFloatOr("nausea", 0), input.getIntOr("price", 0), input.getIntOr("wait", 0),
                input.getIntOr("state", 0));
    }
    //?} else if >=1.21.5 {
    /*@Override
    protected void loadAdditional(CompoundTag tag, net.minecraft.core.HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        shown = !tag.getBooleanOr("ride", false) ? null : new Shown(tag.getStringOr("name", ""),
                tag.getIntOr("family", 0), tag.getFloatOr("excitement", 0), tag.getFloatOr("intensity", 0),
                tag.getFloatOr("nausea", 0), tag.getIntOr("price", 0), tag.getIntOr("wait", 0),
                tag.getIntOr("state", 0));
    }
    *///?} else {
    /*@Override
    protected void loadAdditional(CompoundTag tag, net.minecraft.core.HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        shown = !tag.getBoolean("ride") ? null : new Shown(tag.getString("name"), tag.getInt("family"),
                tag.getFloat("excitement"), tag.getFloat("intensity"), tag.getFloat("nausea"), tag.getInt("price"),
                tag.getInt("wait"), tag.getInt("state"));
    }
    *///?}
}
