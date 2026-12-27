package za.co.neroland.nerocoasters.command;

import java.util.List;

import za.co.neroland.nerocoasters.ride.Family;
import za.co.neroland.nerocoasters.track.Section;
import za.co.neroland.nerocoasters.track.TrackNode;
import za.co.neroland.nerocoasters.track.Vec;

/**
 * A small ride of every family side by side, for the gallery and the demo world: a station, a lift, a drop and a hill
 * on a narrow circuit. Pure, so a test can ride them.
 */
public final class FamilyRow {

    /** How many cars each train has. */
    public static final int CARS = 2;
    /** Each ride keeps to a lane this wide along x. */
    public static final int LANE = 12;
    /** How far a lane runs along z. */
    public static final int LONG = 32;

    /** How high the lowest track of a family runs over its floor; a car that hangs needs room for its riders' feet. */
    private static final int LOW = 1;
    private static final int LOW_HANGING = 5;

    private FamilyRow() {
    }

    /** The ride of {@code family}, for a row whose first lane starts at the block {@code x}, {@code y}, {@code z}. */
    public static List<TrackNode> ride(Family family, int x, int y, int z) {
        Vec from = new Vec(x + family.ordinal() * LANE + 5.5, y + (family.hangs() ? LOW_HANGING : LOW) + 0.5, z + 2.5);
        return List.of(
                node(from, -3, 0, 24, Section.STATION),
                node(from, -3, 0, 15, Section.TRACK),
                node(from, -3, 1, 12, Section.LIFT),
                node(from, -3, 5, 5, Section.TRACK),
                node(from, 0, 6, 0, Section.TRACK),
                node(from, 3, 5, 4, Section.TRACK),
                node(from, 3, 1, 12, Section.TRACK),
                node(from, 3, 2, 18, Section.TRACK),
                node(from, 3, 0, 24, Section.BRAKE),
                node(from, 0, 0, 27, Section.TRACK));
    }

    /** Whether {@code nodes} are the small ride of {@code family}, wherever it stands. */
    static boolean holds(Family family, List<TrackNode> nodes) {
        Vec first = ride(family, 0, 0, 0).get(0).pos();
        Vec at = nodes.get(0).pos();
        return nodes.equals(ride(family, (int) Math.round(at.x() - first.x()), (int) Math.round(at.y() - first.y()),
                (int) Math.round(at.z() - first.z())));
    }

    private static TrackNode node(Vec from, int x, int y, int z, Section section) {
        return TrackNode.free(new Vec(from.x() + x, from.y() + y, from.z() + z), section);
    }
}
