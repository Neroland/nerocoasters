package za.co.neroland.nerocoasters.flat;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import org.junit.jupiter.api.Test;

import za.co.neroland.nerocoasters.track.Cell;
import za.co.neroland.nerocoasters.track.Support;
import za.co.neroland.nerocoasters.track.Vec;

class FlatTest {

    private static final Cell BASE = new Cell(100, 64, -40);
    private static final double STEP = 0.05;

    private static List<Flat> all() {
        List<Flat> out = new ArrayList<>();
        for (FlatKind kind : FlatKind.values()) {
            for (int size = 0; size < FlatKind.SIZES; size++) {
                for (int front = 0; front < 4; front++) {
                    out.add(new Flat(kind, size, BASE, front));
                }
            }
        }
        return out;
    }

    @Test
    void everythingComesBackToWhereItStarted() {
        for (Flat flat : all()) {
            FlatProgram program = new FlatProgram(flat, 1, 5);
            for (int cabin = 0; cabin < flat.cabins(); cabin++) {
                FlatPlaces places = new FlatPlaces(program, cabin);
                for (int seat = 0; seat < places.seats(); seat++) {
                    Vec off = places.hip(program.seconds(), seat).minus(places.hip(0, seat));
                    assertEquals(0, off.length(), 0.02, flat + " cabin " + cabin);
                }
                assertTrue(flat.kind().flows() || places.open(0) && places.open(program.seconds()));
            }
        }
    }

    @Test
    void nothingJumps() {
        for (double gravity : new double[] {0.04, 0.4, 1, 1.6}) {
            for (Flat flat : all()) {
                FlatProgram program = new FlatProgram(flat, gravity, 77);
                FlatPlaces places = new FlatPlaces(program, 0);
                double speed = 0;
                for (double t = 0; t < program.seconds(); t += STEP) {
                    double next = places.hip(t + STEP, 0).minus(places.hip(t, 0)).length() / STEP;
                    if (t > 0) {
                        assertTrue(Math.abs(next - speed) / STEP < 32, flat + " at " + t + ": " + speed + " to " + next);
                    }
                    assertTrue(next < 45, flat + " goes " + next);
                    speed = next;
                }
            }
        }
    }

    @Test
    void guestsStayInsideWhatIsKeptClear() {
        for (Flat flat : all()) {
            Set<Cell> swept = new HashSet<>(flat.swept());
            FlatProgram program = new FlatProgram(flat, 1, 5);
            for (int cabin = 0; cabin < flat.cabins(); cabin++) {
                FlatPlaces places = new FlatPlaces(program, cabin);
                for (double t = 0; t <= program.seconds(); t += 0.25) {
                    for (int seat = 0; seat < places.seats(); seat++) {
                        Vec hip = places.hip(t, seat);
                        assertTrue(swept.contains(Cell.of(hip)), flat + " seat " + hip + " at " + t);
                        assertTrue(swept.contains(Cell.of(hip.plus(places.up(t).times(1.1)))), flat + " head at " + t);
                        assertTrue(hip.y() > flat.base().y() + 0.55, flat + " sits in the ground at " + t);
                    }
                }
            }
        }
    }

    @Test
    void theBaseIsOutsideAndThePostsAreInside() {
        for (Flat flat : all()) {
            assertFalse(flat.covers(flat.base()), flat.toString());
            Set<Cell> posts = new HashSet<>();
            for (Support support : flat.supports()) {
                posts.addAll(support.cells());
            }
            assertFalse(posts.contains(flat.base()));
            assertTrue(posts.size() >= 5, flat + " has " + posts.size());
            FlatProgram program = new FlatProgram(flat, 1, 0);
            for (int cabin = 0; cabin < flat.cabins(); cabin++) {
                FlatPlaces places = new FlatPlaces(program, cabin);
                for (double t = 0; t < program.seconds(); t += 0.1) {
                    for (int seat = 0; seat < places.seats(); seat++) {
                        assertFalse(posts.contains(Cell.of(places.hip(t, seat))), flat + " rides through a post at " + t);
                    }
                }
            }
        }
    }

    @Test
    void theDropIsAFreeFallThatTheMagnetsCatch() {
        Flat flat = new Flat(FlatKind.DROP_TOWER, 2, BASE, 0);
        FlatProgram program = new FlatProgram(flat, 1, 3);
        FlatPlaces places = new FlatPlaces(program, 0);
        double least = 9;
        double most = -9;
        double fastest = 0;
        for (double t = 0.1; t < program.seconds() - 0.1; t += STEP) {
            double press = places.press(t, 0, 9.81);
            least = Math.min(least, press);
            most = Math.max(most, press);
            fastest = Math.max(fastest, places.speed(t, 0));
        }
        assertEquals(0, least, 0.05);
        assertTrue(most > 3 && most < 4, "presses " + most);
        assertTrue(fastest > 24, "falls at " + fastest);
    }

    @Test
    void ticketsAreShortEnoughAndTheWheelLetsPeopleOn() {
        for (Flat flat : all()) {
            FlatProgram program = new FlatProgram(flat, 1, 199);
            assertTrue(program.seconds() > 12 && program.seconds() < 95, flat + " takes " + program.seconds());
            if (flat.kind().flows()) {
                FlatPlaces places = new FlatPlaces(program, 3);
                int open = 0;
                for (double t = 0; t < program.seconds(); t += STEP) {
                    open += places.open(t) ? 1 : 0;
                }
                assertTrue(open * STEP > 4 && open * STEP < 8, flat + " is open for " + open * STEP);
            }
        }
    }

    @Test
    void guestsLookWhereTheirSeatDoes() {
        for (Flat flat : all()) {
            FlatPlaces places = new FlatPlaces(new FlatProgram(flat, 1, 5), 1);
            for (double t = 0; t < 20; t += 1.7) {
                for (int seat = 0; seat < places.seats(); seat++) {
                    Vec looks = Flat.direction(places.heading(t, seat));
                    Vec faces = places.facing(t, seat);
                    Vec level = new Vec(faces.x(), 0, faces.z()).unit();
                    assertEquals(1, looks.dot(level), 1e-6, flat + " seat " + seat);
                }
            }
        }
    }

    private static FlatClock run(FlatProgram program, double until) {
        FlatClock clock = new FlatClock();
        clock.start();
        while (clock.time < until) {
            clock.tick(true, program);
        }
        return clock;
    }

    @Test
    void withoutPowerEverythingComesToRest() {
        for (Flat flat : all()) {
            FlatProgram program = new FlatProgram(flat, 1, 5);
            for (double t = 0; t < program.seconds(); t += 1.7) {
                FlatClock clock = run(program, t);
                for (int i = 0; i < 400; i++) {
                    clock.tick(false, program);
                }
                assertEquals(0, clock.rate, flat + " cut at " + t);
                assertFalse(program.falling(clock.time), flat + " hangs in its fall, cut at " + t);
            }
        }
    }

    @Test
    void aFallIsAlwaysCaught() {
        for (int size = 0; size < FlatKind.SIZES; size++) {
            for (double gravity : new double[] {0.1, 1, 1.6}) {
                FlatProgram program = new FlatProgram(new Flat(FlatKind.DROP_TOWER, size, BASE, 0), gravity, 9);
                FlatClock clock = new FlatClock();
                clock.start();
                while (!program.falling(clock.time)) {
                    clock.tick(true, program);
                }
                while (program.falling(clock.time)) {
                    clock.tick(false, program);
                    assertEquals(1, clock.rate, "nothing holds it up");
                }
                assertTrue(program.height(clock.time) < 1.6, "caught at " + program.height(clock.time));
            }
        }
    }

    @Test
    void aWheelGoesOnAndOn() {
        FlatProgram program = new FlatProgram(new Flat(FlatKind.SKY_WHEEL, 0, BASE, 0), 1, 0);
        FlatClock clock = new FlatClock();
        for (int i = 0; i < 3 * 20 * program.seconds(); i++) {
            clock.tick(true, program);
            assertTrue(clock.time >= 0 && clock.time < program.seconds());
        }
        assertEquals(1, clock.rate, 1e-9);
    }
}
