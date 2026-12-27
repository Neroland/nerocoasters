package za.co.neroland.nerocoasters.block;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

import za.co.neroland.nerocoasters.registry.ModBlockEntities;

/** What a Track Sensor and a Ride Camera know of the track they look at. */
public class TrackEyeBlockEntity extends BlockEntity {

    public TrackEyeBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.TRACK_EYE.get(), pos, state);
    }
}
