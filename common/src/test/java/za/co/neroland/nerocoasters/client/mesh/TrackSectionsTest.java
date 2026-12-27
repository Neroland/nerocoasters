package za.co.neroland.nerocoasters.client.mesh;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotSame;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.BitSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.Test;

import za.co.neroland.nerocoasters.client.mesh.TrackMesh.Built;
import za.co.neroland.nerocoasters.client.mesh.TrackMesh.Detail;
import za.co.neroland.nerocoasters.ride.Family;
import za.co.neroland.nerocoasters.ride.Livery;
import za.co.neroland.nerocoasters.track.Cell;
import za.co.neroland.nerocoasters.track.Mover;
import za.co.neroland.nerocoasters.track.Section;
import za.co.neroland.nerocoasters.track.Spur;
import za.co.neroland.nerocoasters.track.TestTracks;
import za.co.neroland.nerocoasters.track.TrackNode;
import za.co.neroland.nerocoasters.track.TrackPath;
import za.co.neroland.nerocoasters.track.Vec;

/** Checks what every section looks like: launches, block brakes, cable lifts, spurs and the track that moves. */
class TrackSectionsTest {

    private static final Vec FAR_AWAY = new Vec(0, 100000, 0);

    private static Map<String, TrackPath> paths() {
        List<TrackNode> pause = TestTracks.blocks();
        pause.set(11, pause.get(11).withSection(Section.PAUSE));
        Map<String, TrackPath> out = new LinkedHashMap<>();
        out.put("block", TestTracks.path(TestTracks.blocks()));
        out.put("pause", TestTracks.path(pause));
        out.put("drop", TestTracks.path(TestTracks.dropRide()));
        out.put("turntable", TestTracks.path(TestTracks.turntableRide()));
        out.put("spur", TestTracks.path(TestTracks.spurRide()));
        out.put("transfer", TestTracks.path(TestTracks.transferRide()));
        return out;
    }

    private static TrackModel model(TrackPath path, Family family) {
        return TrackModel.build(path, new BitSet(), null, FAR_AWAY, TrackMesh.Style.standing(Livery.of(family)));
    }

    private static List<Mesh> meshes(Built built) {
        return List.of(built.track(), built.glow(), built.chain(), built.run());
    }

    private static double reach(Mesh mesh) {
        double most = 0;
        for (int v = 0; v < mesh.count(); v++) {
            most = Math.max(most, RideMeshTest.at(mesh, v, 0).length());
        }
        return most;
    }

    @Test
    void everySectionOfEveryKindIsSoundAndCheap() {
        double[] most = {420, 150, 60};
        for (Family family : Family.values()) {
            paths().forEach((name, path) -> {
                String what = family + " " + name;
                TrackModel model = model(path, family);
                int[] count = new int[3];
                for (TrackModel.Stretch stretch : model.all()) {
                    for (Detail detail : Detail.values()) {
                        for (Mesh mesh : meshes(stretch.build(detail))) {
                            RideMeshTest.sound(mesh, stretch.samples());
                            assertTrue(reach(mesh) <= stretch.radius(), what + " sticks out");
                            count[detail.ordinal()] += mesh.count();
                        }
                    }
                }
                for (TrackModel.Moving piece : model.moving()) {
                    int plain = piece.deck(1000).count() + piece.frame(1000).count();
                    assertTrue(plain < 700, what + ": " + plain);
                    for (Mesh mesh : List.of(piece.deck(0), piece.frame(0), piece.deck(1000), piece.frame(1000))) {
                        assertTrue(mesh.count() > 0, what);
                        RideMeshTest.sound(mesh, 1);
                        assertTrue(reach(mesh) <= piece.radius(), what + " sticks out");
                        assertTrue(mesh.count() < 3200, what + ": " + mesh.count());
                    }
                }
                for (Prop prop : model.props()) {
                    RideMeshTest.sound(prop.fixed(), prop.samples());
                    prop.looks().forEach(look -> RideMeshTest.sound(look, prop.samples()));
                    assertTrue(prop.fixed().count() < 320, what + " " + prop.kind() + ": " + prop.fixed().count());
                }
                for (int i = 0; i < 3; i++) {
                    assertTrue(count[i] < path.length() * most[i], what + " " + Detail.values()[i] + ": " + count[i] / path.length());
                }
            });
        }
    }

    /** No side of anything is drawn right across a place where the line breaks off or something is drawn apart. */
    @Test
    void nothingIsStretchedOverABreak() {
        paths().forEach((name, path) -> {
            for (Family family : Family.values()) {
                for (TrackModel.Stretch stretch : model(path, family).all()) {
                    for (Mesh mesh : meshes(stretch.build(Detail.FAR))) {
                        for (int q = 0; q < mesh.count(); q += 4) {
                            for (int v = 0; v < 4; v++) {
                                double side = RideMeshTest.at(mesh, q + v, 0).minus(RideMeshTest.at(mesh, q + (v + 1) % 4, 0)).length();
                                assertTrue(side < 5.5, family + " " + name + ": " + side);
                            }
                        }
                    }
                }
            }
        });
    }

    @Test
    void trackThatMovesIsNotDrawnTwice() {
        for (String name : List.of("drop", "turntable", "transfer")) {
            TrackPath path = paths().get(name);
            Mover mover = path.movers().get(0);
            Vec middle = path.origin().plus(mover.middle());
            for (Family family : Family.values()) {
                TrackModel model = model(path, family);
                for (TrackModel.Stretch stretch : model.stretches()) {
                    for (Mesh mesh : meshes(stretch.build(Detail.NEAR))) {
                        for (int v = 0; v < mesh.count(); v++) {
                            assertTrue(RideMeshTest.at(mesh, v, 0).plus(stretch.middle()).minus(middle).length() > 2,
                                    family + " " + name + " lies under the moving piece");
                        }
                    }
                }
                assertEquals(1, model.moving().size());
                assertFalse(model.moving().get(0).track().build(Detail.FAR).empty());
            }
        }
    }

    @Test
    void aMovedPieceMeetsTheTrackBehindIt() {
        for (String name : List.of("drop", "turntable")) {
            TrackPath path = paths().get(name);
            TrackModel.Moving piece = model(path, Family.STEEL).moving().get(0);
            Mover mover = piece.mover();
            Vec end = path.local(mover.to() - 1.0E-6).minus(mover.middle());
            Vec there = mover.middle().plus(piece.shift(0, 1)).plus(end.turned(Vec.UP, -Math.toRadians(mover.turned(1))));
            assertTrue(there.minus(path.local(mover.to() + 1.0E-6)).length() < 0.05, name);
        }
        TrackModel.Moving sled = model(paths().get("transfer"), Family.STEEL).moving().get(0);
        assertEquals(2, sled.lanes());
        assertEquals(0, sled.shift(1, 1).length(), 1.0E-9);
        assertEquals(Section.LANE, sled.shift(0, 1).dot(sled.mover().side()), 1.0E-9);
    }

    @Test
    void theColumnsOfADropTrackStandClearOfItsTrains() {
        TrackPath path = paths().get("drop");
        for (Family family : Family.values()) {
            TrackModel.Moving piece = model(path, family).moving().get(0);
            Vec right = piece.mover().side();
            Family.Room room = family.room();
            for (int v = 0; v < piece.frame(0).count(); v++) {
                Vec at = RideMeshTest.at(piece.frame(0), v, 0);
                boolean beside = Math.abs(at.dot(right)) > room.beside();
                assertTrue(beside || at.y() > room.above() || at.y() < -piece.mover().value() - Math.min(room.below(), 0.4),
                        family + " is hit at " + at);
            }
        }
    }

    @Test
    void aSpurIsDrawnOnceAndEndsInABuffer() {
        TrackPath path = paths().get("spur");
        Spur spur = path.spurs().get(0);
        for (Family family : Family.values()) {
            TrackModel model = model(path, family);
            int there = 0;
            int back = 0;
            for (double s = spur.enter() + 1; s < spur.leave() - 1; s += 1) {
                double at = s;
                boolean drawn = TrackParts.of(path).staying(0, path.length()).stream().anyMatch(p -> at > p[0] && at < p[1]);
                if (drawn && s < spur.end()) {
                    there++;
                } else if (drawn) {
                    back++;
                }
            }
            assertTrue(there > 20);
            assertEquals(0, back);
            Vec end = path.position(spur.end());
            assertTrue(model.props().stream().anyMatch(prop -> prop.kind() == Prop.Kind.FIXED && prop.middle().minus(end).length() < 0.1));
        }
    }

    @Test
    void aSwitchReachesBothWays() {
        TrackPath path = paths().get("spur");
        Spur spur = path.spurs().get(0);
        TrackParts.Switch one = TrackParts.of(path).switches.get(0);
        TrackModel.Switch drawn = model(path, Family.STEEL).switches().get(0);
        assertEquals(0, drawn.angle(0));
        assertEquals(0, drawn.angle(1));
        assertNotSame(drawn.track(0), drawn.track(1));
        Vec pivot = path.local(spur.enter());
        Vec in = path.local(spur.enter() - one.length()).minus(pivot);
        Vec on = path.local(spur.leave() + one.length()).minus(pivot);
        // Half thrown, both looks lie in the same place.
        Vec a = in.turned(drawn.axis(), drawn.angle(0.499));
        Vec b = on.turned(drawn.axis(), drawn.angle(0.501));
        assertTrue(a.unit().minus(b.unit()).length() < 0.02);
        assertTrue(drawn.angle(0.499) > 0.01);
    }

    @Test
    void everySectionStandsOut() {
        assertEquals(1, count("block", Prop.Kind.SIGNAL));
        assertEquals(1, count("pause", Prop.Kind.LAMP));
        assertEquals(1, count("drop", Prop.Kind.DRUM));
        assertTrue(count("turntable", Prop.Kind.WHEEL) >= 6);
    }

    private static int count(String name, Prop.Kind kind) {
        return (int) model(paths().get(name), Family.STEEL).props().stream().filter(prop -> prop.kind() == kind).count();
    }

    @Test
    void theRopeAndTheLightsOfALaunchStayInTheirPartOfTheTexture() {
        for (Family family : Family.values()) {
            for (Map.Entry<Section, String> entry : Map.of(Section.CABLE, "drop", Section.LAUNCH, "spur").entrySet()) {
                boolean rope = entry.getKey() == Section.CABLE;
                Skin skin = rope ? Skin.ROPE : Skin.PULSE;
                float most = (skin.y + skin.height - Skin.LINK) / (float) Skin.SIZE;
                int count = 0;
                for (TrackModel.Stretch stretch : model(paths().get(entry.getValue()), family).stretches()) {
                    Built built = stretch.build(Detail.FAR);
                    Mesh mesh = rope ? built.chain() : built.run();
                    count += mesh.count();
                    for (int v = 0; v < mesh.count(); v++) {
                        float at = mesh.floats()[v * Mesh.FLOATS + 4];
                        assertTrue(at >= skin.y / (float) Skin.SIZE && at <= most, family + " " + entry.getKey());
                    }
                }
                assertTrue(count > 0, family + " " + entry.getKey());
            }
        }
    }

    @Test
    void whatDidNotChangeIsKept() {
        TrackPath path = paths().get("spur");
        TrackModel before = TrackModel.build(path, new BitSet(), null, FAR_AWAY);
        BitSet gone = TrackMesh.gone(path, List.of(Cell.of(path.position(path.spurs().get(0).enter() + 12))));
        TrackModel after = TrackModel.build(path, gone, before, FAR_AWAY);
        assertSame(before.switches().get(0).track(0), after.switches().get(0).track(0));
        assertSame(before.switches().get(0).track(1), after.switches().get(0).track(1));
        assertSame(before.stretches()[0], after.stretches()[0]);
        BitSet broken = TrackMesh.gone(path, List.of(Cell.of(path.position(path.spurs().get(0).enter()))));
        assertNotSame(before.switches().get(0).track(0), TrackModel.build(path, broken, before, FAR_AWAY).switches().get(0).track(0));
    }

    // ---- signs --------------------------------------------------------------------------------------------------------

    private static RideSigns.Span train(double back) {
        return new RideSigns.Span(back, back + 8, false, true);
    }

    @Test
    void theSwitchTurnsBehindATrainAndBackAfterIt() {
        TrackPath path = paths().get("spur");
        Spur spur = path.spurs().get(0);
        RideSigns signs = new RideSigns(path, Family.STEEL.forces(1, 3));
        signs.tick(List.of(train(spur.enter() - 4)));
        assertEquals(0, signs.thrown(0, 1), 1.0E-9);
        for (int i = 0; i < 12; i++) {
            signs.tick(List.of(train(path.length() + spur.enter() + 1)));
        }
        assertEquals(1, signs.thrown(0, 1), 1.0E-9);
        signs.tick(List.of(train(spur.leave() + 1)));
        assertEquals(1, signs.thrown(0, 1), 1.0E-9);
        for (int i = 0; i < 13; i++) {
            signs.tick(List.of(train(spur.leave() + 20)));
        }
        assertEquals(0, signs.thrown(0, 1), 1.0E-9);
    }

    @Test
    void aSignalIsGreenWhileTheTrackAheadIsFree() {
        TrackPath path = paths().get("block");
        double[] block = TrackProps.pieces(path, Section.BLOCK).get(0);
        RideSigns signs = new RideSigns(path, Family.STEEL.forces(1, 3));
        signs.tick(List.of());
        assertTrue(signs.free(0));
        signs.tick(List.of(train(block[1] + 1)));
        assertFalse(signs.free(0));
        signs.tick(List.of(train(block[0] - 30)));
        assertTrue(signs.free(0));
        signs.tick(List.of(new RideSigns.Span(block[1] - 9, block[1] - 1, true, false)));
        assertFalse(signs.free(0));
    }

    @Test
    void aLaunchIsLitWhileItThrowsATrain() {
        TrackPath path = paths().get("spur");
        double[] launch = TrackProps.pieces(path, Section.LAUNCH).get(0);
        RideSigns signs = new RideSigns(path, Family.STEEL.forces(1, 3));
        List<TrackModel.Stretch> lit = new ArrayList<>();
        signs.tick(List.of(train(launch[0] + 2)));
        for (TrackModel.Stretch stretch : model(path, Family.STEEL).stretches()) {
            if (signs.launching(stretch)) {
                lit.add(stretch);
                assertTrue(stretch.build(Detail.FAR).run().count() > 0);
            }
        }
        assertTrue(lit.size() >= 2);
        signs.tick(List.of(new RideSigns.Span(launch[0] + 2, launch[0] + 10, false, false)));
        assertFalse(signs.launching(lit.get(0)));
    }

    // ---- lines --------------------------------------------------------------------------------------------------------

    @Test
    void theLittleModelShowsWhereTrackMoves() {
        for (String name : List.of("drop", "turntable")) {
            TrackPath path = paths().get(name);
            RideLines lines = RideLines.of(path, new short[0], List.of(), Double.NaN);
            int jumps = 0;
            for (int i = 0; i + 1 < lines.colours().length; i++) {
                float[] p = lines.points();
                double length = new Vec(p[i * 3 + 3] - p[i * 3], p[i * 3 + 4] - p[i * 3 + 1], p[i * 3 + 5] - p[i * 3 + 2]).length();
                if (lines.colours()[i] == 0xFF6F7A88) {
                    jumps++;
                    assertTrue(length > 1, name);
                }
            }
            assertEquals(path.seams().length, jumps, name);
        }
    }
}
