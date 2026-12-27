package za.co.neroland.nerocoasters.network;

import java.util.ArrayList;
import java.util.List;

import net.minecraft.core.BlockPos;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;

import za.co.neroland.nerocoasters.NeroCoastersCommon;
import za.co.neroland.nerocoasters.ride.Ride;
import za.co.neroland.nerocoasters.ride.TrainState;
import za.co.neroland.nerocoasters.track.Section;
import za.co.neroland.nerocoasters.track.TrackNode;

/**
 * The payloads on {@code nerocoasters:main}, all clientbound, sent only to players near the ride. None carries a player:
 * not the owner, not a rider.
 */
public final class RidePayloads {

    private RidePayloads() {
    }

    //? if >=1.20.5 {
    static <T extends CustomPacketPayload> CustomPacketPayload.Type<T> payloadType(String path) {
        return new CustomPacketPayload.Type<>(Identifier.fromNamespaceAndPath(NeroCoastersCommon.MOD_ID, path));
    }
    //?} else {
    /*// Before 1.20.5 a payload type (Core's LegacyPayload.Type) also names its class (a rename adds it at each TYPE).
    static <T extends CustomPacketPayload> CustomPacketPayload.Type<T> payloadType(String path, Class<T> payloadClass) {
        return new CustomPacketPayload.Type<>(Identifier.fromNamespaceAndPath(NeroCoastersCommon.MOD_ID, path),
                payloadClass);
    }
    *///?}

    /**
     * One ride's track, from which a client works out the same shape as the server.
     *
     * @param lean    what {@code RideTrack.lean()} holds
     * @param broken  the blocks of track that are missing
     * @param gravity the share of Earth's gravity in this world
     */
    public record RideSync(int id, boolean closed, List<TrackNode> nodes, short[] lean, List<BlockPos> broken, int cars,
            float gravity) implements CustomPacketPayload {

        public static final CustomPacketPayload.Type<RideSync> TYPE = payloadType("ride");
        public static final StreamCodec<FriendlyByteBuf, RideSync> STREAM_CODEC = StreamCodec.of((b, p) -> {
            b.writeVarInt(p.id);
            b.writeBoolean(p.closed);
            b.writeVarInt(p.nodes.size());
            for (TrackNode node : p.nodes) {
                writeNode(b, node);
            }
            b.writeVarInt(p.lean.length);
            for (short lean : p.lean) {
                b.writeShort(lean);
            }
            b.writeVarInt(p.broken.size());
            for (BlockPos pos : p.broken) {
                b.writeBlockPos(pos);
            }
            b.writeByte(p.cars);
            b.writeFloat(p.gravity);
        }, b -> {
            int id = b.readVarInt();
            boolean closed = b.readBoolean();
            List<TrackNode> nodes = new ArrayList<>();
            for (int left = b.readVarInt(); left > 0; left--) {
                nodes.add(readNode(b));
            }
            int length = b.readVarInt();
            if (length < 0 || length > b.readableBytes() / 2) {
                throw new IllegalArgumentException("bad lean length");
            }
            short[] lean = new short[length];
            for (int i = 0; i < length; i++) {
                lean[i] = b.readShort();
            }
            List<BlockPos> broken = new ArrayList<>();
            for (int left = b.readVarInt(); left > 0; left--) {
                broken.add(b.readBlockPos());
            }
            return new RideSync(id, closed, nodes, lean, broken, b.readByte(), b.readFloat());
        });

        @Override
        public Type<RideSync> type() {
            return TYPE;
        }
    }

    private static void writeNode(FriendlyByteBuf b, TrackNode node) {
        b.writeBlockPos(Ride.at(node));
        b.writeByte((node.steered() ? 1 : 0) | (node.leaning() ? 2 : 0) | node.section().ordinal() << 2);
        if (node.steered()) {
            b.writeFloat(node.yaw());
            b.writeFloat(node.pitch());
        }
        if (node.leaning()) {
            b.writeFloat(node.lean());
        }
    }

    private static TrackNode readNode(FriendlyByteBuf b) {
        BlockPos pos = b.readBlockPos();
        int flags = b.readByte();
        boolean steered = (flags & 1) != 0;
        boolean leaning = (flags & 2) != 0;
        float yaw = steered ? b.readFloat() : 0;
        float pitch = steered ? b.readFloat() : 0;
        return new TrackNode(Ride.cell(pos).middle(), steered, yaw, pitch, leaning, leaning ? b.readFloat() : 0,
                Section.byNumber(flags >> 2 & 31));
    }

    /**
     * Where a ride's train is. The client carries on from here with the same sums until the next one.
     *
     * @param stopAt where it comes to rest in the station; NaN to drive on
     */
    public record TrainSync(int id, TrainState state, double distance, double speed, boolean powered, double stopAt)
            implements CustomPacketPayload {

        public static final CustomPacketPayload.Type<TrainSync> TYPE = payloadType("train");
        public static final StreamCodec<FriendlyByteBuf, TrainSync> STREAM_CODEC = StreamCodec.of((b, p) -> {
            b.writeVarInt(p.id);
            b.writeByte(p.state.ordinal());
            b.writeDouble(p.distance);
            b.writeDouble(p.speed);
            b.writeBoolean(p.powered);
            b.writeDouble(p.stopAt);
        }, b -> new TrainSync(b.readVarInt(), TrainState.byNumber(b.readByte()), b.readDouble(), b.readDouble(),
                b.readBoolean(), b.readDouble()));

        @Override
        public Type<TrainSync> type() {
            return TYPE;
        }
    }

    /** The ride is gone or too far away: drop it. */
    public record RideForget(int id) implements CustomPacketPayload {

        public static final CustomPacketPayload.Type<RideForget> TYPE = payloadType("forget");
        public static final StreamCodec<FriendlyByteBuf, RideForget> STREAM_CODEC =
                StreamCodec.of((b, p) -> b.writeVarInt(p.id), b -> new RideForget(b.readVarInt()));

        @Override
        public Type<RideForget> type() {
            return TYPE;
        }
    }
}
