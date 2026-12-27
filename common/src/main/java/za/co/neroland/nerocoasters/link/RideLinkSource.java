package za.co.neroland.nerocoasters.link;

import java.util.List;
import java.util.UUID;

import za.co.neroland.nerocoasters.park.RideView;

/** Where the link module reads rides and acts: the running server, or made-up rides in a test. It does no scoping. */
interface RideLinkSource {

    /** Whether the server lets the companion app see and run rides. */
    boolean enabled();

    /** Every ride, whoever owns it. */
    List<RideView> rides();

    boolean online(UUID player);

    /** Opens or closes {@code ride} for {@code player} as the Control Desk does. False when the game refuses. */
    boolean setOpen(UUID player, RideView ride, boolean open);
}
