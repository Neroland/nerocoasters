package za.co.neroland.nerocoasters.design;

import za.co.neroland.nerocoasters.track.Section;
import za.co.neroland.nerocoasters.track.Vec;

/** Draws the parts that drive, hold or move a train. The other parts are in {@link Shapes}. */
final class Devices {

    /** The slopes of a cable lift, one straight piece each. The train is fast, so it bends gently. */
    private static final double[] CABLE = {10, 20, 30, 38, 30, 20, 10};
    private static final double CABLE_PIECE = 5;
    private static final double CABLE_RADIUS = 30;

    private Devices() {
    }

    static Curve of(Part part, double size) {
        return switch (part) {
            case CABLE_LIFT -> cable(size);
            case SPUR -> spur(size);
            default -> level(size, section(part));
        };
    }

    /** What a node of this part is set to. */
    static Section section(Part part) {
        return switch (part) {
            case CABLE_LIFT -> Section.CABLE;
            case LAUNCH -> Section.LAUNCH;
            case BOOSTER -> Section.BOOSTER;
            case BLOCK_BRAKE -> Section.BLOCK;
            case HOLDING_BRAKE -> Section.PAUSE;
            case DROP_TRACK -> Section.DROP;
            case TURNTABLE -> Section.TURNTABLE;
            case TRANSFER -> Section.TRANSFER;
            case SPUR -> Section.SPUR;
            default -> Section.TRACK;
        };
    }

    static Curve level(double length, Section section) {
        Curve c = new Curve();
        c.straight(length);
        c.mark(false, section);
        return c;
    }

    /** As a chain lift, only longer and gentler at its ends. */
    private static Curve cable(double height) {
        double steepest = 0;
        for (double slope : CABLE) {
            steepest = Math.max(steepest, slope);
        }
        double edges = 2 * Curve.rise(CABLE[0]) * CABLE_RADIUS;
        for (double slope : CABLE) {
            edges += slope == steepest ? 0 : CABLE_PIECE * Math.sin(Math.toRadians(slope));
        }
        Curve c = new Curve();
        c.bend(CABLE[0], CABLE_RADIUS, 1);
        // The cable takes the train on the level, or it would never get to the slope.
        c.marks.set(0, new Curve.Mark(c.last(), false, Section.CABLE));
        for (double slope : CABLE) {
            double angle = Math.toRadians(slope);
            Vec along = new Vec(0, Math.sin(angle), Math.cos(angle));
            double length = slope == steepest ? (height - edges) / Math.sin(angle) : CABLE_PIECE;
            c.point(c.place().plus(along.times(length)), along, Vec.UP.without(along).unit());
            c.mark(false, Section.CABLE);
        }
        c.bend(-CABLE[0], CABLE_RADIUS, 1);
        return c;
    }

    /**
     * Straight on to a switch and up a dead end of this height; back at the switch, the train goes on backwards round a
     * quarter turn to the side.
     */
    private static Curve spur(double height) {
        // The faster a train is, the higher it climbs and the wider it has to turn.
        double radius = Math.max(10, 0.85 * height);
        Curve out = new Curve();
        out.turn(90, radius, t -> 0, 3);
        Curve c = new Curve();
        c.straight(out.place().z() + 4);
        c.mark(false);
        Vec turnout = c.place();
        double slope = 40 + 35 * Curve.smooth((height - 8) / 40);
        c.bend(slope, height / Curve.rise(slope), 1);
        int from = c.last();
        for (int i = 1; i <= out.last(); i++) {
            Vec at = out.at.get(i);
            Vec along = out.dir.get(i);
            c.point(turnout.plus(new Vec(at.x(), at.y(), -at.z())), new Vec(along.x(), along.y(), -along.z()), Vec.UP);
        }
        for (int i = 0; i < out.marks.size(); i++) {
            c.marks.add(new Curve.Mark(from + out.marks.get(i).index(), false, i == 0 ? Section.SPUR : Section.TRACK));
        }
        return c;
    }
}
