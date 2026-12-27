package za.co.neroland.nerocoasters.ride;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.TreeSet;
import java.util.UUID;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

import net.minecraft.core.BlockPos;
import net.minecraft.core.UUIDUtil;

import org.jetbrains.annotations.Nullable;

import za.co.neroland.nerocoasters.flat.Flat;
import za.co.neroland.nerocoasters.flat.FlatKind;
import za.co.neroland.nerocoasters.music.Music;
import za.co.neroland.nerocoasters.physics.RideForces;
import za.co.neroland.nerocoasters.track.Cell;
import za.co.neroland.nerocoasters.track.Section;
import za.co.neroland.nerocoasters.track.TrackNode;
import za.co.neroland.nerocoasters.track.Vec;

/**
 * One ride as it is saved: its nodes in the order a train passes them, and how it is run. Its only player data are the
 * game UUIDs of its owner and its operators; nothing here says who rode it. The train is not saved: it waits in the station after a restart.
 * Server thread only.
 */
public final class Ride {

    /** The longest name a player can give. */
    public static final int NAME_LENGTH = 32;

    /** A node's block, and where in it the track runs when that is not the middle. */
    static final Codec<TrackNode> NODE = RecordCodecBuilder.create(i -> i.group(
            BlockPos.CODEC.fieldOf("at").forGetter(Ride::at),
            Codec.DOUBLE.optionalFieldOf("dx", 0.5).forGetter(n -> n.pos().x() - Math.floor(n.pos().x())),
            Codec.DOUBLE.optionalFieldOf("dy", 0.5).forGetter(n -> n.pos().y() - Math.floor(n.pos().y())),
            Codec.DOUBLE.optionalFieldOf("dz", 0.5).forGetter(n -> n.pos().z() - Math.floor(n.pos().z())),
            Codec.BOOL.optionalFieldOf("steered", false).forGetter(TrackNode::steered),
            Codec.FLOAT.optionalFieldOf("yaw", 0F).forGetter(TrackNode::yaw),
            Codec.FLOAT.optionalFieldOf("pitch", 0F).forGetter(TrackNode::pitch),
            Codec.BOOL.optionalFieldOf("leaning", false).forGetter(TrackNode::leaning),
            Codec.FLOAT.optionalFieldOf("lean", 0F).forGetter(TrackNode::lean),
            Codec.INT.optionalFieldOf("section", 0).forGetter(n -> n.section().ordinal()),
            Codec.INT.optionalFieldOf("value", 0).forGetter(TrackNode::value))
            .apply(i, (at, dx, dy, dz, steered, yaw, pitch, leaning, lean, section, value) -> new TrackNode(
                    new Vec(at.getX() + dx, at.getY() + dy, at.getZ() + dz), steered, yaw, pitch, leaning, lean,
                    Section.byNumber(section), value)));

    static final Codec<Flat> FLAT = RecordCodecBuilder.create(i -> i.group(
            Codec.INT.fieldOf("kind").forGetter(f -> f.kind().ordinal()),
            Codec.INT.optionalFieldOf("size", 0).forGetter(Flat::size),
            BlockPos.CODEC.fieldOf("base").forGetter(f -> pos(f.base())),
            Codec.INT.optionalFieldOf("front", 0).forGetter(Flat::front))
            .apply(i, (kind, size, base, front) -> new Flat(FlatKind.byNumber(kind), size, cell(base), front)));

    static final Codec<Livery> LIVERY = Codec.INT.xmap(Livery::unpacked, Livery::packed);

    /** What a ride runs on: a track, or a flat ride's own frame. One group of fields, for a codec holds no more than 16. */
    private record Course(List<TrackNode> nodes, boolean closed, Optional<Flat> flat) {

        static final MapCodec<Course> CODEC = RecordCodecBuilder.mapCodec(i -> i.group(
                NODE.listOf().optionalFieldOf("nodes", List.of()).forGetter(Course::nodes),
                Codec.BOOL.optionalFieldOf("closed", false).forGetter(Course::closed),
                FLAT.optionalFieldOf("flat").forGetter(Course::flat))
                .apply(i, Course::new));
    }

    public static final Codec<Ride> CODEC = RecordCodecBuilder.create(i -> i.group(
            Codec.INT.fieldOf("id").forGetter(Ride::id),
            UUIDUtil.CODEC.optionalFieldOf("owner").forGetter(r -> Optional.ofNullable(r.owner)),
            Codec.STRING.optionalFieldOf("name", "").forGetter(Ride::name),
            Course.CODEC.forGetter(r -> new Course(r.nodes, r.closed, Optional.ofNullable(r.flat))),
            BlockPos.CODEC.listOf().optionalFieldOf("broken", List.of()).forGetter(r -> List.copyOf(r.broken)),
            Codec.BOOL.optionalFieldOf("open", true).forGetter(Ride::open),
            Codec.INT.optionalFieldOf("cars", 0).forGetter(Ride::cars),
            Codec.INT.optionalFieldOf("dispatch", Dispatch.WITH_RIDERS.ordinal()).forGetter(r -> r.dispatch.ordinal()),
            Codec.BOOL.optionalFieldOf("show", false).forGetter(Ride::show),
            Works.CODEC.optionalFieldOf("works", Works.NONE).forGetter(Ride::works),
            BlockPos.CODEC.listOf().optionalFieldOf("owed", List.of()).forGetter(r -> List.copyOf(r.owed)),
            LIVERY.optionalFieldOf("livery", Livery.PLAIN).forGetter(Ride::livery),
            Codec.INT.optionalFieldOf("trains", 1).forGetter(Ride::trains),
            Codec.INT.optionalFieldOf("away", 0).forGetter(Ride::away),
            Park.CODEC.optionalFieldOf("park", Park.NEW).forGetter(Ride::park),
            Music.CODEC.optionalFieldOf("music", Music.NONE).forGetter(Ride::music))
            .apply(i, Ride::new));

    private final int id;
    private @Nullable UUID owner;
    private String name;
    private List<TrackNode> nodes;
    private boolean closed;
    private @Nullable Flat flat;
    private final Set<BlockPos> broken = new TreeSet<>();
    private final Set<BlockPos> owed = new TreeSet<>();
    private boolean open;
    private int cars;
    private Dispatch dispatch;
    /** Built by the gallery: it needs no power and belongs to nobody. */
    private final boolean show;
    private Works works;
    private Livery livery;
    private int trains;
    private int away;
    private Park park;
    private Music music;

    public Ride(int id, @Nullable UUID owner, List<TrackNode> nodes, boolean closed, boolean show) {
        this(id, Optional.ofNullable(owner), "", new Course(nodes, closed, Optional.empty()), List.of(), true, 0, Dispatch.WITH_RIDERS.ordinal(), show,
                Works.NONE, List.of(), Livery.PLAIN, 1, 0, Park.NEW, Music.NONE);
    }

    private Ride(int id, Optional<UUID> owner, String name, Course course, List<BlockPos> broken,
            boolean open, int cars, int dispatch, boolean show, Works works, List<BlockPos> owed,
            Livery livery, int trains, int away, Park park, Music music) {
        this.id = id;
        this.owner = owner.orElse(null);
        this.name = name;
        this.nodes = List.copyOf(course.nodes);
        this.closed = course.closed && nodes.size() > 2;
        this.flat = course.flat.orElse(null);
        this.broken.addAll(broken);
        this.open = open;
        this.cars = Math.max(0, Math.min(RideTrack.MOST_CARS, cars));
        this.dispatch = Dispatch.byNumber(dispatch);
        this.show = show;
        this.works = works;
        this.owed.addAll(owed);
        this.livery = livery;
        this.trains = limited(trains);
        this.away = away;
        this.park = park;
        this.music = music;
    }

    /** The block a node stands in. */
    public static BlockPos at(TrackNode node) {
        return BlockPos.containing(node.pos().x(), node.pos().y(), node.pos().z());
    }

    public static Cell cell(BlockPos pos) {
        return new Cell(pos.getX(), pos.getY(), pos.getZ());
    }

    public static BlockPos pos(Cell cell) {
        return new BlockPos(cell.x(), cell.y(), cell.z());
    }

    public int id() {
        return id;
    }

    /** Whose ride it is; null when it belongs to nobody (its owner's data was erased, or the gallery built it). */
    public @Nullable UUID owner() {
        return owner;
    }

    void setOwner(@Nullable UUID next) {
        owner = next;
    }

    /** The name its owner gave it, or an empty string. */
    public String name() {
        return name;
    }

    void setName(String next) {
        name = next;
    }

    public List<TrackNode> nodes() {
        return nodes;
    }

    public boolean closed() {
        return closed;
    }

    /** What it is when it is a ride without a track; null for a coaster. */
    public @Nullable Flat flat() {
        return flat;
    }

    void setFlat(@Nullable Flat next) {
        flat = next;
    }

    void setTrack(List<TrackNode> next, boolean circuit) {
        nodes = List.copyOf(next);
        closed = circuit && next.size() > 2;
    }

    /** The number of the node at {@code pos}, or -1. */
    public int indexOf(BlockPos pos) {
        for (int i = 0; i < nodes.size(); i++) {
            if (at(nodes.get(i)).equals(pos)) {
                return i;
            }
        }
        return -1;
    }

    /** The blocks of track that are missing; the ride stands still until they are repaired. */
    public Set<BlockPos> broken() {
        return broken;
    }

    /** The missing blocks that take material in a free build too: they were laid once and somebody broke them. */
    public Set<BlockPos> owed() {
        return owed;
    }

    /** Whether trains leave the station. */
    public boolean open() {
        return open;
    }

    void setOpen(boolean next) {
        open = next;
    }

    /** How many trains it was given; the track may have room for fewer. */
    public int trains() {
        return trains;
    }

    void setTrains(int next) {
        trains = limited(next);
    }

    private static int limited(int trains) {
        return Math.max(1, Math.min(RideTrack.MOST_TRAINS, trains));
    }

    /** Which pieces of moving track have a train stored on them, one bit for each, see {@link Traffic#awayBits()}. */
    public int away() {
        return away;
    }

    void setAway(int next) {
        away = next;
    }

    /** How it is run for its guests. */
    public Park park() {
        return park;
    }

    void setPark(Park next) {
        park = next;
    }

    /** What it plays on board. */
    public Music music() {
        return music;
    }

    void setMusic(Music next) {
        music = next;
    }

    /** The cars each of its trains was given; a short station may take fewer. */
    public int cars() {
        return cars;
    }

    void setCars(int next) {
        cars = Math.max(0, Math.min(RideTrack.MOST_CARS, next));
    }

    public Dispatch dispatch() {
        return dispatch;
    }

    void setDispatch(Dispatch next) {
        dispatch = next;
    }

    public boolean show() {
        return show;
    }

    /** Its plan, its supports and how it is built. */
    public Works works() {
        return works;
    }

    void setWorks(Works next) {
        works = next;
    }

    /** What kind of coaster it is, and its paint. */
    public Livery livery() {
        return livery;
    }

    void setLivery(Livery next) {
        livery = next;
    }

    /** The train this ride runs, on a world with {@code gravity} of Earth's. */
    public RideForces forces(double gravity) {
        return livery.family().forces(gravity, cars);
    }

    /** The car items in it: those of every train. */
    public int carItems() {
        return cars * trains;
    }

    /** A copy of the nodes with one of them changed. */
    public List<TrackNode> with(int index, TrackNode node) {
        List<TrackNode> next = new ArrayList<>(nodes);
        next.set(index, node);
        return next;
    }
}
