package za.co.neroland.nerocoasters.client.mesh;

/** The colours a ride can be painted in, and what is made of them. */
public final class Paint {

    /** In the order of Minecraft's dyes. */
    private static final int[] DYES = {0xFFF6F9F9, 0xFFF9801D, 0xFFC74EBD, 0xFF3AB3DA, 0xFFFED83D, 0xFF80C71F, 0xFFF38BAA,
            0xFF535B5E, 0xFF9D9D97, 0xFF169C9C, 0xFF8932B8, 0xFF3C44AA, 0xFF835432, 0xFF5E7C16, 0xFFB02E26, 0xFF2A2A30};

    private Paint() {
    }

    /** The colour of paint number {@code paint} of a livery: a dye's number plus one, or 0 for {@code own}. */
    public static int of(int paint, int own) {
        return paint > 0 && paint <= DYES.length ? DYES[paint - 1] : own;
    }

    /** The same colour, darker below 1 and lighter above it. */
    public static int shade(int colour, double much) {
        int out = colour >>> 24;
        for (int shift = 16; shift >= 0; shift -= 8) {
            out = out << 8 | (int) Math.max(0, Math.min(255, Math.round((colour >> shift & 0xFF) * much)));
        }
        return out;
    }
}
