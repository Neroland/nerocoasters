package za.co.neroland.nerocoasters.design;

import java.util.List;

import za.co.neroland.nerocoasters.ride.Family;
import za.co.neroland.nerocoasters.ride.Livery;
import za.co.neroland.nerocoasters.track.Vec;

/** Ready-made rides to start from. Plain Java. */
public final class Presets {

    /** Their lang keys are {@code nerocoasters.preset.<id>}. */
    public static final List<String> IDS = List.of("first_flight", "loop_and_screw", "sky_serpent", "runaway_lode",
            "timber_ridge", "whirligig", "night_talon", "sky_manta", "razor_line", "star_glider");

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

    private static final List<Card> RUNAWAY_LODE = List.of(right(Part.LIFT_HILL, 24), left(Part.TURN, 10),
            right(Part.DROP, 13), right(Part.TURN, 13), right(Part.HILL, 6), left(Part.TURN, 13),
            right(Part.HILL, 5), left(Part.HELIX, 15), right(Part.TURN, 7), right(Part.FINISH, 14));

    private static final List<Card> TIMBER_RIDGE = List.of(right(Part.LIFT_HILL, 41), left(Part.TURN, 12),
            right(Part.DROP, 36), right(Part.HILL, 17), right(Part.HILL, 13), left(Part.TURN, 18),
            right(Part.HILL, 12), right(Part.HILL, 9), left(Part.TURN, 12), right(Part.HILL, 8),
            right(Part.FINISH, 17));

    private static final List<Card> WHIRLIGIG = List.of(right(Part.LIFT_HILL, 28), right(Part.TURN, 8),
            right(Part.DROP, 17), right(Part.HILL, 8), right(Part.TURN, 15), right(Part.HILL, 7), left(Part.TURN, 8),
            right(Part.HILL, 5), left(Part.HELIX, 10), right(Part.FINISH, 13));

    private static final List<Card> NIGHT_TALON = List.of(right(Part.LIFT_HILL, 40), right(Part.TURN, 13),
            right(Part.DROP, 26), right(Part.LOOP, 24), right(Part.ZERO_G_ROLL, 18), right(Part.TURN, 17),
            right(Part.CORKSCREW, 12), right(Part.HELIX, 13), right(Part.FINISH, 12));

    private static final List<Card> SKY_MANTA = List.of(right(Part.LIFT_HILL, 42), right(Part.TURN, 12),
            right(Part.DIVE_LOOP, 36), right(Part.HILL, 18), right(Part.ZERO_G_ROLL, 18), right(Part.TURN, 22),
            right(Part.CORKSCREW, 10), right(Part.HILL, 10), right(Part.FINISH, 18));

    private static final List<Card> RAZOR_LINE = List.of(right(Part.LIFT_HILL, 47), right(Part.TURN, 12),
            right(Part.DROP, 39), right(Part.HILL, 18), left(Part.OVERBANK, 20), right(Part.ZERO_G_ROLL, 16),
            right(Part.HILL, 13), left(Part.HEARTLINE_ROLL, 36), left(Part.TURN, 12), right(Part.FINISH, 16));

    private static final List<Card> STAR_GLIDER = List.of(right(Part.LIFT_HILL, 76), left(Part.TURN, 14),
            right(Part.DROP, 49), right(Part.TOP_HAT, 37), left(Part.OVERBANK, 34), right(Part.HILL, 18),
            right(Part.LOOP, 30), left(Part.ZERO_G_ROLL, 21), right(Part.HELIX, 18), right(Part.FINISH, 25));

    private Presets() {
    }

    private static Card right(Part part, int size) {
        return new Card(part, size, false);
    }

    private static Card left(Part part, int size) {
        return new Card(part, size, true);
    }

    /** The coaster ready-made ride number {@code index} is. */
    public static Family family(int index) {
        return switch (Math.floorMod(index, IDS.size())) {
            case 3 -> Family.MINE_TRAIN;
            case 4 -> Family.TIMBER;
            case 5 -> Family.SPINNER;
            case 6 -> Family.INVERTED;
            case 7 -> Family.WING;
            case 8 -> Family.SINGLE_RAIL;
            case 9 -> Family.MAG;
            default -> Family.STEEL;
        };
    }

    /**
     * Ready-made ride number {@code index}, its station starting at {@code at} and running towards {@code yaw}. Where
     * riders hang down the station is higher by {@link Elements#lift}.
     */
    public static RidePlan of(int index, Vec at, float yaw) {
        Livery livery = Livery.of(family(index));
        Vec start = at.plus(new Vec(0, Elements.lift(livery.family()), 0));
        return switch (Math.floorMod(index, IDS.size())) {
            case 0 -> built(start, yaw, 14, 3, livery, FIRST_FLIGHT);
            case 1 -> built(start, yaw, 18, 4, livery, LOOP_AND_SCREW);
            case 2 -> built(start, yaw, 24, 6, livery, SKY_SERPENT);
            case 3 -> built(start, yaw, 18, 5, livery, RUNAWAY_LODE);
            case 4 -> built(start, yaw, 20, 5, livery, TIMBER_RIDGE);
            case 5 -> built(start, yaw, 14, 3, livery, WHIRLIGIG);
            case 6 -> built(start, yaw, 20, 5, livery, NIGHT_TALON);
            case 7 -> built(start, yaw, 20, 5, livery, SKY_MANTA);
            case 8 -> built(start, yaw, 20, 6, livery, RAZOR_LINE);
            default -> built(start, yaw, 24, 6, livery, STAR_GLIDER);
        };
    }

    private static RidePlan built(Vec at, float yaw, int station, int cars, Livery livery, List<Card> cards) {
        RidePlan plan = Elements.station(at, yaw, station, cars, livery);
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
