package za.co.neroland.nerocoasters.demo;

import java.util.List;

import za.co.neroland.nerocoasters.track.Section;
import za.co.neroland.nerocoasters.track.TrackNode;
import za.co.neroland.nerocoasters.track.Vec;

/** The demo world's coaster, from the north-west corner of its plot. Pure, so a test can ride it. */
public final class DemoLayout {

    static final int SIZE_X = 96;
    static final int SIZE_Z = 40;
    static final int CARS = 3;

    private DemoLayout() {
    }

    /** East out of the station and up the lift, round and down into a loop, over a hill and back over the path. */
    public static List<TrackNode> ride(int x, int y, int z) {
        Vec from = new Vec(x + 0.5, y + 0.5, z + 0.5);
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
