package za.co.neroland.nerocoasters.block;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;

import za.co.neroland.nerocoasters.registry.ModBlockEntities;
import za.co.neroland.nerocoasters.server.TrackEye;

/** What a Track Sensor and a Ride Camera know of the track they look at. Nothing of it is saved. */
public class TrackEyeBlockEntity extends BlockEntity {

    private static final int FLASH = 4;

    private final TrackEye eye = new TrackEye();
    private boolean passing;
    private int flash;
    private int reads;

    public TrackEyeBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.TRACK_EYE.get(), pos, state);
    }

    /** What a comparator reads: 1 to 15 for how fast the train over the point goes, 0 without one. */
    public int comparator() {
        return reads;
    }

    /** The ticker of a sensor. */
    static <T extends BlockEntity> BlockEntityTicker<T> sensor() {
        return (l, pos, state, entity) -> {
            if (entity instanceof TrackEyeBlockEntity eye && l instanceof ServerLevel server) {
                eye.sense(server, pos, state);
            }
        };
    }

    /** The ticker of a camera. */
    static <T extends BlockEntity> BlockEntityTicker<T> camera() {
        return (l, pos, state, entity) -> {
            if (entity instanceof TrackEyeBlockEntity eye && l instanceof ServerLevel server) {
                eye.watch(server, pos, state);
            }
        };
    }

    private void sense(ServerLevel server, BlockPos pos, BlockState state) {
        eye.look(server, pos);
        int train = eye.passing();
        int now = train < 0 ? 0 : TrackEye.strength(eye.speed(train));
        boolean changed = now != reads;
        reads = now;
        if (state.getValue(BlockStateProperties.POWERED) != train >= 0) {
            server.setBlock(pos, state.setValue(BlockStateProperties.POWERED, train >= 0), Block.UPDATE_ALL);
        }
        if (changed) {
            server.updateNeighbourForOutputSignal(pos, state.getBlock());
        }
    }

    private void watch(ServerLevel server, BlockPos pos, BlockState state) {
        eye.look(server, pos);
        int train = eye.passing();
        if (train >= 0 && !passing) {
            flash = FLASH;
            eye.shoot(server, train);
        }
        passing = train >= 0;
        boolean lit = flash > 0;
        flash = Math.max(0, flash - 1);
        if (state.getValue(BlockStateProperties.POWERED) != lit) {
            server.setBlock(pos, state.setValue(BlockStateProperties.POWERED, lit), Block.UPDATE_CLIENTS);
        }
    }
}
