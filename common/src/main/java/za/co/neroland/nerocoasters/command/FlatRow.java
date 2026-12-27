package za.co.neroland.nerocoasters.command;

import java.util.function.BiConsumer;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

import za.co.neroland.nerocoasters.block.MachineBlock;
import za.co.neroland.nerocoasters.flat.Flat;
import za.co.neroland.nerocoasters.flat.FlatKind;
import za.co.neroland.nerocoasters.registry.ModBlocks;
import za.co.neroland.nerocoasters.ride.Dispatch;
import za.co.neroland.nerocoasters.ride.Ride;
import za.co.neroland.nerocoasters.ride.RideStore;
import za.co.neroland.nerocoasters.server.FlatWork;

/**
 * The four rides without a track, side by side at their smallest, each with a desk and a sign beside its base. They look
 * north, at the guests. The gallery has all of them, the demo world the ones there is room for.
 */
public final class FlatRow {

    /** The ground the four of them stand on: this many blocks along x, and along z. */
    public static final int WIDE = 66;
    public static final int LONG = 16;

    /** How far south of the row's edge the bases stand, which leaves the guests room in front. */
    private static final int FRONT = 3;
    private static final int BESIDE = 2;
    private static final int NORTH = 2;

    private FlatRow() {
    }

    /** One of them, for a row whose north-west corner is the block {@code x}, {@code y}, {@code z}. */
    public static Flat ride(FlatKind kind, int x, int y, int z) {
        int along = switch (kind) {
            case CAROUSEL -> 7;
            case SKY_WHEEL -> 23;
            case STAR_FLYER -> 42;
            case DROP_TOWER -> 58;
        };
        return at(kind, x + along, y, z + FRONT);
    }

    /** One of them with its base in this block. */
    public static Flat at(FlatKind kind, int x, int y, int z) {
        return new Flat(kind, 0, Ride.cell(new BlockPos(x, y, z)), NORTH);
    }

    static BlockPos desk(Flat flat) {
        return Ride.pos(flat.base()).east(BESIDE);
    }

    static BlockPos sign(Flat flat) {
        return Ride.pos(flat.base()).west(BESIDE);
    }

    /** Builds one with its desk and its sign, which {@code place} puts down. It runs without a stop. */
    public static void build(ServerLevel level, Flat flat, BiConsumer<BlockPos, BlockState> place) {
        Ride ride = FlatWork.show(level, flat.kind(), flat.size(), Ride.pos(flat.base()), Direction.NORTH);
        RideStore.get(level).setDispatch(ride, Dispatch.NON_STOP);
        place.accept(desk(flat), facing(ModBlocks.CONTROL_DESK.get()));
        place.accept(sign(flat), facing(ModBlocks.RIDE_SIGN.get()));
    }

    /** Takes the desk and the sign away again. */
    static void clear(ServerLevel level, Flat flat) {
        takeAway(level, desk(flat), ModBlocks.CONTROL_DESK.get());
        takeAway(level, sign(flat), ModBlocks.RIDE_SIGN.get());
    }

    private static void takeAway(ServerLevel level, BlockPos pos, Block block) {
        if (level.getBlockState(pos).is(block)) {
            level.setBlock(pos, Blocks.AIR.defaultBlockState(), Block.UPDATE_ALL);
        }
    }

    private static BlockState facing(Block block) {
        return block.defaultBlockState().setValue(MachineBlock.FACING, Direction.NORTH);
    }
}
