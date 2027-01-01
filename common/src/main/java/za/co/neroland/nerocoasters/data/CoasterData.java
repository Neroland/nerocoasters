package za.co.neroland.nerocoasters.data;

import java.util.List;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicBoolean;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;

import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;

import org.jetbrains.annotations.Nullable;

import za.co.neroland.nerolandcore.data.PlayerDataErasure;
import za.co.neroland.nerolandcore.data.PlayerDataExport;

import za.co.neroland.nerocoasters.NeroCoastersCommon;
import za.co.neroland.nerocoasters.entity.CarEntity;
import za.co.neroland.nerocoasters.park.RideIntegrations;
import za.co.neroland.nerocoasters.ride.Ride;
import za.co.neroland.nerocoasters.ride.RideStore;
import za.co.neroland.nerocoasters.server.PhotoBook;
import za.co.neroland.nerocoasters.server.Tickets;
import za.co.neroland.nerocoasters.server.TrackWork;
import za.co.neroland.nerocoasters.track.TrackNode;

/**
 * NeroCoasters' player data, on Neroland Core's erasure and export (common init step 4). The mod keeps two things about
 * a player: which rides they own and which they operate. Erasing them leaves the rides standing without them, and
 * refreshes the recovery copy of every store it changed. Until the server stops or the player leaves it also remembers
 * their ticket and their photos, which go too. Who rode a ride is never kept. Nothing here logs a player.
 */
public final class CoasterData {

    private static final AtomicBoolean REGISTERED = new AtomicBoolean();

    private static @Nullable RideStore detached;

    private CoasterData() {
    }

    /** Registers the eraser and the exporter once. */
    public static void init() {
        if (REGISTERED.compareAndSet(false, true)) {
            PlayerDataErasure.register(CoasterData::erase);
            PlayerDataExport.register(NeroCoastersCommon.MOD_ID, CoasterData::export);
        }
    }

    static void erase(MinecraftServer server, UUID player) {
        if (player == null) {
            return;
        }
        TrackWork.forget(player);
        Tickets.forget(player);
        PhotoBook.forget(player);
        RideIntegrations.forget(player);
        if (detached != null) {
            detached.erase(player);
        }
        if (server == null) {
            return;
        }
        ServerPlayer online = server.getPlayerList().getPlayer(player);
        if (online != null && online.getVehicle() instanceof CarEntity car) {
            car.setArms(online, false);
        }
        for (ServerLevel level : server.getAllLevels()) {
            RideStore store = RideStore.get(level);
            if (store.erase(player) > 0) {
                store.backupNow(level);
            }
        }
    }

    /** Has the eraser also work on {@code store}, which belongs to no world; null ends that. */
    static void useDetachedForTest(@Nullable RideStore store) {
        detached = store;
    }

    /** The rides {@code player} owns, or null when there are none. */
    public static JsonElement export(MinecraftServer server, UUID player) {
        if (server == null || player == null) {
            return null;
        }
        JsonArray rides = new JsonArray();
        for (ServerLevel level : server.getAllLevels()) {
            for (Ride ride : RideStore.get(level).ownedBy(player)) {
                JsonObject row = new JsonObject();
                row.addProperty("dimension", level.dimension().identifier().toString());
                row.addProperty("ride", ride.id());
                row.addProperty("name", ride.name());
                if (ride.flat() != null) {
                    row.addProperty("flat_ride", ride.flat().kind().id());
                    row.addProperty("base", Ride.pos(ride.flat().base()).toShortString());
                }
                row.addProperty("music", ride.music().choice());
                row.addProperty("song_notes", ride.music().song().size());
                row.addProperty("track_nodes", ride.nodes().size());
                List<TrackNode> nodes = ride.nodes().isEmpty() && ride.works().plan() != null
                        ? ride.works().plan().nodes() : ride.nodes();
                if (!nodes.isEmpty()) {
                    row.addProperty("first_node", Ride.at(nodes.get(0)).toShortString());
                }
                row.addProperty("photo_price", ride.park().photoPrice());
                row.addProperty("takings", ride.park().takings());
                ride.park().company().ifPresent(account -> row.addProperty("paid_to_company", account.toString()));
                rides.add(row);
            }
        }
        JsonArray operated = new JsonArray();
        for (ServerLevel level : server.getAllLevels()) {
            for (Ride ride : RideStore.get(level).operatedBy(player)) {
                JsonObject row = new JsonObject();
                row.addProperty("dimension", level.dimension().identifier().toString());
                row.addProperty("ride", ride.id());
                operated.add(row);
            }
        }
        if (rides.isEmpty() && operated.isEmpty()) {
            return null;
        }
        JsonObject out = new JsonObject();
        out.add("rides_you_own", rides);
        out.add("rides_you_operate", operated);
        return out;
    }
}
