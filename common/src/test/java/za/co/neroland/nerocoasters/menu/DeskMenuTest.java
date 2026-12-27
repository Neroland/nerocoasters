package za.co.neroland.nerocoasters.menu;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

import za.co.neroland.nerocoasters.physics.TestRun;
import za.co.neroland.nerocoasters.ride.Family;
import za.co.neroland.nerocoasters.ride.RideTrack;
import za.co.neroland.nerocoasters.ride.Traffic;
import za.co.neroland.nerocoasters.ride.TrainState;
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
}
