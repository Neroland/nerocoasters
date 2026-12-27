package za.co.neroland.nerocoasters.ride;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.UUID;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

import net.minecraft.core.BlockPos;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.level.saveddata.SavedDataType;

import org.jetbrains.annotations.Nullable;

import za.co.neroland.nerolandcore.data.SavedDataCompat;
import za.co.neroland.nerolandcore.data.SavedDataRecovery;

import za.co.neroland.nerocoasters.NeroCoastersCommon;
import za.co.neroland.nerocoasters.flat.Flat;
import za.co.neroland.nerocoasters.music.Music;
import za.co.neroland.nerocoasters.track.Cell;
import za.co.neroland.nerocoasters.track.Support;
import za.co.neroland.nerocoasters.track.TrackCells;
import za.co.neroland.nerocoasters.track.TrackNode;
import za.co.neroland.nerocoasters.track.TrackPath;
import za.co.neroland.nerocoasters.track.TrackShape;

/**
 * Every ride of one dimension (schema {@value #SCHEMA}), and which ride each block of track belongs to. The only player
 * data in it is each ride's owner, as a game UUID; {@link #erase} takes it out through {@code data/CoasterData}. Read
 * through Neroland Core's {@link SavedDataRecovery}, so a corrupt file never becomes a repeating crash. Server thread only.
 */
public final class RideStore extends SavedData {

    public static final int SCHEMA = 1;
    public static final Identifier ID = Identifier.fromNamespaceAndPath(NeroCoastersCommon.MOD_ID, "rides");
    private static final String NAME = ID.toString();

    public static final Codec<RideStore> CODEC = RecordCodecBuilder.create(i -> i.group(
            Codec.INT.optionalFieldOf("schema", SCHEMA).forGetter(s -> SCHEMA),
            Codec.INT.optionalFieldOf("next_id", 1).forGetter(s -> s.nextId),
            Ride.CODEC.listOf().optionalFieldOf("rides", List.of()).forGetter(s -> List.copyOf(s.rides.values())))
            .apply(i, RideStore::new));

    private int nextId = 1;
    private final Map<Integer, Ride> rides = new TreeMap<>();
    /** Every node's and every piece's block, broken pieces included. Worked out from the nodes, never saved. */
    private final Map<BlockPos, Integer> blocks = new HashMap<>();
    private final Map<Integer, Set<BlockPos>> pieces = new HashMap<>();
    private final Map<Integer, Set<BlockPos>> posts = new HashMap<>();
    /** The blocks that have to stay free for the moving pieces of a ride; only of rides that have some. */
    private final Map<Integer, Set<BlockPos>> swept = new HashMap<>();

    public RideStore() {
    }

    private RideStore(int schema, int nextId, List<Ride> saved) {
        this.nextId = Math.max(1, nextId);
        for (Ride ride : saved) {
            if (!ride.nodes().isEmpty() || ride.works().plan() != null || ride.flat() != null) {
                this.nextId = Math.max(this.nextId, ride.id() + 1);
                rides.put(ride.id(), ride);
                index(ride);
            }
        }
    }

    public static RideStore get(ServerLevel level) {
        return SavedDataRecovery.get(level, type(), RideStore::new, NAME);
    }

    /** Refreshes the recovery copy, so what was erased is gone from it too. */
    public void backupNow(ServerLevel level) {
        SavedDataRecovery.backupNow(level, type(), this, NAME);
    }

    /** The saved-data type (held in a nested class so plain-JVM tests never build it). */
    public static SavedDataType<RideStore> type() {
        return Types.TYPE;
    }

    private static final class Types {
        static final SavedDataType<RideStore> TYPE = SavedDataCompat.type(ID, RideStore::new, CODEC);
    }

    public Collection<Ride> rides() {
        return Collections.unmodifiableCollection(rides.values());
    }

    public @Nullable Ride ride(int id) {
        return rides.get(id);
    }

    /** The ride whose node or track is at {@code pos}. */
    public @Nullable Ride at(BlockPos pos) {
        Integer id = blocks.get(pos);
        return id == null ? null : rides.get(id);
    }

    /** The blocks of track between a ride's nodes, broken ones included. */
    public Set<BlockPos> pieces(Ride ride) {
        return Collections.unmodifiableSet(pieces.getOrDefault(ride.id(), Set.of()));
    }

    /** The blocks a ride's supports take up, broken ones included. */
    public Set<BlockPos> supports(Ride ride) {
        return Collections.unmodifiableSet(posts.getOrDefault(ride.id(), Set.of()));
    }

    /** The blocks a ride's moving pieces of track pass on their way. */
    public Set<BlockPos> swept(Ride ride) {
        return Collections.unmodifiableSet(swept.getOrDefault(ride.id(), Set.of()));
    }

    /** Whether a moving piece of a ride other than {@code but} passes through {@code pos}. */
    public boolean passed(BlockPos pos, @Nullable Ride but) {
        for (Map.Entry<Integer, Set<BlockPos>> entry : swept.entrySet()) {
            if ((but == null || entry.getKey() != but.id()) && entry.getValue().contains(pos)) {
                return true;
            }
        }
        return false;
    }

    /** Whether {@code pos} is one of the ride's nodes, pieces of track or supports. */
    public boolean belongs(Ride ride, BlockPos pos) {
        return at(pos) == ride;
    }

    /** The ride the Ride Designer at {@code pos} works on. */
    public @Nullable Ride designedAt(BlockPos pos) {
        for (Ride ride : rides.values()) {
            if (pos.equals(ride.works().designer())) {
                return ride;
            }
        }
        return null;
    }

    /** The blocks of track {@code nodes} would need. */
    public static Set<BlockPos> piecesOf(List<TrackNode> nodes, boolean closed) {
        return at(TrackCells.of(TrackShape.of(nodes, closed), nodes));
    }

    public static Set<BlockPos> at(Collection<Cell> cells) {
        Set<BlockPos> out = new java.util.LinkedHashSet<>();
        for (Cell cell : cells) {
            out.add(Ride.pos(cell));
        }
        return out;
    }

    public Ride add(@Nullable UUID owner, List<TrackNode> nodes, boolean closed, boolean show) {
        Ride ride = new Ride(nextId++, owner, nodes, closed, show);
        rides.put(ride.id(), ride);
        index(ride);
        setDirty();
        return ride;
    }

    /** A new flat ride. Nothing of it stands yet: every block of its frame is missing, and still to be built. */
    public Ride add(@Nullable UUID owner, Flat flat, boolean show) {
        Ride ride = new Ride(nextId++, owner, List.of(), false, show);
        ride.setLivery(Livery.of(Flat.FAMILY));
        rides.put(ride.id(), ride);
        ride.setWorks(ride.works().withDesigner(Ride.pos(flat.base())));
        setFlat(ride, flat);
        return ride;
    }

    /** Gives a flat ride another size. What stands stays where the new frame has a block too; the rest is missing. */
    public void setFlat(Ride ride, Flat flat) {
        Set<BlockPos> before = Set.copyOf(supports(ride));
        unindex(ride);
        ride.setFlat(flat);
        ride.setWorks(ride.works().withSupports(flat.supports()).withBuilding(true, ride.works().free()));
        index(ride);
        prune(ride);
        for (BlockPos pos : supports(ride)) {
            if (!before.contains(pos)) {
                ride.broken().add(pos);
            }
        }
        setDirty();
    }

    public void remove(Ride ride) {
        unindex(ride);
        rides.remove(ride.id());
        setDirty();
    }

    /** Gives a ride other nodes. What is broken stays broken where the new track still runs. */
    public void setTrack(Ride ride, List<TrackNode> nodes, boolean closed) {
        unindex(ride);
        ride.setTrack(nodes, closed);
        index(ride);
        prune(ride);
        setDirty();
    }

    /** Changes a ride's plan, supports or the way it is built. */
    public void setWorks(Ride ride, Works works) {
        boolean moved = !works.supports().equals(ride.works().supports());
        if (moved) {
            unindex(ride);
        }
        ride.setWorks(works);
        if (moved) {
            index(ride);
            prune(ride);
        }
        setDirty();
    }

    public void setBroken(Ride ride, BlockPos pos, boolean broken) {
        if (broken ? belongs(ride, pos) && ride.broken().add(pos.immutable()) : ride.broken().remove(pos)) {
            if (!broken) {
                ride.owed().remove(pos);
            }
            setDirty();
        }
    }

    /** Drops the missing blocks that are not the ride's any more. */
    private void prune(Ride ride) {
        ride.broken().removeIf(pos -> !belongs(ride, pos));
        ride.owed().retainAll(ride.broken());
    }

    /**
     * Somebody broke the block at {@code pos}. In a free build it takes material from now on, or breaking it again and
     * again would give material away.
     */
    public void breakOff(Ride ride, BlockPos pos) {
        boolean stood = !ride.broken().contains(pos);
        setBroken(ride, pos, true);
        if (stood && ride.works().building() && ride.works().free() && ride.broken().contains(pos)) {
            ride.owed().add(pos.immutable());
        }
    }

    /** A build starts: what is missing now is part of it, whoever broke it. */
    public void clearOwed(Ride ride) {
        ride.owed().clear();
        setDirty();
    }

    public void setName(Ride ride, String name) {
        ride.setName(name);
        setDirty();
    }

    public void setOpen(Ride ride, boolean open) {
        ride.setOpen(open);
        setDirty();
    }

    public void setCars(Ride ride, int cars) {
        ride.setCars(cars);
        setDirty();
    }

    public void setLivery(Ride ride, Livery livery) {
        ride.setLivery(livery);
        setDirty();
    }

    public void setTrains(Ride ride, int trains) {
        ride.setTrains(trains);
        setDirty();
    }

    public void setAway(Ride ride, int away) {
        ride.setAway(away);
        setDirty();
    }

    public void setDispatch(Ride ride, Dispatch dispatch) {
        ride.setDispatch(dispatch);
        setDirty();
    }

    public void setPark(Ride ride, Park park) {
        ride.setPark(park);
        setDirty();
    }

    public void setMusic(Ride ride, Music music) {
        ride.setMusic(music);
        setDirty();
    }

    /**
     * Takes {@code player} off every ride they own or operate; the rides stay, and anybody may change one without an
     * owner. How many there were.
     */
    public int erase(UUID player) {
        int changed = 0;
        for (Ride ride : rides.values()) {
            boolean operates = ride.park().operators().contains(player);
            if (operates) {
                ride.setPark(ride.park().withOperator(player, false));
            }
            if (player.equals(ride.owner())) {
                ride.setOwner(null);
                ride.setName("");
                ride.setPark(ride.park().withoutTakings());
                changed++;
            } else if (operates) {
                changed++;
            }
        }
        if (changed > 0) {
            setDirty();
        }
        return changed;
    }

    public List<Ride> ownedBy(UUID player) {
        List<Ride> out = new ArrayList<>();
        for (Ride ride : rides.values()) {
            if (player.equals(ride.owner())) {
                out.add(ride);
            }
        }
        return out;
    }

    public List<Ride> operatedBy(UUID player) {
        return rides.values().stream().filter(ride -> ride.park().operators().contains(player)).toList();
    }

    private void index(Ride ride) {
        TrackPath path = TrackShape.of(ride.nodes(), ride.closed());
        Set<BlockPos> track = at(TrackCells.of(path, ride.nodes()));
        if (path != null && !path.movers().isEmpty()) {
            swept.put(ride.id(), at(TrackCells.swept(path)));
        }
        if (ride.flat() != null) {
            swept.put(ride.id(), at(ride.flat().swept()));
        }
        pieces.put(ride.id(), track);
        for (BlockPos pos : track) {
            blocks.putIfAbsent(pos, ride.id());
        }
        for (TrackNode node : ride.nodes()) {
            blocks.put(Ride.at(node), ride.id());
        }
        Set<BlockPos> under = new java.util.LinkedHashSet<>();
        for (Support support : ride.works().supports()) {
            for (Cell cell : support.cells()) {
                BlockPos pos = Ride.pos(cell);
                if (blocks.putIfAbsent(pos, ride.id()) == null) {
                    under.add(pos);
                }
            }
        }
        posts.put(ride.id(), under);
    }

    private void unindex(Ride ride) {
        Set<BlockPos> own = new HashSet<>(pieces.getOrDefault(ride.id(), Set.of()));
        own.addAll(posts.getOrDefault(ride.id(), Set.of()));
        for (TrackNode node : ride.nodes()) {
            own.add(Ride.at(node));
        }
        for (BlockPos pos : own) {
            blocks.remove(pos, ride.id());
        }
        pieces.remove(ride.id());
        posts.remove(ride.id());
        swept.remove(ride.id());
    }
}
