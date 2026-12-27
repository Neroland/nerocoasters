package za.co.neroland.nerocoasters.server;

import java.util.List;

import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

import za.co.neroland.nerocoasters.entity.CarEntity;
import za.co.neroland.nerocoasters.ride.Guide;
import za.co.neroland.nerocoasters.ride.TrainState;

/** What moves on a ride while somebody is near: the trains of a coaster, or the cabins of a flat ride. Memory only. */
interface Runner {

    /**
     * One game tick.
     *
     * @param hold whether everything stays where it is
     * @param fit  whether a train gets round at all
     */
    void tick(List<RidePower.Inlet> inlets, boolean hold, boolean fit);

    boolean powered();

    /** What the ride as a whole is doing. */
    TrainState state();

    /** The speed of what goes fastest, in blocks a second. */
    double speed();

    /** The players in it; mobs do not count. */
    int riders();

    /** Whether a player sits in something that cannot be left now. */
    boolean busy();

    /** Whether it could leave now. */
    boolean ready();

    /** Sends everything out that can leave now; false when there is nothing. */
    boolean send();

    /** Whether it has to start all over. */
    boolean over();

    /** Where on its way {@code car} is left: what its places take for {@code s}. */
    double exit(CarEntity car);

    /** Whether guests can get into {@code car} or out of it now. */
    boolean boarding(CarEntity car);

    /** The cars of train {@code number} that are in the world; a flat ride has one train. */
    List<CarEntity> cars(int number);

    /** Every car that is in the world. */
    List<CarEntity> cars();

    /** What the riders of {@code car}, which stands in a station, wait for. */
    Guide leaves(CarEntity car, boolean runs);

    /** About how many seconds until a guest can leave with it. */
    double seconds();

    /** Takes every car out of the world. */
    void clear();

    /** Whether the viewers have to be told at once, asked once. */
    boolean takeChanged();

    boolean moving();

    /** What the viewers are told. */
    CustomPacketPayload sync();
}
