package za.co.neroland.nerocoasters.platform;

import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;

/** Loader seam for NeroCoasters' own payloads ({@code nerocoasters:main}). One implementation per loader. */
public interface NetworkPlatform {

    /** Sends to one player; false when that client has no NeroCoasters channel (nothing is sent). */
    boolean sendToPlayer(ServerPlayer player, CustomPacketPayload payload);

    /** Client only: sends to the server; nothing is sent when the server has no NeroCoasters channel. */
    void sendToServer(CustomPacketPayload payload);
}
