package za.co.neroland.nerocoasters.design;

import java.util.ArrayList;
import java.util.List;

import za.co.neroland.nerocoasters.ride.Family;
import za.co.neroland.nerocoasters.ride.Livery;
import za.co.neroland.nerocoasters.track.Section;
import za.co.neroland.nerocoasters.track.TrackNode;
import za.co.neroland.nerocoasters.track.Vec;

/** Ready-made rides to start from. Plain Java. */
public final class Presets {

    /** Their lang keys are {@code nerocoasters.preset.<id>}. */
    public static final List<String> IDS = List.of("first_flight", "loop_and_screw", "sky_serpent", "runaway_lode",
            "timber_ridge", "whirligig", "night_talon", "sky_manta", "razor_line", "star_glider",
            "rebound", "rush_hour", "trapdoor", "crazy_corners", "night_shift");

    /** One card of a ride. */
    private record Card(Part part, int size, boolean left) {
    }

    /**
     * One node of a ride that is laid out node by node: blocks ahead of the first one, above it and to its right.
     *
     * @param level whether the track passes it level and straight ahead
     */
    private record Spot(int ahead, int up, int right, Section section, int value, boolean level) {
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

    /** A launch up a spur, out of it backwards over a hill, and home with the last car in front. */
    private static final List<Spot> REBOUND = List.of(
            spot(0, 0, 0, Section.STATION), spot(18, 0, 0, Section.LAUNCH, 24), spot(54, 0, 0), level(80, 0, 0),
            spot(116, 32, 0, Section.SPUR), spot(36, 7, 14), spot(2, 20, 27), spot(-34, 4, 34), spot(-62, 10, 18),
            spot(-46, 2, 0, Section.BRAKE), spot(-12, 0, 0));

    /** Two block brakes on the way home, so three trains go round. */
    private static final List<Spot> RUSH_HOUR = List.of(
            spot(0, 0, 0, Section.STATION), spot(20, 0, 0), spot(26, 1, 0, Section.LIFT), spot(74, 32, 0),
            spot(88, 33, 7), spot(92, 32, 20), spot(78, 21, 32), spot(50, 4, 36), spot(20, 18, 36),
            spot(-2, 16, 36, Section.BLOCK), spot(-20, 15, 34), spot(-46, 4, 32), spot(-64, 9, 22),
            spot(-68, 9, 8, Section.BLOCK), spot(-58, 7, -3), spot(-42, 3, -5), spot(-30, 1, -3, Section.BRAKE),
            spot(-8, 0, 0));

    /** A lift, a drop track at the top and a launch out of the bottom. */
    private static final List<Spot> TRAPDOOR = List.of(
            spot(0, 0, 0, Section.STATION), spot(18, 0, 0), spot(24, 1, 0, Section.LIFT), spot(56, 21, 0),
            spot(66, 21, 6), spot(68, 20, 16), spot(60, 15, 27), spot(46, 13, 30, Section.BRAKE),
            spot(38, 13, 30, Section.DROP, 12), spot(20, 13, 30, Section.LAUNCH, 18), spot(0, 1, 30),
            spot(-20, 10, 32), spot(-40, 3, 36), spot(-56, 7, 30), spot(-62, 5, 18), spot(-56, 7, 6),
            spot(-46, 3, -1), spot(-34, 1, -1, Section.BRAKE), spot(-10, 0, 0));

    /** Hairpins high up with a turntable between them. */
    private static final List<Spot> CRAZY_CORNERS = List.of(
            spot(0, 0, 0, Section.STATION), spot(14, 0, 0, Section.LIFT), spot(44, 16, 0), spot(54, 16, 5),
            spot(54, 16, 15), spot(46, 16, 20, Section.BLOCK), spot(40, 16, 20, Section.BRAKE),
            spot(36, 16, 20, Section.TURNTABLE, -90), spot(24, 16, 20), spot(30, 14, 36), spot(36, 12, 42),
            spot(42, 11, 36), spot(48, 10, 31), spot(54, 8, 36), spot(48, 6, 44), spot(30, 2, 48), spot(12, 8, 48),
            spot(-4, 7, 44), spot(-6, 6, 36), spot(3, 6, 30), spot(8, 5, 23), spot(2, 4, 18), spot(-10, 3, 16),
            spot(-21, 2, 9), spot(-17, 1, 1, Section.BRAKE), spot(-7, 0, 0));

    /** A transfer track just before the station. */
    private static final List<Spot> NIGHT_SHIFT = List.of(
            spot(0, 0, 0, Section.STATION), spot(20, 0, 0), spot(26, 1, 0, Section.LIFT), spot(62, 23, 0),
            spot(76, 24, 7), spot(80, 23, 20), spot(66, 14, 32), spot(46, 3, 34), spot(24, 13, 34), spot(4, 3, 34),
            spot(-16, 11, 32), spot(-38, 8, 20, Section.BLOCK), spot(-46, 6, 8), spot(-40, 2, 0, Section.BRAKE),
            spot(-24, 0, 0, Section.TRANSFER), spot(-6, 0, 0));

    private Presets() {
    }

    private static Card right(Part part, int size) {
        return new Card(part, size, false);
    }

    private static Card left(Part part, int size) {
        return new Card(part, size, true);
    }

    private static Spot spot(int ahead, int up, int right) {
        return spot(ahead, up, right, Section.TRACK);
    }

    private static Spot spot(int ahead, int up, int right, Section section) {
        return spot(ahead, up, right, section, 0);
    }

    private static Spot spot(int ahead, int up, int right, Section section, int value) {
        return new Spot(ahead, up, right, section, value, false);
    }

    private static Spot level(int ahead, int up, int right) {
        return new Spot(ahead, up, right, Section.TRACK, 0, true);
    }

    /** The coaster ready-made ride number {@code index} is. */
    public static Family family(int index) {
        return switch (Math.floorMod(index, IDS.size())) {
            case 3, 12 -> Family.MINE_TRAIN;
            case 4, 11 -> Family.TIMBER;
            case 5, 13 -> Family.SPINNER;
            case 6 -> Family.INVERTED;
            case 7 -> Family.WING;
            case 8 -> Family.SINGLE_RAIL;
            case 9, 10 -> Family.MAG;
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
            case 9 -> built(start, yaw, 24, 6, livery, STAR_GLIDER);
            case 10 -> laid(start, yaw, 4, 1, livery, REBOUND);
            case 11 -> laid(start, yaw, 4, 3, livery, RUSH_HOUR);
            case 12 -> laid(start, yaw, 4, 2, livery, TRAPDOOR);
            case 13 -> laid(start, yaw, 2, 3, livery, CRAZY_CORNERS);
            default -> laid(start, yaw, 4, 2, livery, NIGHT_SHIFT);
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

    private static RidePlan laid(Vec at, float yaw, int cars, int trains, Livery livery, List<Spot> spots) {
        Vec ahead = TrackNode.steered(at, yaw, 0, Section.TRACK).direction();
        Vec right = ahead.cross(Vec.UP);
        List<TrackNode> nodes = new ArrayList<>();
        for (Spot spot : spots) {
            Vec pos = at.plus(ahead.times(spot.ahead())).plus(right.times(spot.right())).plus(new Vec(0, spot.up(), 0));
            nodes.add(TrackNode.free(pos, Section.TRACK).withSection(spot.section(), spot.value())
                    .withDirection(spot.level(), yaw, 0));
        }
        return new RidePlan(nodes, true, List.of(), cars, true, livery, trains);
    }
}
