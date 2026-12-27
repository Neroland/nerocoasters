package za.co.neroland.nerocoasters.track;

import java.util.ArrayList;
import java.util.List;

/** Tracks the tests run on. */
public final class TestTracks {

    private TestTracks() {
    }

    private static TrackNode n(double x, double y, double z, Section section) {
        return TrackNode.free(new Vec(x + 0.5, y + 0.5, z + 0.5), section);
    }

    /** A plain family ride: station, lift to 24 blocks, one drop, two hills, brakes. Runs clockwise from +x. */
    public static List<TrackNode> familyRide() {
        List<TrackNode> t = new ArrayList<>();
        t.add(n(0, 0, 0, Section.STATION));
        t.add(n(20, 0, 0, Section.TRACK));
        t.add(n(26, 1, 0, Section.LIFT));
        t.add(n(62, 23, 0, Section.TRACK));
        t.add(n(76, 24, 7, Section.TRACK));
        t.add(n(80, 23, 20, Section.TRACK));
        t.add(n(66, 14, 32, Section.TRACK));
        t.add(n(48, 2, 34, Section.TRACK));
        t.add(n(28, 11, 34, Section.TRACK));
        t.add(n(8, 1, 34, Section.TRACK));
        t.add(n(-12, 6, 32, Section.TRACK));
        t.add(n(-28, 3, 18, Section.TRACK));
        t.add(n(-24, 1, 2, Section.BRAKE));
        t.add(n(-10, 0, 0, Section.TRACK));
        return t;
    }

    /** A long flat circle of eight nodes with a vertical loop on one side. */
    public static List<TrackNode> loop() {
        List<TrackNode> t = new ArrayList<>();
        t.add(TrackNode.steered(new Vec(0, 0, 0), -90, 0, Section.TRACK));
        t.add(TrackNode.steered(new Vec(8, 8, 1), -90, 90, Section.TRACK));
        t.add(TrackNode.steered(new Vec(0, 16, 2), -90, 180, Section.TRACK));
        t.add(TrackNode.steered(new Vec(-8, 8, 3), -90, 270, Section.TRACK));
        t.add(TrackNode.steered(new Vec(0, 0, 4), -90, 360, Section.TRACK));
        t.add(TrackNode.steered(new Vec(30, 0, 34), 0, 0, Section.TRACK));
        t.add(TrackNode.steered(new Vec(0, 0, 64), 90, 0, Section.TRACK));
        t.add(TrackNode.steered(new Vec(-30, 0, 30), 180, 0, Section.TRACK));
        return t;
    }

    public static TrackPath path(List<TrackNode> nodes) {
        return TrackShape.of(nodes, true);
    }
}
