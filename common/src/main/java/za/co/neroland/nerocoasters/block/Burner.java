package za.co.neroland.nerocoasters.block;

/** The fire in a Ride Generator: when it takes fuel and how much energy it makes. Pure. */
public final class Burner {

    /** Energy for every tick a fire burns. */
    public static final int MAKES = 80;
    /** Comparators read 0 to this. */
    private static final int FULL_SIGNAL = 15;

    private int left;
    private int total;

    /** Whether it would take a new piece of fuel: the fire is out and there is room for what a tick makes. */
    public boolean hungry(int stored, int capacity) {
        return left <= 0 && stored + MAKES <= capacity;
    }

    /** Lights fuel that burns for {@code ticks}. */
    public void light(int ticks) {
        left = Math.max(0, ticks);
        total = left;
    }

    /** One tick of fire; answers how much energy it made. */
    public int burn() {
        if (left <= 0) {
            return 0;
        }
        left--;
        return MAKES;
    }

    public boolean burning() {
        return left > 0;
    }

    public int left() {
        return left;
    }

    public int total() {
        return total;
    }

    /** Puts back a saved fire. */
    void restore(int savedLeft, int savedTotal) {
        left = Math.max(0, savedLeft);
        total = Math.max(left, savedTotal);
    }

    /** How much of the fire is left, in thousandths. */
    public int share() {
        return total <= 0 ? 0 : (int) (1000L * left / total);
    }

    /** The comparator signal for {@code stored} of {@code capacity}: 0 only when empty, 15 only when full. */
    public static int signal(int stored, int capacity) {
        return stored <= 0 ? 0 : 1 + (int) ((FULL_SIGNAL - 1L) * Math.min(stored, capacity) / capacity);
    }
}
