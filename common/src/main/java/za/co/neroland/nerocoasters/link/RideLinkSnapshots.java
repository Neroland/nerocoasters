package za.co.neroland.nerocoasters.link;

import java.util.List;
import java.util.Map;
import java.util.UUID;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;

import za.co.neroland.nerolandcore.link.LinkSnapshotProvider;

import za.co.neroland.nerocoasters.park.RideHandles;
import za.co.neroland.nerocoasters.park.RideView;
import za.co.neroland.nerocoasters.physics.Rating;

/** The section {@code rides}: those the player owns or operates, by handle, without a place, a world or a player. */
final class RideLinkSnapshots implements LinkSnapshotProvider {

    private final RideLinkSource source;

    RideLinkSnapshots(RideLinkSource source) {
        this.source = source;
    }

    @Override
    public String moduleId() {
        return RideLinkModule.MODULE_ID;
    }

    @Override
    public int schemaVersion() {
        return RideLinkModule.SCHEMA_VERSION;
    }

    @Override
    public List<String> sections() {
        return RideLinkModule.SECTIONS;
    }

    @Override
    public JsonObject snapshot(UUID player, String section, Map<String, String> params) {
        JsonObject out = new JsonObject();
        if (player == null || !RideLinkModule.SECTION_RIDES.equals(section) || !source.enabled()) {
            return out;
        }
        String only = params == null ? null : params.get(RideLinkModule.PARAM_RIDE);
        JsonArray rows = new JsonArray();
        for (RideView ride : source.rides()) {
            if (ride.runBy(player) && (only == null || only.equals(RideHandles.of(ride)))) {
                rows.add(row(player, ride));
            }
        }
        out.add("rides", rows);
        out.addProperty("count", rows.size());
        return out;
    }

    private static JsonObject row(UUID player, RideView ride) {
        JsonObject row = new JsonObject();
        row.addProperty("ride", RideHandles.of(ride));
        row.addProperty("name", ride.name());
        row.addProperty("kind", ride.kind());
        row.addProperty("track", ride.flat() == null);
        row.addProperty("role", ride.ownedBy(player) ? "owner" : "operator");
        row.addProperty("status", ride.status() == null ? "asleep" : ride.status().id());
        row.addProperty("open", ride.open());
        if (!ride.rating().equals(Rating.NONE)) {
            row.addProperty("excitement", tenths(ride.rating().excitement()));
            row.addProperty("intensity", tenths(ride.rating().intensity()));
            row.addProperty("nausea", tenths(ride.rating().nausea()));
        }
        row.addProperty("price", ride.price());
        row.addProperty("wait_seconds", ride.waiting());
        row.addProperty("dispatch", ride.dispatch().id());
        if (ride.flat() == null) {
            row.addProperty("trains", ride.trains());
            row.addProperty("cars", ride.cars());
        }
        row.addProperty("runs", ride.runs());
        row.addProperty("guests", ride.guests());
        if (ride.ownedBy(player)) {
            row.addProperty("takings", ride.takings());
        }
        if (ride.energy() >= 0) {
            row.addProperty("energy", ride.energy());
        }
        row.addProperty("missing_blocks", ride.missing());
        return row;
    }

    private static double tenths(double value) {
        return Math.round(value * 10) / 10.0;
    }
}
