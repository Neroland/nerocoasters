package za.co.neroland.nerocoasters.block;

import net.minecraft.world.item.DyeColor;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.EnumProperty;

/** A spotlight that shines while it has a signal. A dye changes its colour. */
public class ShowLightBlock extends EffectBlock {

    public static final EnumProperty<DyeColor> COLOR = EnumProperty.create("color", DyeColor.class);

    public ShowLightBlock(BlockBehaviour.Properties properties) {
        super(properties, Kind.LIGHT);
        registerDefaultState(defaultBlockState().setValue(COLOR, DyeColor.LIME));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        super.createBlockStateDefinition(builder);
        builder.add(COLOR);
    }
}
