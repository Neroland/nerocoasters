package za.co.neroland.nerocoasters.link;

import java.util.List;
import java.util.UUID;

import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;

import za.co.neroland.nerocoasters.config.NeroCoastersConfig;
import za.co.neroland.nerocoasters.park.RideView;
import za.co.neroland.nerocoasters.park.ServerRides;
import za.co.neroland.nerocoasters.ride.Ride;
import za.co.neroland.nerocoasters.ride.RideStore;
import za.co.neroland.nerocoasters.server.TrackWork;

/** The rides of the running server. Server thread only. */
final class ServerRideLinkSource implements RideLinkSource {

    @Override
    public boolean enabled() {
        return NeroCoastersConfig.linkModuleEnabled();
    }

    @Override
    public List<RideView> rides() {
        return ServerRides.views(ServerRides.server());
    }

    @Override
    public boolean online(UUID player) {
        MinecraftServer server = ServerRides.server();
        return server != null && server.getPlayerList().getPlayer(player) != null;
    }

    @Override
    public boolean setOpen(UUID player, RideView view, boolean open) {
        MinecraftServer server = ServerRides.server();
        ServerPlayer online = server == null ? null : server.getPlayerList().getPlayer(player);
        ServerLevel level = ServerRides.level(server, view.dimension());
        Ride ride = level == null ? null : RideStore.get(level).ride(view.id());
        if (online == null || ride == null || !TrackWork.mayRun(online, ride)) {
            return false;
        }
        TrackWork.setOpen(level, ride, open);
        return true;
    }
}
