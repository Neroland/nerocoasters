package za.co.neroland.nerocoasters.design;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Random;
import java.util.Set;

import org.junit.jupiter.api.Test;

import za.co.neroland.nerocoasters.ride.Family;
import za.co.neroland.nerocoasters.ride.Livery;
import za.co.neroland.nerocoasters.track.Cell;
import za.co.neroland.nerocoasters.track.Section;
import za.co.neroland.nerocoasters.track.TrackNode;
import za.co.neroland.nerocoasters.track.TrackPath;
import za.co.neroland.nerocoasters.track.TrackShape;
import za.co.neroland.nerocoasters.track.Vec;

class ElementsTest {

    private static final Vec START = new Vec(8.5, 80.5, -3.5);

    private static RidePlan station() {
        return Elements.station(START, 90, 18, 3);
    }

    private static void distinct(RidePlan plan, String name) {
        Set<Cell> cells = new HashSet<>();
        for (TrackNode node : plan.nodes()) {
            assertTrue(cells.add(Cell.of(node.pos())), name + " has two nodes in one block");
        }
    }

    /** Where the track jumps with a moving piece, or turns back in a dead end. */
    private static boolean seam(TrackPath path, int i) {
        double s = (i - 0.5) * path.step();
        return path.movers().stream().anyMatch(m -> Math.min(Math.abs(s - m.from()), Math.abs(s - m.to())) <= path.step())
                || path.spurs().stream().anyMatch(spur -> Math.abs(s - spur.end()) <= path.step());
    }

    private static boolean has(PlanReport report, Problem problem) {
        return report.problems().stream().anyMatch(f -> f.problem() == problem);
    }

    @Test
    void everyPartIsSmoothAndEndsLevel() {
        for (Part part : Part.values()) {
            if (part == Part.FINISH) {
                continue;
            }
            for (int size : Elements.sizes(part)) {
                for (boolean left : new boolean[] {false, true}) {
                    String name = part + " " + size + (left ? " left" : " right");
                    RidePlan plan = Elements.add(station(), part, size, left);
                    assertNotNull(plan, name);
                    // What follows shows whether it really ended level.
                    plan = Elements.add(plan, Part.STRAIGHT, 6, false);
                    distinct(plan, name);
                    TrackPath path = TrackShape.of(plan.nodes(), false);
                    int last = path.size() - 1;
                    assertEquals(0, path.directionOf(last).y(), 0.005, name + " ends level");
                    assertEquals(1, path.upOf(last).y(), 0.005, name + " ends without a lean");
                    for (int i = 1; i <= last; i++) {
                        if (seam(path, i)) {
                            continue;
                        }
                        double bend = Math.toDegrees(Math.acos(Math.min(1, path.directionOf(i).dot(path.directionOf(i - 1)))));
                        double turn = Math.toDegrees(Math.acos(Math.min(1, path.upOf(i).dot(path.upOf(i - 1)))));
                        assertTrue(bend < 6, name + " bends " + bend + " degrees at once");
                        assertTrue(turn < 14, name + " leans " + turn + " degrees at once");
                    }
                    assertFalse(has(PlanReport.of(plan, 1), Problem.CROSSES), name + " runs into itself");
                }
            }
        }
    }

    @Test
    void aFamilyOnlyGetsTheCardsItCanDo() {
        for (Family family : Family.values()) {
            RidePlan plan = Elements.station(START, 90, 18, 3, Livery.of(family));
            for (Part part : Part.values()) {
                int[] sizes = Elements.sizes(part, family);
                assertTrue(sizes[0] <= sizes[1] && sizes[1] <= sizes[2] && sizes[2] <= Elements.sizes(part)[2]);
                if (part == Part.FINISH) {
                    assertNull(Elements.refused(part, family));
                    continue;
                }
                RidePlan next = Elements.add(plan, part, sizes[1], false);
                assertEquals(Elements.refused(part, family) == null, next != null, family + " " + part);
                if (next != null) {
                    PlanReport report = PlanReport.of(next, 1);
                    assertFalse(has(report, Problem.NO_INVERSIONS), family + " " + part);
                    assertFalse(has(report, Problem.TOO_TALL), family + " " + part);
                }
            }
        }
        assertEquals("not_over", Elements.refused(Part.LOOP, Family.MINE_TRAIN));
        assertNull(Elements.refused(Part.LOOP, Family.INVERTED));
        assertEquals(24, Elements.sizes(Part.LIFT_HILL, Family.MINE_TRAIN)[2]);
    }

    @Test
    void anotherFamilyKeepsTheTrackAndThePaint() {
        Livery painted = Livery.PLAIN.painted(Livery.Coat.CARS, 4);
        RidePlan plan = Elements.add(station().withLivery(painted), Part.LIFT_HILL, 20, false);
        RidePlan hung = Elements.with(plan, Family.INVERTED);
        assertEquals(plan.nodes(), hung.nodes());
        assertEquals(painted.with(Family.INVERTED), hung.livery());
        assertEquals(plan, Elements.with(hung, Family.STEEL));
        // Only a station: it is lifted, so riders have room under it.
        RidePlan high = Elements.with(station(), Family.INVERTED);
        assertEquals(START.y() + Elements.lift(Family.INVERTED), high.nodes().get(0).pos().y());
        assertEquals(station(), Elements.with(high, Family.STEEL));
        assertEquals(1, Elements.with(station().withCars(8), Family.SPINNER).cars() / Family.SPINNER.mostCars());
    }

    @Test
    void partsGoWhereTheySay() {
        for (Part part : Part.values()) {
            for (boolean left : new boolean[] {false, true}) {
                if (part == Part.FINISH) {
                    continue;
                }
                int size = Elements.sizes(part)[1];
                RidePlan plan = Elements.add(station(), part, size, left);
                TrackNode end = Elements.end(plan);
                double up = end.pos().y() - START.y();
                double expected = switch (part) {
                    case LIFT_HILL, CABLE_LIFT, IMMELMANN -> size;
                    case DROP, DROP_TRACK, DIVE_LOOP -> -size;
                    case HELIX -> -1.5 * Shapes.HELIX_DROP;
                    default -> 0;
                };
                if (part != Part.SPUR) {
                    assertEquals(expected, up, 0.01, part + " height");
                }
                // The station runs west, so a right turn ends north and a left one south.
                Vec to = switch (part) {
                    case TURN, TURNTABLE, SPUR -> new Vec(0, 0, left ? 1 : -1);
                    case OVERBANK, IMMELMANN, DIVE_LOOP, COBRA_ROLL, HELIX -> new Vec(1, 0, 0);
                    default -> new Vec(-1, 0, 0);
                };
                assertEquals(1, end.direction().dot(to), 1.0E-3, part + " direction");
            }
        }
    }

    @Test
    void fittingPartsPressRidersComfortably() {
        for (Part part : List.of(Part.TURN, Part.OVERBANK, Part.HILL, Part.LOOP, Part.CORKSCREW, Part.ZERO_G_ROLL,
                Part.IMMELMANN, Part.COBRA_ROLL, Part.HELIX, Part.TOP_HAT)) {
            RidePlan plan = Elements.add(Elements.add(station(), Part.LIFT_HILL, 40, false), Part.DROP, 36, false);
            double speed = PlanReport.of(plan, 1).endSpeed();
            assertTrue(speed > 20 && speed < 30, "speed after the drop: " + speed);
            PlanReport report = PlanReport.of(Elements.add(plan, part, Elements.fitting(part, speed, 1), false), 1);
            assertTrue(report.run().finished(), part + " stalls");
            assertTrue(report.run().mostSeat() < 5.2, part + " presses " + report.run().mostSeat());
            assertTrue(report.run().leastSeat() > -1.5, part + " lifts " + report.run().leastSeat());
            assertTrue(report.run().mostSide() < 1.8, part + " pushes aside " + report.run().mostSide());
        }
        int[] loop = Elements.sizes(Part.LOOP);
        assertEquals(loop[0], Elements.fitting(Part.LOOP, 1, 1));
        assertEquals(loop[2], Elements.fitting(Part.LOOP, 90, 1));
        assertTrue(Elements.fitting(Part.LOOP, 20, 0.5) > Elements.fitting(Part.LOOP, 20, 1));
    }

    @Test
    void everyPartComesOffAgain() {
        for (Part part : Part.values()) {
            RidePlan before = Elements.add(station(), Part.LIFT_HILL, 30, false);
            before = Elements.add(before, Part.TURN, 12, true);
            RidePlan plan = Elements.add(before, part, Elements.sizes(part)[1], false);
            RidePlan after = Elements.removeLast(plan);
            assertNotNull(after, part.id());
            if (part == Part.TURN) {
                continue;
            }
            assertEquals(before.nodes().size(), after.nodes().size(), part.id());
            assertFalse(after.closed());
            assertEquals(before.parts(), after.parts(), part.id());
        }
        RidePlan two = Elements.add(Elements.add(station(), Part.TURN, 12, true), Part.TURN, 12, false);
        RidePlan one = Elements.removeLast(two);
        assertEquals(Elements.add(station(), Part.TURN, 12, true).nodes().size(), one.nodes().size());
        assertNull(Elements.removeLast(Elements.removeLast(one)));
    }

    @Test
    void anUnlevelEndIsLevelledFirst() {
        RidePlan plan = station();
        List<TrackNode> nodes = new ArrayList<>(plan.nodes());
        nodes.add(TrackNode.steered(START.plus(new Vec(-34, 6, 0)), 90, 40, Section.TRACK));
        RidePlan sloping = RidePlan.of(nodes, false, 3, Livery.PLAIN);
        assertNull(Elements.add(sloping, Part.STATION, 10, false));
        RidePlan turned = Elements.add(sloping, Part.TURN, 14, false);
        assertNotNull(turned);
        assertEquals(0, Elements.end(turned).pitch(), 0.01);
    }

    @Test
    void finishBringsEveryPlanHome() {
        Random random = new Random(11);
        Part[] parts = {Part.TURN, Part.OVERBANK, Part.HILL, Part.LOOP, Part.CORKSCREW, Part.IMMELMANN, Part.STRAIGHT};
        for (int n = 0; n < 60; n++) {
            RidePlan plan = Elements.station(START, random.nextInt(8) * 45 - 180, 18, 3);
            int lift = 24 + random.nextInt(30);
            plan = Elements.add(plan, Part.LIFT_HILL, lift, false);
            plan = Elements.add(plan, Part.DROP, lift - 8, false);
            StringBuilder name = new StringBuilder("lift " + lift);
            for (int i = random.nextInt(4); i > 0; i--) {
                double speed = PlanReport.of(plan, 1).endSpeed();
                Part part = parts[random.nextInt(parts.length)];
                RidePlan next = speed < 12 ? null : Elements.add(plan, part, Elements.fitting(part, speed, 1), random.nextBoolean());
                if (next != null && !has(PlanReport.of(next, 1), Problem.CROSSES)) {
                    plan = next;
                    name.append(' ').append(part);
                }
            }
            RidePlan closed = Elements.add(plan, Part.FINISH, Elements.sizes(Part.FINISH)[1], false);
            assertNotNull(closed, name.toString());
            assertTrue(closed.closed());
            distinct(closed, name.toString());
            assertEquals(Part.FINISH, closed.parts().get(closed.parts().size() - 1));
            assertEquals(plan.nodes().get(0).pos(), closed.nodes().get(0).pos());
            PlanReport report = PlanReport.of(closed, 1);
            assertFalse(has(report, Problem.OPEN));
            assertFalse(has(report, Problem.STALLS), name + " stalls");
            assertFalse(has(report, Problem.TOO_HEAVY), name + " is too heavy");
            assertTrue(Math.abs(report.path().directionOf(0).y()) < 0.02, name + " comes in level");
            assertEquals(1, report.path().directionOf(0).dot(plan.nodes().get(0).direction()), 0.01, name.toString());
            assertNull(Elements.add(closed, Part.TURN, 10, false));
            assertEquals(plan.nodes().size(), Elements.removeLast(closed).nodes().size());
        }
    }

    @Test
    void finishWorksRightAfterTheStation() {
        RidePlan closed = Elements.add(station(), Part.FINISH, 12, false);
        assertNotNull(closed);
        assertFalse(has(PlanReport.of(closed, 1), Problem.CROSSES));
        assertTrue(closed.nodes().stream().anyMatch(n -> n.section() == Section.BRAKE), "brakes before the station");
    }

    @Test
    void finishBringsAPlanHomeOnEveryWorld() {
        for (double gravity : new double[] {0.05, 0.17, 0.4, 1.5, 3}) {
            for (Part part : new Part[] {Part.TURN, Part.HILL, Part.OVERBANK}) {
                RidePlan plan = Elements.add(Elements.add(station(), Part.LIFT_HILL, 36, false), Part.DROP, 28, false);
                double speed = PlanReport.of(plan, gravity).endSpeed();
                plan = Elements.add(plan, part, Elements.fitting(part, speed, gravity), true, gravity);
                RidePlan closed = Elements.add(plan, Part.FINISH, Elements.sizes(Part.FINISH)[1], false, gravity);
                String name = part + " at " + gravity + " g";
                assertNotNull(closed, name);
                PlanReport report = PlanReport.of(closed, gravity);
                assertFalse(has(report, Problem.STALLS), name + " stalls");
                assertFalse(gravity <= 1 && has(report, Problem.TOO_HEAVY), name + " is too heavy");
            }
        }
    }
}
