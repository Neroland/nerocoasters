package za.co.neroland.nerocoasters.network;

import java.util.ArrayList;
import java.util.List;

import io.netty.handler.codec.DecoderException;

import net.minecraft.core.BlockPos;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;

import org.jetbrains.annotations.Nullable;

import za.co.neroland.nerocoasters.NeroCoastersCommon;
import za.co.neroland.nerocoasters.flat.Flat;
import za.co.neroland.nerocoasters.flat.FlatKind;
import za.co.neroland.nerocoasters.music.Music;
import za.co.neroland.nerocoasters.music.Song;
import za.co.neroland.nerocoasters.ride.CartState;
import za.co.neroland.nerocoasters.ride.Guide;
import za.co.neroland.nerocoasters.ride.Livery;
import za.co.neroland.nerocoasters.ride.Missing;
import za.co.neroland.nerocoasters.ride.Ride;
import za.co.neroland.nerocoasters.ride.RideStatus;
import za.co.neroland.nerocoasters.ride.TrainState;
import za.co.neroland.nerocoasters.track.Section;
import za.co.neroland.nerocoasters.track.Support;
import za.co.neroland.nerocoasters.track.TrackNode;
import za.co.neroland.nerocoasters.track.Vec;

/**
 * The payloads on {@code nerocoasters:main}. What is sent to the players near a ride names nobody: not the owner, not a
 * rider. Only {@link DeskInfo} has names, for the one who runs the ride and has its Control Desk open.
 */
public final class RidePayloads {

    /** The most characters of a name on the wire. */
    private static final int TEXT = 64;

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
     * @param lean     what {@code RideTrack.lean()} holds
     * @param broken   the blocks of nodes, track and supports that are missing
     * @param building whether they are still to be built, not broken
     * @param gravity  the share of Earth's gravity in this world
     * @param flat     what it is when it has no track; null for a coaster
     */
    public record RideSync(int id, boolean closed, List<TrackNode> nodes, short[] lean, List<Support> supports,
            List<BlockPos> broken, boolean building, int cars, float gravity, Livery livery, @Nullable Flat flat)
            implements CustomPacketPayload {

        public static final CustomPacketPayload.Type<RideSync> TYPE = payloadType("ride");
        public static final StreamCodec<FriendlyByteBuf, RideSync> STREAM_CODEC = StreamCodec.of((b, p) -> {
            b.writeVarInt(p.id);
            writeTrack(b, p.closed, p.nodes, p.lean, p.supports);
            writeBlocks(b, p.broken);
            b.writeBoolean(p.building);
            b.writeByte(p.cars);
            b.writeFloat(p.gravity);
            b.writeInt(p.livery.packed());
            writeFlat(b, p.flat);
        }, b -> {
            int id = b.readVarInt();
            boolean closed = b.readBoolean();
            List<TrackNode> nodes = readNodes(b);
            short[] lean = readShorts(b);
            List<Support> supports = readSupports(b);
            List<BlockPos> broken = readBlocks(b);
            return new RideSync(id, closed, nodes, lean, supports, broken, b.readBoolean(), b.readByte(), b.readFloat(),
                    Livery.unpacked(b.readInt()), readFlat(b));
        });

        /** The same ride after some blocks were laid or broke. */
        public RideSync after(Missing.Change change) {
            return new RideSync(id, closed, nodes, lean, supports, Missing.after(broken, change), building, cars, gravity,
                    livery, flat);
        }

        @Override
        public Type<RideSync> type() {
            return TYPE;
        }
    }

    /** The blocks of a ride that were laid or broke since the client was last told. Its shape is the same. */
    public record RideChange(int id, Missing.Change change) implements CustomPacketPayload {

        public static final CustomPacketPayload.Type<RideChange> TYPE = payloadType("ride_change");
        public static final StreamCodec<FriendlyByteBuf, RideChange> STREAM_CODEC = StreamCodec.of((b, p) -> {
            b.writeVarInt(p.id);
            writeBlocks(b, p.change.laid());
            writeBlocks(b, p.change.broken());
        }, b -> new RideChange(b.readVarInt(), new Missing.Change(readBlocks(b), readBlocks(b))));

        @Override
        public Type<RideChange> type() {
            return TYPE;
        }
    }

    /**
     * The plan a Ride Designer shows as a ghost.
     *
     * @param nodes     none: there is no plan (any more)
     * @param seat      how hard riders are pressed into the seat, one value a block, in tenths of their weight; empty
     *                  when a train cannot run on it yet
     * @param stalledAt where the train of the test run stopped, in blocks from the first node; NaN when it did not
     * @param blocked   blocks something else stands in the way of
     */
    public record PlanSync(int id, boolean closed, List<TrackNode> nodes, short[] lean, List<Support> supports,
            short[] seat, double stalledAt, List<BlockPos> blocked, int cars, float gravity, Livery livery)
            implements CustomPacketPayload {

        public static final CustomPacketPayload.Type<PlanSync> TYPE = payloadType("plan");
        public static final StreamCodec<FriendlyByteBuf, PlanSync> STREAM_CODEC = StreamCodec.of((b, p) -> {
            b.writeVarInt(p.id);
            writeTrack(b, p.closed, p.nodes, p.lean, p.supports);
            writeShorts(b, p.seat);
            b.writeDouble(p.stalledAt);
            writeBlocks(b, p.blocked);
            b.writeByte(p.cars);
            b.writeFloat(p.gravity);
            b.writeInt(p.livery.packed());
        }, b -> {
            int id = b.readVarInt();
            boolean closed = b.readBoolean();
            List<TrackNode> nodes = readNodes(b);
            short[] lean = readShorts(b);
            List<Support> supports = readSupports(b);
            short[] seat = readShorts(b);
            double stalledAt = b.readDouble();
            List<BlockPos> blocked = readBlocks(b);
            return new PlanSync(id, closed, nodes, lean, supports, seat, stalledAt, blocked, b.readByte(), b.readFloat(),
                    Livery.unpacked(b.readInt()));
        });

        @Override
        public Type<PlanSync> type() {
            return TYPE;
        }
    }

    /** Send an empty ghost train once round the plan. */
    public record PlanTest(int id) implements CustomPacketPayload {

        public static final CustomPacketPayload.Type<PlanTest> TYPE = payloadType("plan_test");
        public static final StreamCodec<FriendlyByteBuf, PlanTest> STREAM_CODEC =
                StreamCodec.of((b, p) -> b.writeVarInt(p.id), b -> new PlanTest(b.readVarInt()));

        @Override
        public Type<PlanTest> type() {
            return TYPE;
        }
    }

    /**
     * Where a ride's Builder Cart is. The client carries it on to {@code goal} at {@code speed}.
     *
     * @param distance in blocks from the first node
     * @param speed    blocks a second; 0 while it stands
     */
    public record CartSync(int id, CartState state, double distance, double goal, double speed)
            implements CustomPacketPayload {

        public static final CustomPacketPayload.Type<CartSync> TYPE = payloadType("cart");
        public static final StreamCodec<FriendlyByteBuf, CartSync> STREAM_CODEC = StreamCodec.of((b, p) -> {
            b.writeVarInt(p.id);
            b.writeByte(p.state.ordinal());
            b.writeDouble(p.distance);
            b.writeDouble(p.goal);
            b.writeDouble(p.speed);
        }, b -> new CartSync(b.readVarInt(), CartState.byNumber(b.readByte()), b.readDouble(), b.readDouble(),
                b.readDouble()));

        @Override
        public Type<CartSync> type() {
            return TYPE;
        }
    }

    /** The ride is finished: fireworks along its track. */
    public record RideFinished(int id) implements CustomPacketPayload {

        public static final CustomPacketPayload.Type<RideFinished> TYPE = payloadType("finished");
        public static final StreamCodec<FriendlyByteBuf, RideFinished> STREAM_CODEC =
                StreamCodec.of((b, p) -> b.writeVarInt(p.id), b -> new RideFinished(b.readVarInt()));

        @Override
        public Type<RideFinished> type() {
            return TYPE;
        }
    }

    /** The share code of the plan at the Ride Designer the player has open, for their clipboard. */
    public record PlanText(String code) implements CustomPacketPayload {

        public static final CustomPacketPayload.Type<PlanText> TYPE = payloadType("plan_text");
        public static final StreamCodec<FriendlyByteBuf, PlanText> STREAM_CODEC =
                StreamCodec.of((b, p) -> b.writeUtf(p.code, za.co.neroland.nerocoasters.design.PlanCode.LONGEST),
                        b -> new PlanText(b.readUtf(za.co.neroland.nerocoasters.design.PlanCode.LONGEST)));

        @Override
        public Type<PlanText> type() {
            return TYPE;
        }
    }

    /** Serverbound: put the plan of this share code in at the Ride Designer the sender has open. */
    public record PlanCode(int menu, String code) implements CustomPacketPayload {

        public static final CustomPacketPayload.Type<PlanCode> TYPE = payloadType("plan_code");
        public static final StreamCodec<FriendlyByteBuf, PlanCode> STREAM_CODEC = StreamCodec.of((b, p) -> {
            b.writeVarInt(p.menu);
            b.writeUtf(p.code, za.co.neroland.nerocoasters.design.PlanCode.LONGEST);
        }, b -> new PlanCode(b.readVarInt(), b.readUtf(za.co.neroland.nerocoasters.design.PlanCode.LONGEST)));

        @Override
        public Type<PlanCode> type() {
            return TYPE;
        }
    }

    /** Serverbound: what the ride of the Control Desk the sender has open is called from now on. */
    public record RideName(int menu, String name) implements CustomPacketPayload {

        public static final CustomPacketPayload.Type<RideName> TYPE = payloadType("ride_name");
        public static final StreamCodec<FriendlyByteBuf, RideName> STREAM_CODEC = StreamCodec.of((b, p) -> {
            b.writeVarInt(p.menu);
            b.writeUtf(p.name, TEXT);
        }, b -> new RideName(b.readVarInt(), b.readUtf(TEXT)));

        @Override
        public Type<RideName> type() {
            return TYPE;
        }
    }

    /**
     * A player as the one who runs a ride sees them.
     *
     * @param number what a button of this one open screen calls them; it means nothing anywhere else
     */
    public record Person(int number, String name) {
    }

    /**
     * The words on an open Control Desk.
     *
     * @param menu      the open screen it is for
     * @param name      what the ride is called, or an empty string
     * @param operators who may run the ride; empty for anybody but its owner and the operators of the server
     * @param near      who could be added, under the same rule
     * @param choice    whether the viewer owns the ride and may have a company of theirs paid for it
     * @param company   the name of the company that is paid; empty for the owner, and always for anybody else
     */
    public record DeskInfo(int menu, String name, List<Person> operators, List<Person> near, boolean choice,
            String company) implements CustomPacketPayload {

        public static final CustomPacketPayload.Type<DeskInfo> TYPE = payloadType("desk_info");
        public static final StreamCodec<FriendlyByteBuf, DeskInfo> STREAM_CODEC = StreamCodec.of((b, p) -> {
            b.writeVarInt(p.menu);
            b.writeUtf(p.name, TEXT);
            writePeople(b, p.operators);
            writePeople(b, p.near);
            b.writeBoolean(p.choice);
            b.writeUtf(p.company, TEXT);
        }, b -> new DeskInfo(b.readVarInt(), b.readUtf(TEXT), readPeople(b), readPeople(b), b.readBoolean(),
                b.readUtf(TEXT)));

        private static void writePeople(FriendlyByteBuf b, List<Person> people) {
            b.writeVarInt(people.size());
            for (Person person : people) {
                b.writeByte(person.number);
                b.writeUtf(person.name, TEXT);
            }
        }

        private static List<Person> readPeople(FriendlyByteBuf b) {
            List<Person> people = new ArrayList<>();
            for (int left = b.readVarInt(); left > 0; left--) {
                people.add(new Person(b.readUnsignedByte(), b.readUtf(TEXT)));
            }
            return people;
        }

        @Override
        public Type<DeskInfo> type() {
            return TYPE;
        }
    }

    private static void writeFlat(FriendlyByteBuf b, @Nullable Flat flat) {
        b.writeBoolean(flat != null);
        if (flat != null) {
            b.writeByte(flat.kind().ordinal());
            b.writeByte(flat.size());
            b.writeByte(flat.front());
            b.writeBlockPos(Ride.pos(flat.base()));
        }
    }

    private static @Nullable Flat readFlat(FriendlyByteBuf b) {
        if (!b.readBoolean()) {
            return null;
        }
        FlatKind kind = FlatKind.byNumber(b.readByte());
        int size = b.readByte();
        int front = b.readByte();
        return new Flat(kind, size, Ride.cell(b.readBlockPos()), front);
    }

    private static void writeBlocks(FriendlyByteBuf b, List<BlockPos> blocks) {
        b.writeVarInt(blocks.size());
        for (BlockPos pos : blocks) {
            b.writeBlockPos(pos);
        }
    }

    private static List<BlockPos> readBlocks(FriendlyByteBuf b) {
        List<BlockPos> blocks = new ArrayList<>();
        for (int left = b.readVarInt(); left > 0; left--) {
            blocks.add(b.readBlockPos());
        }
        return blocks;
    }

    private static void writeTrack(FriendlyByteBuf b, boolean closed, List<TrackNode> nodes, short[] lean,
            List<Support> supports) {
        b.writeBoolean(closed);
        b.writeVarInt(nodes.size());
        for (TrackNode node : nodes) {
            writeNode(b, node);
        }
        writeShorts(b, lean);
        b.writeVarInt(supports.size());
        for (Support support : supports) {
            b.writeDouble(support.x());
            b.writeDouble(support.z());
            b.writeVarInt(support.bottom());
            b.writeDouble(support.top());
            b.writeDouble(support.toX());
            b.writeDouble(support.toZ());
        }
    }

    private static List<TrackNode> readNodes(FriendlyByteBuf b) {
        List<TrackNode> nodes = new ArrayList<>();
        for (int left = b.readVarInt(); left > 0; left--) {
            nodes.add(readNode(b));
        }
        return nodes;
    }

    private static List<Support> readSupports(FriendlyByteBuf b) {
        List<Support> supports = new ArrayList<>();
        for (int left = b.readVarInt(); left > 0; left--) {
            supports.add(new Support(b.readDouble(), b.readDouble(), b.readVarInt(), b.readDouble(), b.readDouble(),
                    b.readDouble()));
        }
        return supports;
    }

    private static void writeShorts(FriendlyByteBuf b, short[] values) {
        b.writeVarInt(values.length);
        for (short value : values) {
            b.writeShort(value);
        }
    }

    private static short[] readShorts(FriendlyByteBuf b) {
        int length = b.readVarInt();
        if (length < 0 || length > b.readableBytes() / 2) {
            throw new IllegalArgumentException("bad length");
        }
        short[] values = new short[length];
        for (int i = 0; i < length; i++) {
            values[i] = b.readShort();
        }
        return values;
    }

    private static void writeNode(FriendlyByteBuf b, TrackNode node) {
        b.writeDouble(node.pos().x());
        b.writeDouble(node.pos().y());
        b.writeDouble(node.pos().z());
        b.writeByte((node.steered() ? 1 : 0) | (node.leaning() ? 2 : 0) | node.section().ordinal() << 2);
        b.writeShort(node.value());
        if (node.steered()) {
            b.writeFloat(node.yaw());
            b.writeFloat(node.pitch());
        }
        if (node.leaning()) {
            b.writeFloat(node.lean());
        }
    }

    private static TrackNode readNode(FriendlyByteBuf b) {
        Vec pos = new Vec(b.readDouble(), b.readDouble(), b.readDouble());
        int flags = b.readByte();
        int value = b.readShort();
        boolean steered = (flags & 1) != 0;
        boolean leaning = (flags & 2) != 0;
        float yaw = steered ? b.readFloat() : 0;
        float pitch = steered ? b.readFloat() : 0;
        return new TrackNode(pos, steered, yaw, pitch, leaning, leaning ? b.readFloat() : 0,
                Section.byNumber(flags >> 2 & 31), value);
    }

    /**
     * One train of a ride, see {@link TrafficSync}.
     *
     * @param distance where its leading car is, in blocks from the first node, counting on over every lap
     * @param turns    how often it turned back at the end of a spur
     * @param stopAt   where it stops next
     * @param out      ticks since it left a station
     */
    public record Run(int number, TrainState state, double distance, double speed, int turns, double stopAt, int out) {

        private static void write(FriendlyByteBuf b, Run run) {
            b.writeByte(run.number);
            b.writeByte(run.state.ordinal());
            b.writeDouble(run.distance);
            b.writeDouble(run.speed);
            b.writeVarInt(run.turns);
            b.writeDouble(run.stopAt);
            b.writeVarInt(run.out);
        }

        private static Run read(FriendlyByteBuf b) {
            return new Run(b.readByte(), TrainState.byNumber(b.readByte()), b.readDouble(), b.readDouble(), b.readVarInt(),
                    b.readDouble(), b.readVarInt());
        }
    }

    /** A piece of moving track: the ticks it has moved, and which way it goes; 0 while it rests. */
    public record Move(int time, int way) {
    }

    /**
     * Where a ride's trains and its moving track are. The client carries on from here with the same sums until the next
     * one.
     *
     * @param held   whether everything stands still where it is
     * @param trains every train, the stored ones too; empty while there is none
     * @param movers one for each piece of moving track, in the order of the track
     */
    public record TrafficSync(int id, boolean powered, boolean held, List<Run> trains, List<Move> movers)
            implements CustomPacketPayload {

        public static final CustomPacketPayload.Type<TrafficSync> TYPE = payloadType("traffic");
        public static final StreamCodec<FriendlyByteBuf, TrafficSync> STREAM_CODEC = StreamCodec.of((b, p) -> {
            b.writeVarInt(p.id);
            b.writeBoolean(p.powered);
            b.writeBoolean(p.held);
            b.writeByte(p.trains.size());
            p.trains.forEach(run -> Run.write(b, run));
            b.writeVarInt(p.movers.size());
            for (Move move : p.movers) {
                b.writeVarInt(move.time);
                b.writeByte(move.way);
            }
        }, b -> {
            int id = b.readVarInt();
            boolean powered = b.readBoolean();
            boolean held = b.readBoolean();
            List<Run> trains = new ArrayList<>();
            for (int left = b.readUnsignedByte(); left > 0; left--) {
                trains.add(Run.read(b));
            }
            List<Move> movers = new ArrayList<>();
            for (int left = b.readVarInt(); left > 0; left--) {
                movers.add(new Move(b.readVarInt(), b.readByte()));
            }
            return new TrafficSync(id, powered, held, trains, movers);
        });

        @Override
        public Type<TrafficSync> type() {
            return TYPE;
        }
    }

    /**
     * Where a flat ride is in its program. The client carries on from here with the same {@code FlatClock}.
     *
     * @param there whether its cabins are in the world
     * @param going whether it runs on; it stops gently where it is when not
     * @param time  seconds since the program began
     * @param rate  how fast that time passes now, 0 to 1
     * @param seed  of the program
     */
    public record FlatSync(int id, boolean there, boolean powered, boolean going, TrainState state, double time,
            double rate, int seed) implements CustomPacketPayload {

        public static final CustomPacketPayload.Type<FlatSync> TYPE = payloadType("flat");
        public static final StreamCodec<FriendlyByteBuf, FlatSync> STREAM_CODEC = StreamCodec.of((b, p) -> {
            b.writeVarInt(p.id);
            b.writeBoolean(p.there);
            b.writeBoolean(p.powered);
            b.writeBoolean(p.going);
            b.writeByte(p.state.ordinal());
            b.writeDouble(p.time);
            b.writeDouble(p.rate);
            b.writeVarInt(p.seed);
        }, b -> new FlatSync(b.readVarInt(), b.readBoolean(), b.readBoolean(), b.readBoolean(),
                TrainState.byNumber(b.readByte()), b.readDouble(), b.readDouble(), b.readVarInt()));

        @Override
        public Type<FlatSync> type() {
            return TYPE;
        }
    }

    private static void writeSong(FriendlyByteBuf b, Song song) {
        int[] notes = song.notes();
        b.writeVarInt(song.from());
        b.writeVarInt(song.to());
        b.writeVarInt(notes.length);
        for (int note : notes) {
            b.writeInt(note);
        }
    }

    private static Song readSong(FriendlyByteBuf b) {
        int from = b.readVarInt();
        int to = b.readVarInt();
        int size = b.readVarInt();
        if (size < 0 || size > Song.MOST) {
            throw new DecoderException("a song with " + size + " notes");
        }
        int[] notes = new int[size];
        for (int i = 0; i < size; i++) {
            notes[i] = b.readInt();
        }
        return Song.of(notes, from, to);
    }

    /** What a ride plays on board, see {@link Music#heard()}. */
    public record RideMusic(int id, Music music) implements CustomPacketPayload {

        public static final CustomPacketPayload.Type<RideMusic> TYPE = payloadType("music");
        public static final StreamCodec<FriendlyByteBuf, RideMusic> STREAM_CODEC = StreamCodec.of((b, p) -> {
            b.writeVarInt(p.id);
            b.writeByte(p.music.choice());
            writeSong(b, p.music.song());
        }, b -> {
            int id = b.readVarInt();
            int choice = b.readByte();
            return new RideMusic(id, new Music(choice, readSong(b)));
        });

        @Override
        public Type<RideMusic> type() {
            return TYPE;
        }
    }

    /** The song in the Ride Speaker at {@code pos}, which is about to play. */
    public record SpeakerSong(BlockPos pos, Song song) implements CustomPacketPayload {

        public static final CustomPacketPayload.Type<SpeakerSong> TYPE = payloadType("speaker");
        public static final StreamCodec<FriendlyByteBuf, SpeakerSong> STREAM_CODEC = StreamCodec.of((b, p) -> {
            b.writeBlockPos(p.pos);
            writeSong(b, p.song);
        }, b -> new SpeakerSong(b.readBlockPos(), readSong(b)));

        @Override
        public Type<SpeakerSong> type() {
            return TYPE;
        }
    }

    /** What the player can do at the station they stand or sit in. */
    public record GuideSync(Guide guide) implements CustomPacketPayload {

        public static final CustomPacketPayload.Type<GuideSync> TYPE = payloadType("guide");
        public static final StreamCodec<FriendlyByteBuf, GuideSync> STREAM_CODEC = StreamCodec.of((b, p) -> {
            Guide guide = p.guide;
            b.writeByte(guide.state().ordinal());
            b.writeVarInt(guide.price());
            b.writeVarInt(guide.seconds());
            b.writeByte(guide.status().ordinal());
            b.writeBoolean(guide.seated());
            b.writeBoolean(guide.flat());
            b.writeBoolean(guide.runs());
        }, b -> new GuideSync(new Guide(Guide.State.byNumber(b.readByte()), b.readVarInt(), b.readVarInt(),
                RideStatus.byNumber(b.readByte()), b.readBoolean(), b.readBoolean(), b.readBoolean())));

        @Override
        public Type<GuideSync> type() {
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

    /** A rider lifts their arms or takes them down. The server knows which car they sit in. */
    public record Arms(boolean up) implements CustomPacketPayload {

        public static final CustomPacketPayload.Type<Arms> TYPE = payloadType("arms");
        public static final StreamCodec<FriendlyByteBuf, Arms> STREAM_CODEC =
                StreamCodec.of((b, p) -> b.writeBoolean(p.up), b -> new Arms(b.readBoolean()));

        @Override
        public Type<Arms> type() {
            return TYPE;
        }
    }
}
