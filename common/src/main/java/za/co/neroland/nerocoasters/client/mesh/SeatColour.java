package za.co.neroland.nerocoasters.client.mesh;

import za.co.neroland.nerocoasters.design.PlanReport;

/** The colour of a rider's weight in the seat: blue afloat, near white as at home, amber and then red pressed hard. */
public final class SeatColour {

    /** Track the train never reached. */
    public static final int UNREACHED = 0xFF7C828C;
    private static final int[] FROM = {0, 10, 25, 40, 50};
    private static final int[] COLOURS = {0xFF3F8CFF, 0xFFF1F4EA, 0xFFFFE08A, 0xFFFFA62B, 0xFFFF3B30};

    private SeatColour() {
    }

    /** @param tenths tenths of a rider's weight, or {@link PlanReport#UNREACHED} */
    public static int of(int tenths) {
        if (tenths == PlanReport.UNREACHED) {
            return UNREACHED;
        }
        if (tenths <= FROM[0]) {
            return COLOURS[0];
        }
        for (int i = 1; i < FROM.length; i++) {
            if (tenths <= FROM[i]) {
                return blend(COLOURS[i - 1], COLOURS[i], (double) (tenths - FROM[i - 1]) / (FROM[i] - FROM[i - 1]));
            }
        }
        return COLOURS[COLOURS.length - 1];
    }

    /** The colour at {@code s} blocks from the first node; {@code none} without any forces. */
    public static int at(short[] seat, double s, int none) {
        return seat.length == 0 ? none : of(seat[Math.max(0, Math.min(seat.length - 1, (int) s))]);
    }

    /** From {@code a} (0) to {@code b} (1), opaque. */
    public static int blend(int a, int b, double share) {
        int out = 0xFF;
        for (int shift = 16; shift >= 0; shift -= 8) {
            int from = a >> shift & 0xFF;
            int to = b >> shift & 0xFF;
            out = out << 8 | (int) Math.round(from + (to - from) * share);
        }
        return out;
    }
}
