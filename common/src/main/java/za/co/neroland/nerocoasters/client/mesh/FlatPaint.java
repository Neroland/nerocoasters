package za.co.neroland.nerocoasters.client.mesh;

import za.co.neroland.nerocoasters.ride.Livery;

/**
 * The colours of a flat ride: its cabins take the paint of the cars and its steel that of the supports. Without a paint
 * every cabin has a colour of its own.
 *
 * @param cars     the number of a paint, or 0
 * @param supports the same
 */
record FlatPaint(int cars, int supports) {

    static final int WHITE = 0xFFF3F5F7;
    static final int WARM = 0xFFFFEAB4;
    static final int BRASS = 0xFFE8B64A;
    private static final int[] BRIGHT = {0xFFE5484D, 0xFF2F9BE8, 0xFFFFC233, 0xFF8A5CE6, 0xFF22B48C, 0xFFFF7F32};

    static FlatPaint of(Livery livery) {
        return new FlatPaint(livery.cars(), livery.supports());
    }

    /** The colour of cabin or mount {@code number}. */
    int cabin(int number) {
        return Paint.of(cars, BRIGHT[Math.floorMod(number, BRIGHT.length)]);
    }

    /** The main colour of the moving parts; {@code own} without a paint. */
    int main(int own) {
        return Paint.of(cars, own);
    }

    int steel(int own) {
        return Paint.of(supports, own);
    }
}
