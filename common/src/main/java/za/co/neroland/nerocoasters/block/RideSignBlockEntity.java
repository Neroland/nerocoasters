package za.co.neroland.nerocoasters.block;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

import za.co.neroland.nerocoasters.registry.ModBlockEntities;

/** What a Ride Sign shows, for its renderer. */
public class RideSignBlockEntity extends BlockEntity {

    public RideSignBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.RIDE_SIGN.get(), pos, state);
    }
}
