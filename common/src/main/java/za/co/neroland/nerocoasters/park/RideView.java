package za.co.neroland.nerocoasters.park;

import java.util.List;
import java.util.UUID;

import org.jetbrains.annotations.Nullable;

import za.co.neroland.nerocoasters.flat.FlatKind;
import za.co.neroland.nerocoasters.ride.Dispatch;
import za.co.neroland.nerocoasters.ride.Family;
import za.co.neroland.nerocoasters.physics.Rating;
import za.co.neroland.nerocoasters.ride.RideStatus;
import za.co.neroland.nerocoasters.track.Cell;

/**
 * One ride as the map and the companion app see it, read at the moment they ask. The owner and the operators are here
 * only to decide who may see what: neither the map nor the link module ever sends them.
 *
 * @param dimension the id of the world it stands in
 * @param id        its number there
 * @param flat      what it is when it is a ride without a track
 * @param status    what it is doing; null when nobody was in its world since the server started
 * @param open      whether its owner has it open
 * @param rating    {@link Rating#NONE} until a test run
 * @param price     what a ticket costs a guest
 * @param waiting   about how many seconds until a guest can leave
 * @param runs      the trains that left with a rider
 * @param guests    the seats taken on them
 * @param takings   the credits guests paid its owner; only the owner may be told
 * @param energy    what its Power Inlets hold, or -1 when that is not known
 * @param missing   how many of its blocks are missing
 * @param building  whether it is still being built
 * @param at        its station or its base, or null while it has neither
 */
public record RideView(String dimension, int id, @Nullable UUID owner, List<UUID> operators, String name, Family family,
        @Nullable FlatKind flat, @Nullable RideStatus status, boolean open, Rating rating, int price, int waiting,
        Dispatch dispatch, int trains, int cars, long runs, long guests, long takings, long energy, int missing,
        boolean building, @Nullable Cell at) {

    public RideView {
        operators = List.copyOf(operators);
    }

    public boolean ownedBy(UUID player) {
        return player != null && player.equals(owner);
    }

    /** Whether {@code player} owns or operates it. The operators of the server get no more than anybody else here. */
    public boolean runBy(UUID player) {
        return player != null && (ownedBy(player) || operators.contains(player));
    }

    /** What kind of ride it is, as an id. */
    public String kind() {
        return flat != null ? flat.id() : family.id();
    }
}
