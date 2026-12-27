package za.co.neroland.nerocoasters.design;

import java.util.List;

import za.co.neroland.nerocoasters.track.Vec;

/** Ready-made rides to start from. Plain Java. */
public final class Presets {

    /** Their lang keys are {@code nerocoasters.preset.<id>}. */
    public static final List<String> IDS = List.of("first_flight", "loop_and_screw", "sky_serpent");

    /** One card of a ride. */
    private record Card(Part part, int size, boolean left) {
    }

    private static final List<Card> FIRST_FLIGHT = List.of(right(Part.TURN, 9), right(Part.LIFT_HILL, 12),
            right(Part.TURN, 9), right(Part.DROP, 9), right(Part.HILL, 5), right(Part.FINISH, 11));

    private static final List<Card> LOOP_AND_SCREW = List.of(right(Part.LIFT_HILL, 27), right(Part.TURN, 10),
            right(Part.DROP, 24), right(Part.LOOP, 18), right(Part.TURN, 17), right(Part.HILL, 9),
            right(Part.CORKSCREW, 8), right(Part.FINISH, 16));

    private static final List<Card> SKY_SERPENT = List.of(right(Part.LIFT_HILL, 50), right(Part.TURN, 10),
            right(Part.DROP, 39), right(Part.HILL, 19), right(Part.COBRA_ROLL, 23), left(Part.ZERO_G_ROLL, 16),
            left(Part.TURN, 20), right(Part.HILL, 13), left(Part.HELIX, 14), right(Part.FINISH, 18));

    private Presets() {
    }

    private static Card right(Part part, int size) {
        return new Card(part, size, false);
    }

    private static Card left(Part part, int size) {
        return new Card(part, size, true);
    }

    /** Ready-made ride number {@code index}, its station starting at {@code at} and running towards {@code yaw}. */
    public static RidePlan of(int index, Vec at, float yaw) {
        return switch (Math.floorMod(index, IDS.size())) {
            case 0 -> built(at, yaw, 14, 3, FIRST_FLIGHT);
            case 1 -> built(at, yaw, 18, 4, LOOP_AND_SCREW);
            default -> built(at, yaw, 24, 6, SKY_SERPENT);
        };
    }

    private static RidePlan built(Vec at, float yaw, int station, int cars, List<Card> cards) {
        RidePlan plan = Elements.station(at, yaw, station, cars);
        for (Card card : cards) {
            RidePlan next = Elements.add(plan, card.part(), card.size(), card.left());
            if (next == null) {
                throw new IllegalStateException("Card does not fit: " + card);
            }
            plan = next;
        }
        return plan;
    }
}
