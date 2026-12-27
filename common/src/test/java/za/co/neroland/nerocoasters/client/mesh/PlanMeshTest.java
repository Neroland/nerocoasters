package za.co.neroland.nerocoasters.client.mesh;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.BitSet;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import org.junit.jupiter.api.Test;

import za.co.neroland.nerocoasters.design.PlanReport;
import za.co.neroland.nerocoasters.ride.Family;
import za.co.neroland.nerocoasters.ride.Livery;
import za.co.neroland.nerocoasters.track.Cell;
import za.co.neroland.nerocoasters.track.Support;
import za.co.neroland.nerocoasters.track.TestTracks;
import za.co.neroland.nerocoasters.track.TrackPath;
import za.co.neroland.nerocoasters.track.Vec;

/** Checks what is drawn of a plan and of building it: supports, the Builder Cart, marks and the little model. */
class PlanMeshTest {

    private static final TrackPath PATH = TestTracks.path(TestTracks.familyRide());

    private static List<Support> supports() {
        List<Support> out = new ArrayList<>();
        for (double s = 4; s < PATH.length(); s += 6) {
            Vec at = PATH.position(s);
            out.add(new Support(at.x(), at.z(), -6, at.y()));
        }
        return out;
    }

    /** The same supports, standing beside the track. */
    private static List<Support> beside() {
        return supports().stream().map(s -> new Support(s.x() + 2, s.z() + 1, s.bottom(), s.top(), s.x(), s.z())).toList();
    }

    @Test
    void supportsReachFromTheGroundToTheTrack() {
        List<Support> supports = supports();
        for (Family family : Family.values()) {
            for (List<Support> all : List.of(supports, beside())) {
                int looked = 0;
                int[] count = new int[2];
                // The legs of a trestle go on into the ground.
                boolean trestle = family == Family.TIMBER && all == supports;
                for (SupportModel.Group group : SupportModel.build(PATH, all, Set.of(), Livery.of(family)).groups()) {
                    for (double away : new double[] {0, 1000}) {
                        Mesh mesh = group.look(away);
                        RideMeshTest.sound(mesh, group.samples());
                        count[away == 0 ? 0 : 1] += mesh.count();
                        double low = Double.MAX_VALUE;
                        for (int v = 0; v < mesh.count(); v++) {
                            Vec at = RideMeshTest.at(mesh, v, 0);
                            assertTrue(at.length() <= group.radius());
                            low = Math.min(low, at.plus(group.middle()).y());
                        }
                        assertEquals(trestle ? -7.2 : -6, low, 0.1, family.toString());
                    }
                    assertTrue(group.look(1000).count() < group.look(0).count());
                    looked++;
                }
                assertEquals((all.size() + SupportModel.TOGETHER - 1) / SupportModel.TOGETHER, looked);
                assertTrue(count[0] < PATH.length() * 150, family + " near: " + count[0] / PATH.length());
                assertTrue(count[1] < PATH.length() * 60, family + " far: " + count[1] / PATH.length());
            }
        }
        assertEquals(0, SupportModel.build(PATH, List.of(), Set.of(), Livery.PLAIN).groups().length);
    }

    @Test
    void aPostBesideTheTrackHoldsIt() {
        Support post = beside().get(6);
        Vec track = new Vec(post.toX(), post.top(), post.toZ());
        for (Family family : Family.values()) {
            SupportModel.Group group = SupportModel.build(PATH, List.of(post), Set.of(), Livery.of(family)).groups()[0];
            for (double away : new double[] {0, 1000}) {
                Mesh mesh = group.look(away);
                double least = Double.MAX_VALUE;
                double high = -Double.MAX_VALUE;
                for (int v = 0; v < mesh.count(); v++) {
                    Vec at = RideMeshTest.at(mesh, v, 0).plus(group.middle());
                    least = Math.min(least, at.minus(track).length());
                    high = Math.max(high, at.y());
                }
                assertTrue(least < 0.9, family + " ends " + least + " from the track");
                assertEquals(family == Family.INVERTED, high > post.top() + 1, family + " goes up to " + high);
            }
        }
    }

    @Test
    void aBrokenSupportIsNotThere() {
        Support support = supports().get(6);
        List<Support> one = List.of(support);
        Cell gap = support.cells().get(4);
        for (Family family : Family.values()) {
            Livery livery = Livery.of(family);
            assertEquals(0, SupportModel.build(PATH, one, new HashSet<>(support.cells()), livery).groups()[0].look(0).count());
            SupportModel.Group group = SupportModel.build(PATH, one, Set.of(gap), livery).groups()[0];
            Mesh mesh = group.look(0);
            RideMeshTest.sound(mesh, group.samples());
            for (int v = 0; v < mesh.count(); v += 4) {
                double low = Double.MAX_VALUE;
                double high = -Double.MAX_VALUE;
                for (int k = v; k < v + 4; k++) {
                    double y = RideMeshTest.at(mesh, k, 0).plus(group.middle()).y();
                    low = Math.min(low, y);
                    high = Math.max(high, y);
                }
                assertTrue(high <= gap.y() + 0.1 || low >= gap.y() + 0.9, family + ": something hangs in the gap");
            }
        }
    }

    @Test
    void theCartAndTheMarksFaceOutwards() {
        for (Mesh mesh : List.of(CartMesh.body(), CartMesh.crane(), CartMesh.load(), CartMesh.beacon(true),
                CartMesh.beacon(false), Marks.warning())) {
            assertTrue(mesh.count() > 0 && mesh.count() < 4000);
            RideMeshTest.sound(mesh, 1);
        }
    }

    @Test
    void onlySoManyBlocksAreMarked() {
        List<Cell> cells = new ArrayList<>();
        for (int i = 0; i < 2 * Marks.MOST; i++) {
            cells.add(new Cell(i, 0, 0));
        }
        Mesh mesh = Marks.blocked(cells, Vec.ZERO);
        assertEquals(Marks.MOST * 24, mesh.count());
        RideMeshTest.sound(mesh, 1);
        assertEquals(0, Marks.blocked(List.of(), Vec.ZERO).count());
    }

    @Test
    void aGhostsRailsShowTheForces() {
        double[] at = TrackMesh.stretches(PATH);
        for (Family family : Family.values()) {
            TrackMesh.Style style = new TrackMesh.Style(Livery.of(family), s -> SeatColour.of(50), false,
                    TrackMesh.Detail.MIDDLE);
            for (TrackMesh.Detail detail : TrackMesh.Detail.values()) {
                Mesh mesh = TrackMesh.build(PATH, new BitSet(), at[1], at[2], detail, Vec.ZERO, style).track();
                RideMeshTest.sound(mesh, TrackMesh.slots(at[1], at[2]));
                boolean red = false;
                for (int v = 0; v < mesh.count(); v++) {
                    red |= mesh.ints()[v * Mesh.INTS] == SeatColour.of(50);
                }
                assertTrue(red, family + " " + detail + " shows no force");
            }
        }
    }

    @Test
    void theColoursRunFromBlueToRed() {
        assertEquals(SeatColour.of(-20), SeatColour.of(0));
        assertEquals(SeatColour.of(50), SeatColour.of(90));
        assertNotEquals(SeatColour.of(10), SeatColour.of(40));
        assertEquals(SeatColour.UNREACHED, SeatColour.of(PlanReport.UNREACHED));
        short[] seat = {0, 10, 50};
        assertEquals(SeatColour.of(10), SeatColour.at(seat, 1.7, 0));
        assertEquals(SeatColour.of(50), SeatColour.at(seat, 99, 0));
        assertEquals(7, SeatColour.at(new short[0], 1, 7));
    }

    @Test
    void theLittleModelFitsItsSpace() {
        for (TrackPath path : List.of(PATH, TestTracks.path(TestTracks.loop()))) {
            RideLines lines = RideLines.of(path, new short[0], path == PATH ? supports() : List.of(), 10);
            assertTrue(lines.colours().length <= RideLines.MOST);
            assertEquals(lines.colours().length * 3, lines.points().length);
            assertEquals(path.nodes() * 3, lines.nodes().length);
            assertEquals(3, lines.stalled().length);
            Mesh model = lines.model(0.9);
            assertTrue(model.count() > 0);
            for (int v = 0; v < model.count(); v++) {
                Vec at = RideMeshTest.at(model, v, 0);
                assertTrue(Math.hypot(at.x(), at.z()) <= 0.47 && at.y() >= -0.02 && at.y() <= 0.93, "at " + at);
            }
        }
    }
}
