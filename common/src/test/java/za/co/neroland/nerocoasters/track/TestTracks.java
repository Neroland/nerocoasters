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

    /** The family ride with a block brake on its way home. */
    public static List<TrackNode> blocks() {
        List<TrackNode> t = familyRide();
        t.set(11, t.get(11).withSection(Section.BLOCK));
        return t;
    }

    /** A flat round that is launched, sinks 6 blocks in a drop track and climbs back up a cable lift. */
    public static List<TrackNode> dropRide() {
        List<TrackNode> t = new ArrayList<>();
        t.add(n(0, 0, 0, Section.STATION));
        t.add(n(20, 0, 0, Section.TRACK));
        t.add(n(24, 0, 0, Section.LAUNCH));
        t.add(n(50, 0, 0, Section.TRACK));
        t.add(n(70, 0, 20, Section.TRACK));
        t.add(n(50, 0, 40, Section.BRAKE));
        t.add(n(36, 0, 40, Section.DROP));
        t.add(n(20, 0, 40, Section.TRACK));
        t.add(n(10, -6, 40, Section.CABLE));
        t.add(n(-6, 0, 40, Section.TRACK));
        t.add(n(-24, 0, 20, Section.BRAKE));
        return t;
    }

    /** A flat round with a quarter turn on a turntable. */
    public static List<TrackNode> turntableRide() {
        List<TrackNode> t = new ArrayList<>();
        t.add(n(0, 0, 0, Section.STATION));
        t.add(n(20, 0, 0, Section.BOOSTER));
        t.add(n(30, 0, 0, Section.TURNTABLE));
        t.add(n(46, 0, 0, Section.TRACK));
        t.add(n(38, 0, 10, Section.BOOSTER));
        t.add(n(38, 0, 26, Section.TRACK));
        t.add(n(20, 0, 44, Section.BOOSTER));
        t.add(n(0, 0, 44, Section.TRACK));
        t.add(n(-22, 0, 22, Section.BRAKE));
        return t;
    }

    /** A launch into a spur up a slope, out of it backwards, round and home. */
    public static List<TrackNode> spurRide() {
        List<TrackNode> t = new ArrayList<>();
        t.add(n(0, 0, 0, Section.STATION));
        t.add(n(20, 0, 0, Section.LAUNCH));
        t.add(n(50, 0, 0, Section.TRACK));
        t.add(n(66, 0, 0, Section.TRACK));
        t.add(n(100, 14, 0, Section.SPUR));
        t.add(n(44, 0, 14, Section.TRACK));
        t.add(n(20, 0, 24, Section.BOOSTER));
        t.add(n(0, 0, 24, Section.TRACK));
        t.add(n(-14, 0, 12, Section.BRAKE));
        return t;
    }

    /** The family ride with a transfer track on its way home. */
    public static List<TrackNode> transferRide() {
        List<TrackNode> t = blocks();
        int last = t.size() - 1;
        t.set(last, n(-20, 0, 0, Section.TRANSFER));
        t.set(last - 1, n(-34, 1, 4, Section.BRAKE));
        return t;
    }

    public static TrackPath path(List<TrackNode> nodes) {
        return TrackShape.of(nodes, true);
    }
}
