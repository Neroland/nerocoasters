package za.co.neroland.nerocoasters.network;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.function.BiConsumer;
import java.util.function.Consumer;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;

import za.co.neroland.nerocoasters.NeroCoastersCommon;
import za.co.neroland.nerocoasters.menu.DeskMenu;
import za.co.neroland.nerocoasters.menu.DesignerMenu;
import za.co.neroland.nerocoasters.platform.Services;

/**
 * NeroCoasters' own payload channel, {@code nerocoasters:main} (the Forge channel name; NeoForge and Fabric register
 * each payload type as {@code nerocoasters:<name>}). Every payload is declared in {@link #init()} (common init step 6),
 * before any loader builds its channel; Core's network is never used.
 */
public final class CoasterNetwork {

    public record Clientbound<T extends CustomPacketPayload>(CustomPacketPayload.Type<T> type,
            StreamCodec<? super FriendlyByteBuf, T> codec, Consumer<T> handler) { }

    public record Serverbound<T extends CustomPacketPayload>(CustomPacketPayload.Type<T> type,
            StreamCodec<? super FriendlyByteBuf, T> codec, BiConsumer<T, ServerPlayer> handler) { }

    public static final String CHANNEL = "main";
    public static final String PROTOCOL_VERSION = "8";
    private static final List<Clientbound<?>> CLIENTBOUND = new ArrayList<>();
    private static final List<Serverbound<?>> SERVERBOUND = new ArrayList<>();
    private static final AtomicBoolean DECLARED = new AtomicBoolean();

    private CoasterNetwork() {
    }

    private static <T extends CustomPacketPayload> void clientbound(CustomPacketPayload.Type<T> type,
            StreamCodec<? super FriendlyByteBuf, T> codec, Consumer<T> handler) {
        CLIENTBOUND.add(new Clientbound<>(type, codec, handler));
    }

    private static <T extends CustomPacketPayload> void serverbound(CustomPacketPayload.Type<T> type,
            StreamCodec<? super FriendlyByteBuf, T> codec, BiConsumer<T, ServerPlayer> handler) {
        SERVERBOUND.add(new Serverbound<>(type, codec, handler));
    }

    public static List<Clientbound<?>> clientbound() {
        return Collections.unmodifiableList(CLIENTBOUND);
    }

    public static List<Serverbound<?>> serverbound() {
        return Collections.unmodifiableList(SERVERBOUND);
    }

    public static boolean hasPayloads() {
        return !CLIENTBOUND.isEmpty() || !SERVERBOUND.isEmpty();
    }

    /** Declares every payload once. Common init step 6. */
    public static void init() {
        if (!DECLARED.compareAndSet(false, true)) {
            return;
        }
        clientbound(RidePayloads.RideSync.TYPE, RidePayloads.RideSync.STREAM_CODEC, p -> ClientSink.Holder.get().ride(p));
        clientbound(RidePayloads.RideChange.TYPE, RidePayloads.RideChange.STREAM_CODEC,
                p -> ClientSink.Holder.get().change(p));
        clientbound(RidePayloads.TrafficSync.TYPE, RidePayloads.TrafficSync.STREAM_CODEC,
                p -> ClientSink.Holder.get().traffic(p));
        clientbound(RidePayloads.RideForget.TYPE, RidePayloads.RideForget.STREAM_CODEC,
                p -> ClientSink.Holder.get().forget(p));
        clientbound(RidePayloads.FlatSync.TYPE, RidePayloads.FlatSync.STREAM_CODEC, p -> ClientSink.Holder.get().flat(p));
        clientbound(RidePayloads.PlanSync.TYPE, RidePayloads.PlanSync.STREAM_CODEC, p -> ClientSink.Holder.get().plan(p));
        clientbound(RidePayloads.PlanTest.TYPE, RidePayloads.PlanTest.STREAM_CODEC, p -> ClientSink.Holder.get().test(p));
        clientbound(RidePayloads.CartSync.TYPE, RidePayloads.CartSync.STREAM_CODEC, p -> ClientSink.Holder.get().cart(p));
        clientbound(RidePayloads.RideFinished.TYPE, RidePayloads.RideFinished.STREAM_CODEC,
                p -> ClientSink.Holder.get().finished(p));
        serverbound(RidePayloads.Arms.TYPE, RidePayloads.Arms.STREAM_CODEC, RiderIntents::arms);
        clientbound(RidePayloads.PlanText.TYPE, RidePayloads.PlanText.STREAM_CODEC, p -> ClientSink.Holder.get().code(p));
        clientbound(RidePayloads.DeskInfo.TYPE, RidePayloads.DeskInfo.STREAM_CODEC, p -> ClientSink.Holder.get().desk(p));
        serverbound(RidePayloads.PlanCode.TYPE, RidePayloads.PlanCode.STREAM_CODEC, DesignerMenu::pasted);
        clientbound(RidePayloads.GuideSync.TYPE, RidePayloads.GuideSync.STREAM_CODEC, p -> ClientSink.Holder.get().guide(p));
        clientbound(RidePayloads.RideMusic.TYPE, RidePayloads.RideMusic.STREAM_CODEC, p -> ClientSink.Holder.get().music(p));
        clientbound(RidePayloads.SpeakerSong.TYPE, RidePayloads.SpeakerSong.STREAM_CODEC,
                p -> ClientSink.Holder.get().speaker(p));
        serverbound(RidePayloads.RideName.TYPE, RidePayloads.RideName.STREAM_CODEC, DeskMenu::named);
    }

    /** Client only: sends to the server. Nothing is sent when the server has no matching channel. Never throws. */
    public static void sendToServer(CustomPacketPayload payload) {
        try {
            Services.NETWORK.sendToServer(payload);
        } catch (RuntimeException e) {
            NeroCoastersCommon.LOGGER.debug("[NeroCoasters] payload not sent");
        }
    }

    /** Sends to one player; false when the client has no NeroCoasters channel. Never throws. */
    public static boolean send(ServerPlayer player, CustomPacketPayload payload) {
        try {
            return Services.NETWORK.sendToPlayer(player, payload);
        } catch (RuntimeException e) {
            return false;
        }
    }
}
