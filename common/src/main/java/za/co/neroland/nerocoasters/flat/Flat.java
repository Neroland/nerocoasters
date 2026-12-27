package za.co.neroland.nerocoasters.flat;

import java.util.ArrayList;
import java.util.List;

import za.co.neroland.nerocoasters.ride.Family;
import za.co.neroland.nerocoasters.track.Cell;
import za.co.neroland.nerocoasters.track.Support;
import za.co.neroland.nerocoasters.track.Vec;

/**
 * One flat ride as it stands: what it is, how big, and where. Its base block stands at its front edge and looks at the
 * guests; the ride is behind it. Plain Java, immutable.
 *
 * @param size  0 to 2
 * @param base  the block of its base
 * @param front where the base looks, Minecraft's way round: 0 south, 1 west, 2 north, 3 east
 */
public record Flat(FlatKind kind, int size, Cell base, int front) {

    /** How long the chains of a Star Flyer are, by size, and how far they lean out at full speed. */
    static final double[] CHAIN = {4, 5, 6};
    static final double LEAN = Math.toRadians(48);
    /** How high the chains hang over the ground before it rises, on top of their length. */
    static final double CHAIR = 1.1;
    /** Where the four posts of a mast stand, and those of a wheel. */
    private static final int MAST = 1;
    private static final int LEGS = 2;

    public Flat {
        size = Math.max(0, Math.min(FlatKind.SIZES - 1, size));
        front = Math.floorMod(front, 4);
    }

    public Flat sized(int next) {
        return new Flat(kind, next, base, front);
    }

    /** The flat direction at {@code degrees}, Minecraft's way round. */
    public static Vec direction(double degrees) {
        double a = Math.toRadians(degrees);
        return new Vec(-Math.sin(a), 0, Math.cos(a));
    }

    /** Towards the guests. */
    public Vec ahead() {
        return switch (front) {
            case 0 -> new Vec(0, 0, 1);
            case 1 -> new Vec(-1, 0, 0);
            case 2 -> new Vec(0, 0, -1);
            default -> new Vec(1, 0, 0);
        };
    }

    /** To the left of somebody who looks {@link #ahead}. */
    public Vec left() {
        return Vec.UP.cross(ahead());
    }

    public double reach() {
        return kind.reach(size);
    }

    public double height() {
        return kind.height(size);
    }

    public int cabins() {
        return kind.cabins(size);
    }

    /** How many guests it takes at once. */
    public int guests() {
        return cabins() * kind.seats().size();
    }

    /** How far behind its base its middle is, in blocks. */
    public int back() {
        return switch (kind) {
            case SKY_WHEEL -> 4;
            case DROP_TOWER -> 5;
            case STAR_FLYER -> (int) Math.ceil(reach() + 2);
            case CAROUSEL -> (int) reach() + 2;
        };
    }

    /** The middle of the ride, on the ground. */
    public Vec middle() {
        return new Vec(base.x() + 0.5, base.y(), base.z() + 0.5).minus(ahead().times(back()));
    }

    /** What stands: posts of ordinary supports, laid block by block. */
    public List<Support> supports() {
        Vec m = middle();
        int bottom = base.y();
        double top = bottom + height();
        List<Support> out = new ArrayList<>();
        if (kind == FlatKind.CAROUSEL) {
            out.add(new Support(m.x(), m.z(), bottom, top));
            return List.copyOf(out);
        }
        for (int side = -1; side <= 1; side += 2) {
            for (int row = -1; row <= 1; row += 2) {
                if (kind == FlatKind.SKY_WHEEL) {
                    Vec post = m.plus(ahead().times(LEGS * side)).plus(left().times(LEGS * row));
                    Vec hub = m.plus(ahead().times(LEGS * side));
                    out.add(new Support(post.x(), post.z(), bottom, top, hub.x(), hub.z()));
                } else {
                    out.add(new Support(m.x() + MAST * side, m.z() + MAST * row, bottom, top));
                }
            }
        }
        return List.copyOf(out);
    }

    /** The blocks its posts take up. */
    public List<Cell> frame() {
        return supports().stream().flatMap(post -> post.cells().stream()).distinct().toList();
    }

    /** Whether the moving parts of the ride or its guests may pass through {@code cell}, so nothing else can be there. */
    public boolean covers(Cell cell) {
        Vec m = middle();
        Vec at = cell.middle().minus(m);
        double y = at.y();
        if (y < 0) {
            return false;
        }
        if (kind == FlatKind.SKY_WHEEL) {
            double beside = at.dot(left());
            double up = y - height();
            // The cabins hang under the rim, so what they sweep is the wheel and the same wheel lower down.
            double low = up + 2.2;
            double round = reach() + 1.6;
            return Math.abs(at.dot(ahead())) < 1.9 && (beside * beside + up * up < round * round
                    || beside * beside + low * low < round * round || Math.abs(beside) < round && up < 0 && low > 0);
        }
        double r = Math.sqrt(at.x() * at.x() + at.z() * at.z());
        return switch (kind) {
            case DROP_TOWER -> r < 4.2 && y < height() + 1;
            case CAROUSEL -> r < reach() + 1.2 && y < height() + 2;
            default -> r < reach() + 1.5 && y < height() + 2
                    || y > 4 && y < height() + 1 && r < reach() + CHAIN[size] * Math.sin(LEAN) + 1.6;
        };
    }

    /** The lowest and the highest corner of everything it covers. */
    public Vec[] box() {
        Vec m = middle();
        double round = switch (kind) {
            case SKY_WHEEL -> reach() + 1.6;
            case DROP_TOWER -> 4.2;
            case CAROUSEL -> reach() + 1.2;
            case STAR_FLYER -> reach() + CHAIN[size] * Math.sin(LEAN) + 1.6;
        };
        double deep = kind == FlatKind.SKY_WHEEL ? LEGS + 0.5 : round;
        Vec side = left().times(round).plus(ahead().times(deep));
        double x = Math.abs(side.x());
        double z = Math.abs(side.z());
        double top = kind == FlatKind.SKY_WHEEL ? height() + reach() + 1.6 : height() + 3;
        Vec low = new Vec(Math.min(m.x() - x, base.x()), base.y(), Math.min(m.z() - z, base.z()));
        return new Vec[] {low, new Vec(Math.max(m.x() + x, base.x() + 1), base.y() + top, Math.max(m.z() + z, base.z() + 1))};
    }

    /** Every block it {@link #covers}. */
    public List<Cell> swept() {
        Vec[] box = box();
        Cell low = Cell.of(box[0]);
        Cell high = Cell.of(box[1]);
        List<Cell> out = new ArrayList<>();
        for (int y = low.y(); y <= high.y(); y++) {
            for (int x = low.x(); x <= high.x(); x++) {
                for (int z = low.z(); z <= high.z(); z++) {
                    Cell cell = new Cell(x, y, z);
                    if (covers(cell)) {
                        out.add(cell);
                    }
                }
            }
        }
        return out;
    }

    /** What its posts are made of and how they are painted come with the ride's livery, which is of this family. */
    public static final Family FAMILY = Family.STEEL;
}
