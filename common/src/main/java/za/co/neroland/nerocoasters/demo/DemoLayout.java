package za.co.neroland.nerocoasters.demo;

import java.util.List;

import za.co.neroland.nerocoasters.command.FamilyRow;
import za.co.neroland.nerocoasters.command.FlatRow;
import za.co.neroland.nerocoasters.command.MovingRow;
import za.co.neroland.nerocoasters.flat.Flat;
import za.co.neroland.nerocoasters.flat.FlatKind;
import za.co.neroland.nerocoasters.ride.Family;
import za.co.neroland.nerocoasters.track.Section;
import za.co.neroland.nerocoasters.track.TrackNode;
import za.co.neroland.nerocoasters.track.Vec;

/** The demo world's coasters, from the north-west corner of its plot. Pure, so a test can ride it. */
public final class DemoLayout {

    static final int SIZE_X = 96;
    static final int SIZE_Z = 96;
    /** The big ride's part of the plot starts here; the row of families is north of it. */
    static final int RIDE_Z = 48;
    /** The rides with moving track are south of it. */
    static final int MOVING_Z = SIZE_Z - MovingRow.LONG;
    static final int CARS = 3;

    private DemoLayout() {
    }

    /** The small ride of a family, in a row along the north side. */
    public static List<TrackNode> family(Family family, int x, int y, int z) {
        return FamilyRow.ride(family, x, y + 1, z + 2);
    }

    /** One of the rides with moving track, along the south side. */
    public static List<TrackNode> moving(MovingRow row, int x, int y, int z) {
        return row.ride(x, y + 1, z + MOVING_Z);
    }

    /** The flat rides, side by side in the bend of the big ride. */
    public static List<Flat> flats(int x, int y, int z) {
        return List.of(FlatRow.at(FlatKind.SKY_WHEEL, x + 59, y + 1, z + RIDE_Z + 16),
                FlatRow.at(FlatKind.CAROUSEL, x + 76, y + 1, z + RIDE_Z + 15));
    }

    /** East out of the station and up the lift, round and down into a loop, over a hill and back over the workshop. */
    public static List<TrackNode> ride(int x, int y, int z) {
        Vec from = new Vec(x + 0.5, y + 0.5, z + RIDE_Z + 0.5);
        return List.of(
                node(from, 16, 1, 32, Section.STATION),
                node(from, 32, 1, 32, Section.TRACK),
                node(from, 38, 2, 32, Section.LIFT),
                node(from, 68, 19, 32, Section.TRACK),
                node(from, 82, 19, 28, Section.TRACK),
                node(from, 88, 18, 18, Section.TRACK),
                node(from, 80, 16, 8, Section.TRACK),
                node(from, 64, 5, 5, Section.TRACK),
                node(from, 52, 2, 5, Section.TRACK),
                node(from, 43, 10, 6, Section.TRACK),
                node(from, 52, 17, 7, Section.TRACK),
                node(from, 61, 10, 8, Section.TRACK),
                node(from, 52, 2, 9, Section.TRACK),
                node(from, 36, 4, 9, Section.TRACK),
                node(from, 24, 8, 9, Section.TRACK),
                node(from, 10, 6, 11, Section.TRACK),
                node(from, 4, 6, 20, Section.TRACK),
                node(from, 6, 3, 29, Section.BRAKE));
    }

    private static TrackNode node(Vec from, int x, int y, int z, Section section) {
        return TrackNode.free(new Vec(from.x() + x, from.y() + y, from.z() + z), section);
    }
}
