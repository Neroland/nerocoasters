package za.co.neroland.nerocoasters.design;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Base64;
import java.util.List;
import java.util.Random;

import org.junit.jupiter.api.Test;

import za.co.neroland.nerocoasters.ride.Family;
import za.co.neroland.nerocoasters.ride.Livery;
import za.co.neroland.nerocoasters.track.Section;
import za.co.neroland.nerocoasters.track.TrackNode;
import za.co.neroland.nerocoasters.track.Vec;

class PlanCodeTest {

    private static final Vec AT = new Vec(-1000.5, 70.5, 2000.5);

    private static RidePlan preset(int index) {
        return Presets.of(index, AT, 90);
    }

    private static String code(byte... raw) {
        return PlanCode.PREFIX + Base64.getUrlEncoder().withoutPadding().encodeToString(PlanCode.packed(raw));
    }

    private static void same(RidePlan expected, RidePlan plan, String name) {
        assertEquals(expected.closed(), plan.closed(), name);
        assertEquals(expected.parts(), plan.parts(), name);
        assertEquals(expected.cars(), plan.cars(), name);
        assertEquals(expected.supports(), plan.supports(), name);
        assertEquals(expected.livery(), plan.livery(), name);
        assertEquals(expected.trains(), plan.trains(), name);
        assertEquals(expected.nodes().size(), plan.nodes().size(), name);
        for (int i = 0; i < plan.nodes().size(); i++) {
            TrackNode a = expected.nodes().get(i);
            TrackNode b = plan.nodes().get(i);
            assertTrue(a.pos().minus(b.pos()).length() < 0.001, name + " node " + i);
            assertEquals(a.steered(), b.steered(), name);
            assertEquals(a.leaning(), b.leaning(), name);
            assertEquals(a.section(), b.section(), name);
            assertEquals(a.value(), b.value(), name);
            if (a.steered()) {
                assertEquals(a.yaw(), b.yaw(), 0.001, name);
                assertEquals(a.pitch(), b.pitch(), 0.001, name);
            }
            if (a.leaning()) {
                assertEquals(a.lean(), b.lean(), 0.001, name);
            }
        }
    }

    @Test
    void everyPresetSurvivesTheTripAndItsCodeIsShort() {
        for (int index = 0; index < Presets.IDS.size(); index++) {
            String name = Presets.IDS.get(index);
            RidePlan plan = preset(index);
            String code = PlanCode.write(name, plan);
            assertNotNull(code, name);
            assertTrue(code.length() < 8000, name + " takes " + code.length());
            assertTrue(code.matches("NC1-[A-Za-z0-9_-]+"), name);
            PlanCode.Shared read = PlanCode.read(code);
            assertNotNull(read, name);
            assertEquals(name, read.name());
            same(PlanMoves.home(plan), read.plan(), name);
            assertEquals(code, PlanCode.write(name, read.plan()), name);
            // A place in the world is nobody's business.
            assertEquals(code, PlanCode.write(name, PlanMoves.shifted(plan, new Vec(512, 3, -77))), name);
        }
    }

    @Test
    void aReadPresetStillRuns() {
        for (int index = 0; index < Presets.IDS.size(); index++) {
            RidePlan plan = PlanCode.read(PlanCode.write("", preset(index))).plan();
            for (float yaw : new float[] {0, 90, 180, -90}) {
                RidePlan placed = PlanMoves.placed(plan, AT, yaw);
                PlanReport report = PlanReport.of(placed, 1);
                assertTrue(report.problems().isEmpty(), Presets.IDS.get(index) + " " + report.problems());
            }
        }
    }

    @Test
    void everythingAboutAPlanIsKept() {
        List<TrackNode> nodes = List.of(TrackNode.free(new Vec(0.5, 0.5, 0.5), Section.STATION),
                new TrackNode(new Vec(9.25, 12.0625, -3.5), true, -179.5F, 720.25F, true, -45.5F, Section.TURNTABLE, -90),
                new TrackNode(new Vec(20.5, 0.5, 8), false, 0, 0, true, 0, Section.BRAKE, 40));
        RidePlan plan = new RidePlan(nodes, true, List.of(Part.STATION, Part.SPUR, Part.LOOP), 3, false,
                new Livery(Family.WING, 16, 1, 7), 4);
        PlanCode.Shared read = PlanCode.read(PlanCode.write("Night Owl", plan));
        assertEquals("Night Owl", read.name());
        same(PlanMoves.home(plan), read.plan(), "all");
    }

    @Test
    void theBiggestPlansStillFit() {
        List<TrackNode> nodes = new ArrayList<>();
        Random random = new Random(1);
        for (int i = 0; i < PlanCode.MOST_NODES; i++) {
            nodes.add(new TrackNode(new Vec(i * 3 + random.nextDouble(), random.nextDouble(), random.nextDouble()), true,
                    random.nextFloat() * 180, random.nextFloat() * 90, true, random.nextFloat() * 90, Section.TRACK));
        }
        String code = PlanCode.write("", RidePlan.of(nodes, false, 1, Livery.PLAIN));
        assertNotNull(code);
        assertTrue(code.length() <= PlanCode.LONGEST);
        nodes.add(TrackNode.free(new Vec(3010, 0, 0), Section.TRACK));
        assertNull(PlanCode.write("", RidePlan.of(nodes, false, 1, Livery.PLAIN)));
        assertNull(PlanCode.write("", RidePlan.of(List.of(), false, 1, Livery.PLAIN)));
    }

    @Test
    void whatIsNoCodeIsNoPlan() {
        String good = PlanCode.write("x", preset(0));
        for (String bad : new String[] {null, "", "NC1", "NC1-", "NC1-!!!!", "NC2-" + good.substring(4), good + "A",
            good + "AAAA", good.substring(0, good.length() - 8), " " + good, "NC1-" + "A".repeat(5000),
            "NC1-" + "A".repeat(100_000)}) {
            assertNull(PlanCode.read(bad), String.valueOf(bad));
        }
        assertNotNull(PlanCode.read(PlanCode.tidy("  " + good.substring(0, 40) + "\r\n " + good.substring(40) + "\n")));
        assertEquals("", PlanCode.tidy(null));
        assertEquals("", PlanCode.tidy("a".repeat(1_000_000)));
    }

    @Test
    void aChangedCodeNeverBreaksAnything() {
        String good = PlanCode.write("x", preset(1));
        Random random = new Random(7);
        for (int i = 0; i < 3000; i++) {
            char[] letters = good.toCharArray();
            letters[4 + random.nextInt(letters.length - 4)] = "ABCxyz019-_".charAt(random.nextInt(11));
            PlanCode.read(new String(letters));
        }
        for (int i = 0; i < 20_000; i++) {
            byte[] raw = new byte[random.nextInt(60)];
            random.nextBytes(raw);
            PlanCode.Shared read = PlanCode.read(code(raw));
            assertTrue(read == null || !read.plan().nodes().isEmpty());
        }
    }

    @Test
    void aPlanThatWouldBeTooMuchIsRefused() {
        // No name, no flags, steel, one car, one train, one node: a sound start for the bad ones.
        assertNotNull(PlanCode.read(code(new byte[] {0, 0, 0, 0, 0, 0, 1, 1, 1, 0, 1, 0, 0, 0, 0})));
        // No nodes, more nodes than allowed, more nodes than there are.
        assertNull(PlanCode.read(code(new byte[] {0, 0, 0, 0, 0, 0, 1, 1, 0})));
        assertNull(PlanCode.read(code(new byte[] {0, 0, 0, 0, 0, 0, 1, 1, (byte) 0xE9, 7})));
        assertNull(PlanCode.read(code(new byte[] {0, 0, 0, 0, 0, 0, 1, 1, 2, 0, 1, 0, 0, 0, 0})));
        // A family, a paint, a section and a card nobody knows.
        assertNull(PlanCode.read(code(new byte[] {0, 0, 99, 0, 0, 0, 1, 1, 1, 0, 1, 0, 0, 0, 0})));
        assertNull(PlanCode.read(code(new byte[] {0, 0, 0, 17, 0, 0, 1, 1, 1, 0, 1, 0, 0, 0, 0})));
        assertNull(PlanCode.read(code(new byte[] {0, 0, 0, 0, 0, 0, 1, 1, 1, 0, 100, 0, 0, 0, 0})));
        assertNull(PlanCode.read(code(new byte[] {0, 0, 0, 0, 0, 0, 1, 1, 1, 0, 1, 100, 0, 0, 0})));
        // Something behind the end, a name longer than the code, a place at the end of the world, an endless number.
        assertNull(PlanCode.read(code(new byte[] {0, 0, 0, 0, 0, 0, 1, 1, 1, 0, 1, 0, 0, 0, 0, 0})));
        assertNull(PlanCode.read(code(new byte[] {100, 'a'})));
        byte far = (byte) 0xFF;
        assertNull(PlanCode.read(code(new byte[] {0, 0, 0, 0, 0, 0, 1, 1, 1, 0, 1, 0, far, far, far, far, 127, 0, 0})));
        byte[] endless = new byte[30];
        Arrays.fill(endless, far);
        assertNull(PlanCode.read(code(endless)));
        // Few letters that unpack to very much.
        String bomb = code(new byte[8_000_000]);
        assertTrue(bomb.length() < PlanCode.LONGEST);
        assertNull(PlanCode.read(bomb));
    }

    @Test
    void trackLongerThanARideMayBeIsRefused() {
        List<TrackNode> nodes = new ArrayList<>();
        for (int i = 0; i < 10; i++) {
            nodes.add(TrackNode.free(new Vec(i % 2 * 500, i, 0), Section.TRACK));
        }
        assertNull(PlanCode.write("", RidePlan.of(nodes, false, 1, Livery.PLAIN)));
        assertNotNull(PlanCode.write("", RidePlan.of(nodes.subList(0, 7), false, 1, Livery.PLAIN)));
    }

    @Test
    void aNameIsOneLineOfPlainText() {
        assertEquals("Red Comet", PlanCode.name("  \u00A7cRed \n\t Comet\u202E\u0007 "));
        assertEquals("", PlanCode.name(null));
        assertEquals("", PlanCode.name("\u00A7"));
        assertEquals(PlanCode.NAME_LENGTH, PlanCode.name("x".repeat(500)).length());
        String rockets = PlanCode.name("a" + "\uD83D\uDE80".repeat(40));
        assertTrue(rockets.length() <= PlanCode.NAME_LENGTH);
        assertFalse(Character.isHighSurrogate(rockets.charAt(rockets.length() - 1)));
        assertEquals(rockets, PlanCode.read(PlanCode.write(rockets, preset(0))).name());
    }
}
