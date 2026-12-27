package za.co.neroland.nerocoasters.server;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;

import org.jetbrains.annotations.Nullable;

import za.co.neroland.nerocoasters.entity.CarEntity;
import za.co.neroland.nerocoasters.network.CoasterNetwork;
import za.co.neroland.nerocoasters.network.RidePayloads;
import za.co.neroland.nerocoasters.ride.Guide;
import za.co.neroland.nerocoasters.ride.Ride;
import za.co.neroland.nerocoasters.ride.RideStatus;
import za.co.neroland.nerocoasters.ride.RideStore;
import za.co.neroland.nerocoasters.track.Vec;

/**
 * Getting on. A click on a car, or on the track of a station, finds a free seat or says why there is none, and whoever
 * stands at a station is told what they can do there. Server thread only, memory only; it logs nothing.
 */
public final class Boarding {

    private static final int LOOK_EVERY = 10;
    /** The client forgets what it was told after a while, so it is told again. */
    private static final int TELL_EVERY = 40;
    /** How close to the track of a station, or to the edge of a flat ride, somebody is at it. */
    private static final double AT_STATION = 8;
    /** How far from its middle a block of track has the track at most. */
    private static final double IN_BLOCK = 1.5;

    /** What each player at a station was told last. */
    private static final Map<UUID, Guide> TOLD = new HashMap<>();

    private Boarding() {
    }

    /** {@code guest} clicked {@code car}, for themselves or for the animals they lead. */
    public static void click(ServerPlayer guest, CarEntity car) {
        ServerLevel level = guest.level();
        RideRun run = RideServer.run(level, car.ride());
        if (run == null || car.free() > 0 && !car.locked() && MobRiders.lead(guest, car)) {
            return;
        }
        board(guest, run, car);
    }

    /** {@code guest} clicked the track at {@code pos}. False when no station is there. */
    public static boolean click(ServerLevel level, BlockPos pos, ServerPlayer guest) {
        Ride ride = RideStore.get(level).at(pos);
        RideRun run = RideServer.run(level, ride);
        if (run == null || guest.isSecondaryUseActive() || guest.isPassenger()
                || Double.isNaN(run.station(new Vec(pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5), IN_BLOCK))) {
            return false;
        }
        board(guest, run, null);
        return true;
    }

    /** The same for a node, which whoever builds the ride clicks for its settings. */
    public static boolean guestClick(ServerLevel level, BlockPos pos, ServerPlayer guest) {
        Ride ride = RideStore.get(level).at(pos);
        return ride != null && !TrackWork.mayEdit(guest, ride) && click(level, pos, guest);
    }

    /** Seats {@code guest} in {@code clicked} or in the nearest car with a free seat, or tells them why not. */
    private static void board(ServerPlayer guest, RideRun run, @Nullable CarEntity clicked) {
        Ride ride = run.ride();
        CarEntity car = clicked != null && !clicked.locked() && clicked.free() > 0 ? clicked : nearest(guest, run);
        if (!ride.open() && !guest.hasInfiniteMaterials() && !TrackWork.mayRun(guest, ride)) {
            Tickets.say(guest, "closed");
        } else if (car != null) {
            if (Tickets.admit(guest, ride)) {
                guest.startRiding(car);
            }
        } else {
            Guide why = standing(guest, run);
            guest.sendOverlayMessage(switch (why.state()) {
                case FULL -> Component.translatable("nerocoasters.guide.full");
                case BACK -> Component.translatable("nerocoasters.guide.back", why.seconds());
                default -> Component.translatable(Guide.key(run.status(), ride.flat() != null));
            });
        }
    }

    private static @Nullable CarEntity nearest(ServerPlayer guest, RideRun run) {
        CarEntity best = null;
        for (CarEntity car : run.cars()) {
            if (run.boarding(car) && !car.locked() && car.free() > 0
                    && (best == null || guest.distanceToSqr(car) < guest.distanceToSqr(best))) {
                best = car;
            }
        }
        return best;
    }

    // ---- what somebody at a station is told -------------------------------------------------------------------

    static void tick(MinecraftServer server) {
        int now = server.getTickCount();
        if (now % LOOK_EVERY != 0) {
            return;
        }
        List<ServerPlayer> players = server.getPlayerList().getPlayers();
        TOLD.keySet().removeIf(id -> server.getPlayerList().getPlayer(id) == null);
        for (ServerPlayer player : players) {
            Guide guide = guide(player);
            Guide told = TOLD.getOrDefault(player.getUUID(), Guide.NONE);
            if (guide.state() == Guide.State.NONE) {
                TOLD.remove(player.getUUID());
            } else {
                TOLD.put(player.getUUID(), guide);
            }
            if (!guide.equals(told) || guide.state() != Guide.State.NONE && now % TELL_EVERY == 0) {
                CoasterNetwork.send(player, new RidePayloads.GuideSync(guide));
            }
        }
    }

    /** What {@code player} needs to know where they are now. */
    public static Guide guide(ServerPlayer player) {
        ServerLevel level = player.level();
        if (player.getVehicle() instanceof CarEntity car) {
            RideRun run = RideServer.run(level, car.ride());
            return run == null ? Guide.NONE : sitting(player, run, car);
        }
        if (player.isPassenger() || player.isSpectator()) {
            return Guide.NONE;
        }
        Vec at = new Vec(player.getX(), player.getY() + 1, player.getZ());
        RideRun nearest = null;
        double best = Double.MAX_VALUE;
        for (RideRun run : RideServer.runs(level)) {
            double away = run.atStation(at, AT_STATION);
            if (away < best) {
                best = away;
                nearest = run;
            }
        }
        return nearest == null ? Guide.NONE : standing(player, nearest);
    }

    private static Guide sitting(ServerPlayer player, RideRun run, CarEntity car) {
        if (!run.boarding(car)) {
            return Guide.NONE;
        }
        Guide trouble = trouble(player, run, true);
        return trouble != null ? trouble : run.leaves(car, TrackWork.mayRun(player, run.ride()));
    }

    private static Guide standing(ServerPlayer player, RideRun run) {
        Guide trouble = trouble(player, run, false);
        if (trouble != null) {
            return trouble;
        }
        boolean runs = TrackWork.mayRun(player, run.ride());
        if (nearest(player, run) != null) {
            int price = Tickets.covered(player, run.ride()) ? 0 : Tickets.price(player, run.ride());
            return new Guide(Guide.State.GET_ON, price, 0, RideStatus.BOARDING, false,
                    run.ride().flat() != null, runs);
        }
        boolean in = run.cars().stream().anyMatch(run::boarding);
        return new Guide(in ? Guide.State.FULL : Guide.State.BACK, 0, in ? 0 : run.secondsAway(), RideStatus.RUNNING,
                false, run.ride().flat() != null, runs);
    }

    /** Why the ride takes nobody anywhere now; null when it does. */
    private static @Nullable Guide trouble(ServerPlayer player, RideRun run, boolean seated) {
        RideStatus status = run.signStatus();
        return switch (status) {
            case BOARDING, RUNNING -> null;
            // Too short a time to be worth a word, or not a ride yet.
            case PLANNING, NO_CIRCUIT, NO_STATION -> Guide.NONE;
            default -> new Guide(Guide.State.TROUBLE, 0, 0, status, seated, run.ride().flat() != null,
                    TrackWork.mayRun(player, run.ride()));
        };
    }

    static void clear() {
        TOLD.clear();
    }
}
