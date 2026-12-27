package za.co.neroland.nerocoasters.server;

import java.util.ArrayList;
import java.util.IdentityHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;

import org.jetbrains.annotations.Nullable;

import za.co.neroland.nerocoasters.flat.FlatKind;
import za.co.neroland.nerocoasters.ride.Ride;
import za.co.neroland.nerocoasters.ride.RideStore;
import za.co.neroland.nerocoasters.track.Section;
import za.co.neroland.nerocoasters.track.TrackNode;

/**
 * The loaded Power Inlets and which ride each one feeds: the one with the nearest station, or the nearest base of a flat ride. Memory only, server thread.
 *
 * <p>What a ride uses, in energy a tick ({@link RideTrains}): 8 for each train that rolls, or 60 while it is on a lift or
 * a cable, 90 on a booster and 240 on a launch, and 40 for each piece of track that moves. A ride whose inlets hold too
 * little stops, and goes on by itself once they hold 2,000 again. A ride with a launch needs what one whole launch takes
 * before a train leaves, up to 30,000. A flat ride uses what its {@link FlatKind} costs while it turns. A show ride uses nothing.
 */
public final class RidePower {

    /** How far an inlet or a Control Desk may stand from a station node, in blocks. */
    public static final int REACH = 16;
    /** The same for the gates, signs and shows of a park. */
    public static final int PARK_REACH = 32;

    /** A place energy for a ride comes from. */
    public interface Inlet {

        BlockPos inletPos();

        int stored();

        /** Takes up to {@code amount} and answers how much there was. */
        int take(int amount);
    }

    private static final Map<ServerLevel, Set<Inlet>> LOADED = new IdentityHashMap<>();

    private RidePower() {
    }

    public static void add(ServerLevel level, Inlet inlet) {
        LOADED.computeIfAbsent(level, l -> new LinkedHashSet<>()).add(inlet);
    }

    public static void remove(ServerLevel level, Inlet inlet) {
        Set<Inlet> inlets = LOADED.get(level);
        if (inlets != null) {
            inlets.remove(inlet);
        }
    }

    static void clear() {
        LOADED.clear();
    }

    /** The loaded inlets that feed {@code ride}. */
    static List<Inlet> feeding(ServerLevel level, Ride ride) {
        List<Inlet> out = new ArrayList<>();
        for (Inlet inlet : LOADED.getOrDefault(level, Set.of())) {
            if (rideNear(level, inlet.inletPos()) == ride) {
                out.add(inlet);
            }
        }
        return out;
    }

    static long stored(List<Inlet> inlets) {
        long sum = 0;
        for (Inlet inlet : inlets) {
            sum += inlet.stored();
        }
        return sum;
    }

    static void take(List<Inlet> inlets, int amount) {
        int left = amount;
        for (Inlet inlet : inlets) {
            if (left <= 0) {
                return;
            }
            left -= inlet.take(left);
        }
    }

    /** The first block of a ride's station, or the base of a flat ride; null while it has neither. */
    public static @Nullable BlockPos home(Ride ride) {
        if (ride.flat() != null) {
            return Ride.pos(ride.flat().base());
        }
        for (TrackNode node : ride.nodes()) {
            if (node.section() == Section.STATION) {
                return Ride.at(node);
            }
        }
        return null;
    }

    /** The ride with a station node or a base nearest to {@code pos}, no more than {@link #REACH} blocks off; or null. */
    public static @Nullable Ride rideNear(ServerLevel level, BlockPos pos) {
        return rideNear(level, pos, REACH);
    }

    /** The ride with a station node or a base nearest to {@code pos}, no more than {@code reach} blocks off; or null. */
    public static @Nullable Ride rideNear(ServerLevel level, BlockPos pos, int reach) {
        Ride best = null;
        double nearest = reach * reach + 0.01;
        for (Ride ride : RideStore.get(level).rides()) {
            if (ride.flat() != null) {
                double d = Ride.pos(ride.flat().base()).distSqr(pos);
                if (d < nearest) {
                    nearest = d;
                    best = ride;
                }
            }
            for (TrackNode node : ride.nodes()) {
                if (node.section() == Section.STATION) {
                    double d = Ride.at(node).distSqr(pos);
                    if (d < nearest) {
                        nearest = d;
                        best = ride;
                    }
                }
            }
        }
        return best;
    }
}
