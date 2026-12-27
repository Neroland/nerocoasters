package za.co.neroland.nerocoasters.command;

import java.util.ArrayList;
import java.util.List;

import net.minecraft.core.BlockPos;

import za.co.neroland.nerocoasters.design.Presets;
import za.co.neroland.nerocoasters.design.RidePlan;
import za.co.neroland.nerocoasters.ride.Family;
import za.co.neroland.nerocoasters.track.Section;
import za.co.neroland.nerocoasters.track.TrackNode;
import za.co.neroland.nerocoasters.track.Vec;

/** Where the gallery's rides run, from the block the player stood in. Pure, so a test can ride it. */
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

    /** Where the ride's designer stands. */
    static BlockPos designer(BlockPos first) {
        return first.offset(3, -1, -3);
    }

    /** Posts of one, two and three supports, to look at up close. */
    static List<BlockPos> posts(BlockPos first) {
        return pillars(first.offset(13, -1, -3));
    }

    /** Pieces of wooden trestle beside the posts, one, two and three high. */
    static List<BlockPos> trestles(BlockPos first) {
        return pillars(first.offset(17, -1, -3));
    }

    private static List<BlockPos> pillars(BlockPos from) {
        List<BlockPos> out = new ArrayList<>();
        for (int post = 0; post < 3; post++) {
            for (int up = 0; up <= post; up++) {
                out.add(from.offset(post, up, 0));
            }
        }
        return out;
    }

    /** The small ride of each family, in a row south of the big one. */
    public static List<TrackNode> family(Family family, int x, int y, int z) {
        return FamilyRow.ride(family, x - 45, y, z + 46);
    }

    /** The north-west corner of the {@link MovingRow}, south of the families. */
    static BlockPos moving(int x, int y, int z) {
        return new BlockPos(x - 45, y, z + 80);
    }

    /** The north-west corner of the {@link FlatRow}, south of the rides with moving track. */
    static BlockPos flats(int x, int y, int z) {
        return new BlockPos(x - 45, y, z + 102);
    }

    /** The ride that is still to be built, north of the first one. */
    public static RidePlan site(int x, int y, int z) {
        return Presets.of(Presets.IDS.indexOf("loop_and_screw"), new Vec(x + 14.5, y + 1.5, z - 15.5), 90);
    }

    static BlockPos siteDesigner(int x, int y, int z) {
        return new BlockPos(x + 6, y, z - 12);
    }

    private static TrackNode node(Vec from, int x, int y, int z, Section section) {
        return TrackNode.free(new Vec(from.x() + x, from.y() + y, from.z() + z), section);
    }
}
