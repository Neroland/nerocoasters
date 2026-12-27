package za.co.neroland.nerocoasters.block;

import net.minecraft.world.level.block.FenceBlock;
import net.minecraft.world.level.block.state.BlockBehaviour;

/** A post with ropes to its neighbours, for the line in front of a ride. As high as any fence to walk against. */
public class QueueFenceBlock extends FenceBlock {

    public QueueFenceBlock(BlockBehaviour.Properties properties) {
        super(properties);
    }
}
