package za.co.neroland.nerocoasters.command;

import java.util.List;

import net.minecraft.core.BlockPos;

import za.co.neroland.nerocoasters.ride.Family;
import za.co.neroland.nerocoasters.track.Section;
import za.co.neroland.nerocoasters.track.TrackNode;
import za.co.neroland.nerocoasters.track.Vec;

/**
 * Three small rides that show every piece of track that moves a train or moves itself, for the gallery and the demo
 * world. Pure, so a test can ride them.
 */
public enum MovingRow {

    /** Launched up a dead end; the way home is backwards, over a booster. */
    LAUNCH("launch", Family.MAG, 2, 1, 6, 7),
    /** Three trains, a cable lift, a pause, a drop track and a block brake. */
    DROP("drop", Family.MINE_TRAIN, 2, 3, 46, 7),
    /** Two trains round a yard with a turntable and a transfer track. */
    YARD("yard", Family.SPINNER, 1, 2, 76, 3);

    /** The ground the three of them stand on: this many blocks along x, and along z. */
    public static final int WIDE = 96;
    public static final int LONG = 18;

    private final String id;
    private final Family family;
    private final int cars;
    private final int trains;
    private final int x;
    private final int z;

    MovingRow(String id, Family family, int cars, int trains, int x, int z) {
        this.id = id;
        this.family = family;
        this.cars = cars;
        this.trains = trains;
        this.x = x;
        this.z = z;
    }

    public String id() {
        return id;
    }

    public Family family() {
        return family;
    }

    public int cars() {
        return cars;
    }

    public int trains() {
        return trains;
    }

    /** The ride, for a row whose north-west corner is the block {@code atX}, {@code atY}, {@code atZ}. */
    public List<TrackNode> ride(int atX, int atY, int atZ) {
        Vec from = new Vec(atX + x + 0.5, atY + 1.5, atZ + z + 0.5);
        return switch (this) {
            case LAUNCH -> List.of(
                    node(from, 0, 0, 0, Section.STATION),
                    node(from, 7, 0, 0, Section.LAUNCH, 14),
                    node(from, 17, 0, 0, Section.TRACK),
                    node(from, 20, 0, 0, Section.TRACK).withDirection(true, -90, 0),
                    node(from, 31, 9, 0, Section.SPUR),
                    node(from, 9, 1, 6, Section.BOOSTER, 6),
                    node(from, 0, 1, 7, Section.BRAKE),
                    node(from, -5, 1, 4, Section.TRACK));
            case DROP -> List.of(
                    node(from, 0, 0, 0, Section.STATION),
                    node(from, 6, 0, 0, Section.CABLE, 9),
                    node(from, 18, 9, 0, Section.TRACK),
                    node(from, 23, 9, 4, Section.TRACK),
                    node(from, 19, 9, 8, Section.PAUSE, 2),
                    node(from, 14, 9, 8, Section.DROP, 6),
                    node(from, 8, 9, 8, Section.BOOSTER, 6),
                    node(from, 3, 2, 8, Section.BLOCK),
                    node(from, -2, 1, 7, Section.BRAKE),
                    node(from, -5, 1, 3, Section.TRACK));
            case YARD -> List.of(
                    node(from, 0, 0, 9, Section.STATION),
                    node(from, 0, 0, 4, Section.TRACK),
                    node(from, 4, 0, 0, Section.BRAKE),
                    node(from, 10, 0, 0, Section.TURNTABLE, 90),
                    node(from, 14, 0, 0, Section.TRACK),
                    node(from, 12, 0, 4, Section.TRANSFER),
                    node(from, 12, 0, 8, Section.BOOSTER, 5),
                    node(from, 8, 0, 12, Section.TRACK),
                    node(from, 4, 0, 12, Section.TRACK));
        };
    }

    /** Where the yard's Control Desk stands, to store a train with, from the row's north-west corner. */
    public static BlockPos desk(int atX, int atY, int atZ) {
        return new BlockPos(atX + YARD.x - 3, atY, atZ + YARD.z + 7);
    }

    /** Which of the three {@code nodes} are, wherever they stand; null when they are none of them. */
    static MovingRow of(List<TrackNode> nodes) {
        for (MovingRow row : values()) {
            BlockPos corner = row.corner(nodes);
            if (nodes.equals(row.ride(corner.getX(), corner.getY(), corner.getZ()))) {
                return row;
            }
        }
        return null;
    }

    /** The north-west corner of the row that this ride stands in as {@code nodes}. */
    BlockPos corner(List<TrackNode> nodes) {
        Vec first = ride(0, 0, 0).get(0).pos();
        Vec at = nodes.get(0).pos();
        return new BlockPos((int) Math.round(at.x() - first.x()), (int) Math.round(at.y() - first.y()),
                (int) Math.round(at.z() - first.z()));
    }

    private static TrackNode node(Vec from, int x, int y, int z, Section section) {
        return node(from, x, y, z, section, 0);
    }

    private static TrackNode node(Vec from, int x, int y, int z, Section section, int value) {
        return TrackNode.free(new Vec(from.x() + x, from.y() + y, from.z() + z), section).withSection(section, value);
    }
}
