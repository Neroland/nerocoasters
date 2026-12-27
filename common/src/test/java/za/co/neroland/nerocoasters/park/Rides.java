package za.co.neroland.nerocoasters.park;

import java.util.List;
import java.util.UUID;

import za.co.neroland.nerocoasters.flat.FlatKind;
import za.co.neroland.nerocoasters.physics.Rating;
import za.co.neroland.nerocoasters.ride.Dispatch;
import za.co.neroland.nerocoasters.ride.Family;
import za.co.neroland.nerocoasters.ride.RideStatus;
import za.co.neroland.nerocoasters.track.Cell;

/** Made-up rides: one of the owner with an operator, one flat ride of somebody else, one of the gallery. */
public final class Rides {

    public static final UUID OWNER = new UUID(11, 1);
    public static final UUID OPERATOR = new UUID(11, 2);
    public static final UUID THIRD = new UUID(11, 3);
    public static final UUID STRANGER = new UUID(11, 4);
    public static final String WORLD = "minecraft:overworld";

    private Rides() {
    }

    public static RideView own() {
        return ride(WORLD, 1, OWNER, List.of(OPERATOR), "Red Comet", null, RideStatus.BOARDING, true, new Cell(10, 70, 20));
    }

    public static List<RideView> all() {
        return List.of(own(),
                ride(WORLD, 2, THIRD, List.of(), "Big Wheel", FlatKind.SKY_WHEEL, RideStatus.NO_POWER, true, new Cell(60, 70, 60)),
                ride("minecraft:the_nether", 1, OWNER, List.of(), "", null, null, true, new Cell(0, 70, 0)),
                ride(WORLD, 3, null, List.of(), "", null, RideStatus.CLOSED, false, null));
    }

    public static RideView ride(String world, int id, UUID owner, List<UUID> operators, String name, FlatKind flat,
            RideStatus status, boolean open, Cell at) {
        return new RideView(world, id, owner, operators, name, Family.TIMBER, flat, status, open, new Rating(6.24, 5, 3.5), 12,
                30, Dispatch.TIMER, 2, 4, 7, 42, 504, 900, status == RideStatus.BROKEN ? 3 : 0, false, at);
    }
}
