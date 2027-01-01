package za.co.neroland.nerocoasters.menu;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import net.minecraft.core.BlockPos;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.phys.Vec3;

import org.jetbrains.annotations.Nullable;

import za.co.neroland.nerolandcore.economy.Business;
import za.co.neroland.nerolandcore.economy.Businesses;

import za.co.neroland.nerocoasters.network.RidePayloads.Person;
import za.co.neroland.nerocoasters.ride.Park;
import za.co.neroland.nerocoasters.ride.Ride;
import za.co.neroland.nerocoasters.server.TrackWork;

/**
 * The operators of a ride and who could become one, for the owner's own view of one open Control Desk. Each player gets
 * a number that lasts as long as the screen; the client never hears an id. Names are looked up for the packet and kept
 * nowhere, and nothing here is logged.
 */
final class DeskPeople {

    /** How many players one open screen can tell apart. */
    static final int MOST = 64;
    /** How far from the desk a player can be added, in blocks. */
    static final double REACH = 16;

    /** The longest company name the desk shows. */
    private static final int MAX_COMPANY = 64;

    private final List<UUID> known = new ArrayList<>();

    /** The number of {@code player}, a new one when they have none; -1 when there are no more. */
    int number(UUID player) {
        int at = known.indexOf(player);
        if (at < 0 && known.size() < MOST) {
            at = known.size();
            known.add(player);
        }
        return at;
    }

    /** Without an owner everybody may change the ride, so there is nobody to name. */
    private static boolean owns(ServerPlayer viewer, Ride ride) {
        return ride.owner() != null && TrackWork.mayEdit(viewer, ride);
    }

    List<Person> operators(ServerPlayer viewer, Ride ride) {
        List<Person> out = new ArrayList<>();
        if (owns(viewer, ride)) {
            MinecraftServer server = viewer.level().getServer();
            for (UUID player : ride.park().operators()) {
                int number = number(player);
                if (number >= 0) {
                    out.add(new Person(number, name(server, player)));
                }
            }
        }
        return out;
    }

    List<Person> near(ServerPlayer viewer, Ride ride, BlockPos desk) {
        List<Person> out = new ArrayList<>();
        if (owns(viewer, ride)) {
            for (ServerPlayer player : viewer.level().getServer().getPlayerList().getPlayers()) {
                int number = addable(viewer, player, ride, desk) ? number(player.getUUID()) : -1;
                if (number >= 0) {
                    out.add(new Person(number, player.getGameProfile().name()));
                }
            }
        }
        return out;
    }

    /** Nobody the viewer could not see standing there. */
    private static boolean addable(ServerPlayer viewer, ServerPlayer player, Ride ride, BlockPos desk) {
        return player.level() == viewer.level() && player.distanceToSqr(Vec3.atCenterOf(desk)) <= REACH * REACH
                && !player.isSpectator() && !player.isInvisible() && !player.getUUID().equals(ride.owner())
                && !ride.park().operators().contains(player.getUUID());
    }

    /**
     * The ride's settings after a button of the lists: the first {@link #MOST} take the player with that number off, the
     * next as many put them on. Null when nothing changes.
     */
    @Nullable Park pressed(ServerPlayer viewer, Ride ride, BlockPos desk, int button) {
        int number = button % MOST;
        if (button < 0 || button >= 2 * MOST || number >= known.size() || !owns(viewer, ride)) {
            return null;
        }
        UUID picked = known.get(number);
        Park park = ride.park();
        if (button < MOST) {
            return park.operators().contains(picked) ? park.withOperator(picked, false) : null;
        }
        ServerPlayer player = viewer.level().getServer().getPlayerList().getPlayer(picked);
        return player == null || park.operators().size() >= Park.MOST_OPERATORS
                || !addable(viewer, player, ride, desk) ? null : park.withOperator(picked, true);
    }

    /** Whether the money of {@code ride} is the viewer's own; not even an operator of the server is asked or told. */
    static boolean paid(ServerPlayer viewer, Ride ride) {
        return viewer.getUUID().equals(ride.owner()) && Businesses.available();
    }

    /** Whether the viewer has a company to choose from. */
    static boolean choice(ServerPlayer viewer, Ride ride) {
        return paid(viewer, ride) && !Businesses.of(viewer.getUUID()).isEmpty();
    }

    /** The company paid for {@code ride}, for its owner's eyes only; empty while they are paid themselves. */
    static String company(ServerPlayer viewer, Ride ride) {
        String name = choice(viewer, ride) ? Businesses.chosen(viewer.getUUID(), ride.park().company().orElse(null))
                .map(Business::name).orElse("") : "";
        return name.length() > MAX_COMPANY ? name.substring(0, MAX_COMPANY) : name;
    }

    /** What the server last knew {@code player} as; a question mark when it does not remember. */
    private static String name(MinecraftServer server, UUID player) {
        ServerPlayer online = server.getPlayerList().getPlayer(player);
        if (online != null) {
            return online.getGameProfile().name();
        }
        try {
            //? if >=1.21.10 {
            return server.services().nameToIdCache().get(player).map(n -> n.name()).orElse("?");
            //?} else {
            /*net.minecraft.server.players.GameProfileCache cache = server.getProfileCache();
            return cache == null ? "?" : cache.get(player).map(p -> p.getName()).orElse("?");
            *///?}
        } catch (RuntimeException e) {
            return "?";
        }
    }
}
