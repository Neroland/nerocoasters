package za.co.neroland.nerocoasters.block;

import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.level.block.state.BlockState;

import za.co.neroland.nerocoasters.menu.DesignerMenu;
import za.co.neroland.nerocoasters.registry.ModBlockEntities;

/** The parts in a Ride Designer. */
public class RideDesignerBlockEntity extends PartsBlockEntity {

    public RideDesignerBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.RIDE_DESIGNER.get(), pos, state);
    }

    @Override
    public Component getDisplayName() {
        return Component.translatable("block.nerocoasters.ride_designer");
    }

    @Override
    public AbstractContainerMenu createMenu(int id, Inventory inventory, Player player) {
        return new DesignerMenu(id, inventory, this);
    }
}
