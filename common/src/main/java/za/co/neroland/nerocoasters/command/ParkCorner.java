package za.co.neroland.nerocoasters.command;

import java.util.ArrayList;
import java.util.List;
import java.util.function.BiConsumer;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

import za.co.neroland.nerocoasters.block.MachineBlock;
import za.co.neroland.nerocoasters.registry.ModBlocks;

/**
 * A small park beside a station that runs east: a queue to the Entrance Gate, the Ride Sign, the Exit Gate and a Photo
 * Booth in one line, and past the station's end a Track Sensor wired to one of every effect, with a camera beside it.
 * Places are counted from the block under the first node, at the height a guest stands. The gallery and the demo world
 * both have one.
 */
public final class ParkCorner {

    /** What stands somewhere in the corner. */
    enum Part {
        ENTRANCE, EXIT, QUEUE, SIGN, BOOTH, WALL, WIRE, SENSOR, CAMERA, FOG, FLAME, CONFETTI, LIGHT, SPEAKER;

        Block block() {
            return switch (this) {
                case ENTRANCE -> ModBlocks.ENTRANCE_GATE.get();
                case EXIT -> ModBlocks.EXIT_GATE.get();
                case QUEUE -> ModBlocks.QUEUE_FENCE.get();
                case SIGN -> ModBlocks.RIDE_SIGN.get();
                case BOOTH -> ModBlocks.PHOTO_BOOTH.get();
                case WALL -> Blocks.POLISHED_DEEPSLATE;
                case WIRE -> Blocks.REDSTONE_WIRE;
                case SENSOR -> ModBlocks.TRACK_SENSOR.get();
                case CAMERA -> ModBlocks.RIDE_CAMERA.get();
                case FOG -> ModBlocks.FOG_JET.get();
                case FLAME -> ModBlocks.FLAME_JET.get();
                case CONFETTI -> ModBlocks.CONFETTI_CANNON.get();
                case LIGHT -> ModBlocks.SHOW_LIGHT.get();
                case SPEAKER -> ModBlocks.RIDE_SPEAKER.get();
            };
        }

        /** Gates, sign and booth look at the guests in the north, the sensor and the camera at the track. */
        private BlockState state() {
            BlockState plain = block().defaultBlockState();
            return switch (this) {
                case ENTRANCE, EXIT, SIGN, BOOTH -> plain.setValue(MachineBlock.FACING, Direction.NORTH);
                case SENSOR, CAMERA -> plain.setValue(MachineBlock.FACING, Direction.SOUTH);
                default -> plain;
            };
        }
    }

    /** One part and its place. */
    record Spot(Part part, int x, int y, int z) {

        BlockPos at(BlockPos base) {
            return base.offset(x, y, z);
        }
    }

    /** The line the gates stand in. */
    private static final int GATES = -5;
    /** The middle of the show past the station. */
    private static final int SHOW = 24;

    /** Every part; what another one stands on comes before it. */
    static final List<Spot> SPOTS = spots();

    private ParkCorner() {
    }

    private static List<Spot> spots() {
        List<Spot> out = new ArrayList<>();
        // the queue: in at its east end, west along the ropes and through the gate
        for (int x = 1; x <= 7; x++) {
            out.add(new Spot(x == 3 ? Part.ENTRANCE : Part.QUEUE, x, 0, GATES));
            if (x < 7) {
                out.add(new Spot(Part.QUEUE, x, 0, GATES - 2));
            }
        }
        out.add(new Spot(Part.QUEUE, 1, 0, GATES - 1));
        out.add(new Spot(Part.SIGN, 8, 0, GATES));
        out.add(new Spot(Part.EXIT, 9, 0, GATES));
        out.add(new Spot(Part.QUEUE, 10, 0, GATES));
        out.add(new Spot(Part.BOOTH, 12, 0, GATES));
        // the show: the sensor's signal runs along the top of a low wall, and every effect stands against that wall
        Part[] effects = {Part.FOG, Part.FLAME, Part.CONFETTI, Part.LIGHT, Part.SPEAKER};
        for (int i = 0; i < effects.length; i++) {
            int x = SHOW - 2 + i;
            out.add(new Spot(Part.WALL, x, 0, -4));
            out.add(new Spot(Part.WIRE, x, 1, -4));
            out.add(new Spot(effects[i], x, 0, -5));
        }
        out.add(new Spot(Part.WALL, SHOW, 0, -3));
        out.add(new Spot(Part.SENSOR, SHOW, 1, -3));
        out.add(new Spot(Part.WALL, SHOW - 2, 0, -3));
        out.add(new Spot(Part.CAMERA, SHOW - 2, 1, -3));
        return List.copyOf(out);
    }

    /** Places every part with {@code place}, then once more joined up with its neighbours. */
    public static void build(ServerLevel level, BlockPos base, BiConsumer<BlockPos, BlockState> place) {
        for (Spot spot : SPOTS) {
            place.accept(spot.at(base), spot.part().state());
        }
        for (Spot spot : SPOTS) {
            if (spot.part() == Part.QUEUE || spot.part() == Part.WIRE) {
                BlockPos pos = spot.at(base);
                place.accept(pos, Block.updateFromNeighbourShapes(level.getBlockState(pos), level, pos));
            }
        }
    }

    /** Takes away what still stands, the last one first so that nothing loses its footing. */
    static void clear(ServerLevel level, BlockPos base) {
        for (int i = SPOTS.size() - 1; i >= 0; i--) {
            BlockPos pos = SPOTS.get(i).at(base);
            if (level.getBlockState(pos).is(SPOTS.get(i).part().block())) {
                level.setBlock(pos, Blocks.AIR.defaultBlockState(), Block.UPDATE_ALL);
            }
        }
    }
}
