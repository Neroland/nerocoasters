package za.co.neroland.nerocoasters.block;

import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.level.block.state.BlockState;

import za.co.neroland.nerocoasters.menu.FlatMenu;
import za.co.neroland.nerocoasters.registry.ModBlockEntities;

/** The parts in the base of a flat ride. */
public class FlatBaseBlockEntity extends PartsBlockEntity {

    public FlatBaseBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.FLAT_BASE.get(), pos, state);
    }

    @Override
    public Component getDisplayName() {
        return getBlockState().getBlock().getName();
    }

    @Override
    public AbstractContainerMenu createMenu(int id, Inventory inventory, Player player) {
        return new FlatMenu(id, inventory, this);
    }
}
