package za.co.neroland.nerocoasters.command;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

import net.minecraft.core.BlockPos;

import org.junit.jupiter.api.Test;

import za.co.neroland.nerocoasters.command.ParkCorner.Part;
import za.co.neroland.nerocoasters.command.ParkCorner.Spot;
import za.co.neroland.nerocoasters.demo.DemoLayout;
import za.co.neroland.nerocoasters.ride.Family;
import za.co.neroland.nerocoasters.ride.RideTrack;
import za.co.neroland.nerocoasters.track.TrackNode;
import za.co.neroland.nerocoasters.track.TrackPath;
import za.co.neroland.nerocoasters.track.Vec;

class ParkCornerTest {

    /** How far a sensor or a camera sees, and how far a park block looks for its ride. */
    private static final double SEES = 6;
    private static final double SERVES = 32;

    @Test
    void everyPartHasAPlaceOfItsOwn() {
        Set<BlockPos> taken = new HashSet<>();
        Set<Part> parts = new HashSet<>();
        for (Spot spot : ParkCorner.SPOTS) {
            assertTrue(taken.add(spot.at(BlockPos.ZERO)), spot::toString);
            parts.add(spot.part());
        }
        assertEquals(Set.of(Part.values()), parts);
        BlockPos station = new BlockPos(0, 1, 0);
        GalleryLayout.machines(station).forEach(pos -> assertTrue(taken.add(pos), pos::toString));
        GalleryLayout.posts(station).forEach(pos -> assertTrue(taken.add(pos), pos::toString));
        GalleryLayout.trestles(station).forEach(pos -> assertTrue(taken.add(pos), pos::toString));
        assertTrue(taken.add(GalleryLayout.designer(station)));
    }

    @Test
    void everyEffectStandsAgainstAWallWithTheSignalOnTop() {
        Set<BlockPos> walls = places(Part.WALL);
        Set<BlockPos> wires = places(Part.WIRE);
        wires.forEach(wire -> assertTrue(walls.contains(wire.below()), wire::toString));
        for (Part effect : List.of(Part.FOG, Part.FLAME, Part.CONFETTI, Part.LIGHT, Part.SPEAKER)) {
            BlockPos wall = places(effect).iterator().next().south();
            assertTrue(walls.contains(wall) && wires.contains(wall.above()), effect::toString);
        }
        assertTrue(wires.contains(places(Part.SENSOR).iterator().next().north()), "the sensor feeds the wire");
    }

    @Test
    void theWayInLeadsAlongTheRopesToTheGate() {
        BlockPos gate = places(Part.ENTRANCE).iterator().next();
        Set<BlockPos> ropes = places(Part.QUEUE);
        assertTrue(ropes.contains(gate.west()) && ropes.contains(gate.east()), "the gate closes the line");
        for (int x = 0; x < 5; x++) {
            BlockPos step = gate.north().offset(x, 0, 0);
            assertTrue(!ropes.contains(step), () -> "a rope is in the way at " + step);
        }
    }

    @Test
    void theGallerysCornerServesTheFirstRide() {
        Vec first = GalleryLayout.ride(0, 0, 0).get(0).pos();
        serves(GalleryLayout.ride(0, 0, 0), GalleryLayout.CARS, first, 1);
        for (Spot spot : ParkCorner.SPOTS) {
            Vec at = at(spot, first, 1);
            double site = GalleryLayout.site(0, 0, 0).nodes().stream()
                    .mapToDouble(node -> node.pos().minus(at).length()).min().orElseThrow();
            assertTrue(site > nearest(GalleryLayout.ride(0, 0, 0), GalleryLayout.CARS, at), () -> spot + " serves the other ride");
        }
    }

    @Test
    void theDemoWorldsCornerServesTheBigRide() {
        serves(DemoLayout.ride(0, 0, 0), 3, DemoLayout.ride(0, 0, 0).get(0).pos().minus(new Vec(0, 0, 1)), 0);
    }

    private static void serves(List<TrackNode> ride, int cars, Vec first, int down) {
        for (Spot spot : ParkCorner.SPOTS) {
            double away = nearest(ride, cars, at(spot, first, down));
            boolean eye = spot.part() == Part.SENSOR || spot.part() == Part.CAMERA;
            assertTrue(away < (eye ? SEES : SERVES), () -> spot + " is too far from the track: " + away);
            assertTrue(away > 2, () -> spot + " is in the way of the train: " + away);
        }
    }

    private static Vec at(Spot spot, Vec first, int down) {
        return new Vec(first.x() + spot.x(), first.y() - down + spot.y(), first.z() + spot.z());
    }

    private static double nearest(List<TrackNode> ride, int cars, Vec at) {
        RideTrack track = RideTrack.of(ride, true, Family.STEEL.forces(1, cars));
        assertNotNull(track);
        TrackPath path = track.path();
        double best = Double.MAX_VALUE;
        for (double s = 0; s < path.length(); s += 0.5) {
            best = Math.min(best, path.position(s).minus(at).length());
        }
        return best;
    }

    private static Set<BlockPos> places(Part part) {
        Set<BlockPos> out = new HashSet<>();
        ParkCorner.SPOTS.stream().filter(spot -> spot.part() == part).forEach(spot -> out.add(spot.at(BlockPos.ZERO)));
        return out;
    }
}
