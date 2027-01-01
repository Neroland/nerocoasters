package za.co.neroland.nerocoasters.menu;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.UUID;

import org.junit.jupiter.api.Test;

import za.co.neroland.nerocoasters.flat.Flat;
import za.co.neroland.nerocoasters.flat.FlatKind;
import za.co.neroland.nerocoasters.physics.TestRun;
import za.co.neroland.nerocoasters.ride.Family;
import za.co.neroland.nerocoasters.ride.Livery;
import za.co.neroland.nerocoasters.ride.Park;
import za.co.neroland.nerocoasters.ride.RideTrack;
import za.co.neroland.nerocoasters.ride.Traffic;
import za.co.neroland.nerocoasters.ride.TrainState;
import za.co.neroland.nerocoasters.track.Cell;
import za.co.neroland.nerocoasters.track.Section;
import za.co.neroland.nerocoasters.track.TestTracks;

class DeskMenuTest {

    @Test
    void bigNumbersSurviveTheTripInTwoShorts() {
        for (long value : new long[] {0, 1, 32_767, 32_768, 40_000, 65_535, 65_536, 1_000_000, Integer.MAX_VALUE}) {
            assertEquals(value, Halves.join((short) Halves.low(value), (short) Halves.high(value)));
        }
        assertEquals(Integer.MAX_VALUE, Halves.join(Halves.low(Long.MAX_VALUE), Halves.high(Long.MAX_VALUE)));
        assertEquals(0, Halves.join(Halves.low(-3), Halves.high(-3)));
    }

    @Test
    void readingsAreRoundedAndCutToAShort() {
        assertEquals(226, Halves.one(22.61, 10));
        assertEquals(-150, Halves.one(-1.5, 100));
        assertEquals(Short.MAX_VALUE, Halves.one(1e9, 10));
        assertEquals(Short.MIN_VALUE, Halves.one(-1e9, 10));
    }

    @Test
    void theFactsComeFromATestRunThatCameBack() {
        int[] out = new int[DeskMenu.DATA];
        DeskMenu.measured(out, new TestRun(true, Double.NaN, 61.4, 21.96, 3.217, -0.4, 1.1, 2.5, new float[0]));
        assertEquals(1, out[DeskMenu.TESTED]);
        assertEquals(61, out[DeskMenu.SECONDS]);
        assertEquals(220, out[DeskMenu.TOP_SPEED]);
        assertEquals(322, out[DeskMenu.HARDEST]);
        int[] none = new int[DeskMenu.DATA];
        DeskMenu.measured(none, null);
        DeskMenu.measured(none, new TestRun(false, 80, 30, 9, 2, 0, 1, 0, new float[0]));
        assertArrayEquals(new int[DeskMenu.DATA], none);
    }

    @Test
    void blocksAndTrainsFitANumberEach() {
        for (Section section : Section.values()) {
            for (double at : new double[] {0, 40, 80}) {
                int sent = DeskTrains.block(at, 80, section);
                assertEquals(new DeskTrains.Block((int) (at / 80 * DeskTrains.LAP), section), DeskTrains.block(sent));
                assertTrue(sent >= 0 && sent <= Short.MAX_VALUE);
            }
        }
        for (TrainState state : TrainState.values()) {
            int sent = DeskTrains.train(state, 15, 79.99, 80);
            assertEquals(new DeskTrains.Train(state, 16, 995), DeskTrains.train(sent));
            assertTrue(sent > 0 && sent <= Short.MAX_VALUE);
            assertEquals(new DeskTrains.Train(state, 1, 500), DeskTrains.train(DeskTrains.train(state, 0, 40, 80)));
        }
    }

    @Test
    void theLineShowsEveryBlockAndTrain() {
        RideTrack track = RideTrack.of(TestTracks.dropRide(), true, Family.STEEL.forces(1, 2));
        int[] out = new int[DeskMenu.DATA];
        DeskTrains.read(out, track, new Traffic(track, 2, 0));
        assertEquals(track.holds().size(), out[DeskMenu.BLOCK_COUNT]);
        assertEquals(0, out[DeskMenu.TRANSFER]);
        assertTrue(out[DeskMenu.TRAIN] != 0 && out[DeskMenu.TRAIN + 1] != 0);
        assertEquals(0, out[DeskMenu.TRAIN + 2]);
        assertTrue(DeskTrains.train(out[DeskMenu.TRAIN]).block() != DeskTrains.train(out[DeskMenu.TRAIN + 1]).block());
        int[] still = new int[DeskMenu.DATA];
        DeskTrains.read(still, track, null);
        assertEquals(0, still[DeskMenu.TRAIN]);
    }

    @Test
    void onlySoManyPressesASecondCount() {
        ClickLimit clicks = new ClickLimit();
        long start = -5_000_000_000L;
        for (int i = 0; i < ClickLimit.A_SECOND; i++) {
            assertTrue(clicks.allows(start + i));
        }
        assertFalse(clicks.allows(start + 999_999_999L));
        assertTrue(clicks.allows(start + 1_000_000_000L));
    }

    @Test
    void everyStepHasItsButton() {
        assertFalse(DeskMenu.runs(DeskMenu.BUTTON_PAYEE));
        for (int step : DeskMenu.PRICE_STEPS) {
            int button = DeskMenu.price(step);
            assertTrue(DeskMenu.runs(button));
            assertEquals(500 + step, DeskMenu.stepped(button, 500, DeskMenu.BUTTON_PRICE, DeskMenu.PRICE_STEPS, 0, 1000));
            assertEquals(60, DeskMenu.stepped(button, 60, DeskMenu.BUTTON_EVERY, DeskMenu.EVERY_STEPS, Park.SHORTEST,
                    Park.LONGEST));
        }
        for (int step : DeskMenu.PRICE_STEPS) {
            int button = DeskMenu.photoPrice(step);
            assertTrue(DeskMenu.runs(button) && !DeskMenu.coasterOnly(button));
            assertEquals(500 + step,
                    DeskMenu.stepped(button, 500, DeskMenu.BUTTON_PHOTO_PRICE, DeskMenu.PRICE_STEPS, 0, 1000));
        }
        for (int step : DeskMenu.EVERY_STEPS) {
            int button = DeskMenu.every(step);
            assertTrue(DeskMenu.runs(button));
            assertEquals(60 + step, DeskMenu.stepped(button, 60, DeskMenu.BUTTON_EVERY, DeskMenu.EVERY_STEPS, Park.SHORTEST,
                    Park.LONGEST));
        }
        assertEquals(-1, DeskMenu.price(7));
        assertEquals(-1, DeskMenu.every(0));
    }

    @Test
    void stepsStopAtTheEnds() {
        assertEquals(0, DeskMenu.stepped(DeskMenu.price(-100), 30, DeskMenu.BUTTON_PRICE, DeskMenu.PRICE_STEPS, 0, 50));
        assertEquals(50, DeskMenu.stepped(DeskMenu.price(100), 30, DeskMenu.BUTTON_PRICE, DeskMenu.PRICE_STEPS, 0, 50));
        assertEquals(Park.SHORTEST, DeskMenu.stepped(DeskMenu.every(-30), 20, DeskMenu.BUTTON_EVERY, DeskMenu.EVERY_STEPS,
                Park.SHORTEST, Park.LONGEST));
        assertEquals(Park.LONGEST, DeskMenu.stepped(DeskMenu.every(30), Park.LONGEST - 5, DeskMenu.BUTTON_EVERY,
                DeskMenu.EVERY_STEPS, Park.SHORTEST, Park.LONGEST));
    }

    @Test
    void operatorsRunTheRideButDoNotChangeIt() {
        for (int button : new int[] {DeskMenu.BUTTON_SEND, DeskMenu.BUTTON_OPEN, DeskMenu.BUTTON_STOP,
                DeskMenu.BUTTON_DISPATCH, DeskMenu.BUTTON_STORE, DeskMenu.BUTTON_BRING_BACK, DeskMenu.BUTTON_MOBS}) {
            assertTrue(DeskMenu.runs(button));
        }
        for (int button : new int[] {DeskMenu.BUTTON_TAKE_CAR, DeskMenu.BUTTON_FEWER_TRAINS, DeskMenu.BUTTON_MORE_TRAINS,
                DeskMenu.BUTTON_PAINT, DeskMenu.BUTTON_REMOVE, DeskMenu.BUTTON_ADD, DeskMenu.BUTTON_MUSIC,
                DeskMenu.BUTTON_COPY, 255}) {
            assertFalse(DeskMenu.runs(button));
        }
    }

    @Test
    void theButtonsDoNotOverlapAndFitAByte() {
        assertTrue(DeskMenu.BUTTON_PAINT + Livery.Coat.values().length * Livery.PAINTS <= DeskMenu.BUTTON_PRICE);
        assertTrue(DeskMenu.BUTTON_PRICE + DeskMenu.PRICE_STEPS.length <= DeskMenu.BUTTON_EVERY);
        assertTrue(DeskMenu.BUTTON_EVERY + DeskMenu.EVERY_STEPS.length <= DeskMenu.BUTTON_MOBS);
        assertTrue(DeskMenu.BUTTON_MOBS < DeskMenu.BUTTON_PHOTO_PRICE);
        assertTrue(DeskMenu.BUTTON_PHOTO_PRICE + DeskMenu.PRICE_STEPS.length <= DeskMenu.BUTTON_MUSIC);
        assertTrue(DeskMenu.BUTTON_COPY < DeskMenu.BUTTON_REMOVE);
        assertTrue(DeskMenu.BUTTON_ADD + DeskPeople.MOST <= 256);
    }

    @Test
    void aFlatRideHasNoCarsTrainsOrTrack() {
        for (int button : new int[] {DeskMenu.BUTTON_TAKE_CAR, DeskMenu.BUTTON_FEWER_TRAINS, DeskMenu.BUTTON_MORE_TRAINS,
                DeskMenu.BUTTON_STORE, DeskMenu.BUTTON_BRING_BACK, DeskMenu.BUTTON_PAINT,
                DeskMenu.BUTTON_PAINT + Livery.PAINTS - 1}) {
            assertTrue(DeskMenu.coasterOnly(button));
        }
        for (int button : new int[] {DeskMenu.BUTTON_SEND, DeskMenu.BUTTON_OPEN, DeskMenu.BUTTON_STOP,
                DeskMenu.BUTTON_DISPATCH, DeskMenu.BUTTON_PAINT + Livery.PAINTS, DeskMenu.BUTTON_PRICE,
                DeskMenu.BUTTON_EVERY, DeskMenu.BUTTON_MOBS, DeskMenu.BUTTON_REMOVE, DeskMenu.BUTTON_ADD}) {
            assertFalse(DeskMenu.coasterOnly(button));
        }
    }

    @Test
    void theDeskKnowsEveryKindOfFlatRide() {
        for (FlatKind kind : FlatKind.values()) {
            int[] out = new int[DeskMenu.DATA];
            DeskMenu.flat(out, new Flat(kind, 2, new Cell(0, 64, 0), 1));
            assertEquals(kind, FlatKind.byNumber(out[DeskMenu.FLAT] - 1));
            assertEquals(2, out[DeskMenu.FLAT_SIZE]);
        }
    }

    @Test
    void aPlayerKeepsTheirNumber() {
        DeskPeople people = new DeskPeople();
        for (int i = 0; i < DeskPeople.MOST; i++) {
            assertEquals(i, people.number(new UUID(1, i)));
        }
        assertEquals(-1, people.number(new UUID(2, 0)));
        assertEquals(5, people.number(new UUID(1, 5)));
    }
}
