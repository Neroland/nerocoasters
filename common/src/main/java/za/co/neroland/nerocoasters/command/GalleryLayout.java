package za.co.neroland.nerocoasters.command;

import java.util.List;

import net.minecraft.core.BlockPos;

import za.co.neroland.nerocoasters.track.Section;
import za.co.neroland.nerocoasters.track.TrackNode;
import za.co.neroland.nerocoasters.track.Vec;

/** Where the gallery's ride runs, from the block the player stood in. Pure, so a test can ride it. */
public final class GalleryLayout {

    /** How many cars the train has. */
    public static final int CARS = 4;

    private GalleryLayout() {
    }

    /** A gentle ride: a station, a chain lift, one drop, two hills and brakes, on 125 by 40 blocks. */
    public static List<TrackNode> ride(int x, int y, int z) {
        Vec from = new Vec(x + 0.5, y + 1.5, z + 4.5);
        return List.of(
                node(from, 0, 0, 0, Section.STATION),
                node(from, 20, 0, 0, Section.TRACK),
                node(from, 26, 1, 0, Section.LIFT),
                node(from, 54, 17, 0, Section.TRACK),
                node(from, 68, 18, 5, Section.TRACK),
                node(from, 74, 17, 18, Section.TRACK),
                node(from, 66, 14, 31, Section.TRACK),
                node(from, 36, 2, 36, Section.TRACK),
                node(from, 8, 9, 36, Section.TRACK),
                node(from, -20, 1, 36, Section.TRACK),
                node(from, -40, 5, 28, Section.TRACK),
                node(from, -46, 4, 13, Section.TRACK),
                node(from, -36, 1, 2, Section.BRAKE),
                node(from, -14, 0, 0, Section.TRACK));
    }

    /** Where the ride's machines stand, beside the station that starts at {@code first}. */
    static List<BlockPos> machines(BlockPos first) {
        return List.of(first.offset(6, -1, -3), first.offset(9, -1, -3), first.offset(10, -1, -3));
    }

    private static TrackNode node(Vec from, int x, int y, int z, Section section) {
        return TrackNode.free(new Vec(from.x() + x, from.y() + y, from.z() + z), section);
    }
}
