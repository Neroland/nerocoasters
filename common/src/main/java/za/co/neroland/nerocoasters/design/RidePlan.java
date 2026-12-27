package za.co.neroland.nerocoasters.design;

import java.util.ArrayList;
import java.util.List;

import za.co.neroland.nerocoasters.ride.Livery;
import za.co.neroland.nerocoasters.ride.RideTrack;
import za.co.neroland.nerocoasters.track.TrackNode;

/**
 * A ride as it is being designed. Immutable, so every change is a new plan and an old one can be brought back.
 *
 * @param nodes    in the order a train passes them; their places need not be the middle of a block
 * @param closed   whether the last node joins the first
 * @param parts    what the stretch after each node is; as many as there are nodes
 * @param cars     how many cars its train gets
 * @param supports whether it stands on supports
 * @param livery   what kind of coaster it is, and its paint
 * @param trains   how many trains it gets
 */
public record RidePlan(List<TrackNode> nodes, boolean closed, List<Part> parts, int cars, boolean supports,
        Livery livery, int trains) {

    public static final int FEWEST_CARS = 1;

    public RidePlan {
        nodes = List.copyOf(nodes);
        List<Part> all = new ArrayList<>(parts.subList(0, Math.min(parts.size(), nodes.size())));
        while (all.size() < nodes.size()) {
            all.add(Part.STRAIGHT);
        }
        parts = List.copyOf(all);
        closed = closed && nodes.size() > 2;
        cars = Math.max(FEWEST_CARS, Math.min(livery.family().mostCars(), cars));
        trains = Math.max(1, Math.min(RideTrack.MOST_TRAINS, trains));
    }

    /** A plan with one train. */
    public RidePlan(List<TrackNode> nodes, boolean closed, List<Part> parts, int cars, boolean supports, Livery livery) {
        this(nodes, closed, parts, cars, supports, livery, 1);
    }

    /** A plan of track laid by hand. */
    public static RidePlan of(List<TrackNode> nodes, boolean closed, int cars, Livery livery) {
        return new RidePlan(nodes, closed, List.of(), cars, true, livery);
    }

    public RidePlan withCars(int next) {
        return new RidePlan(nodes, closed, parts, next, supports, livery, trains);
    }

    public RidePlan withSupports(boolean next) {
        return new RidePlan(nodes, closed, parts, cars, next, livery, trains);
    }

    public RidePlan withLivery(Livery next) {
        return new RidePlan(nodes, closed, parts, cars, supports, next, trains);
    }

    public RidePlan withTrains(int next) {
        return new RidePlan(nodes, closed, parts, cars, supports, livery, next);
    }
}
