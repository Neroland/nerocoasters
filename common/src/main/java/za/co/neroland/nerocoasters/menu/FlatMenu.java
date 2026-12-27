package za.co.neroland.nerocoasters.menu;

import net.minecraft.world.Container;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.ItemStack;

import za.co.neroland.nerocoasters.block.FlatBaseBlockEntity;
import za.co.neroland.nerocoasters.registry.ModMenus;

/** The base of a flat ride: its parts, its size and its colours. */
public class FlatMenu extends AbstractContainerMenu {

    private final Container stock;

    /** The client's menu. */
    public FlatMenu(int containerId, Inventory inventory) {
        this(containerId, inventory, new SimpleContainer(FlatBaseBlockEntity.SLOTS));
    }

    public FlatMenu(int containerId, Inventory inventory, FlatBaseBlockEntity base) {
        this(containerId, inventory, (Container) base);
    }

    private FlatMenu(int containerId, Inventory inventory, Container stock) {
        super(ModMenus.FLAT.get(), containerId);
        this.stock = stock;
    }

    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        return ItemStack.EMPTY;
    }

    @Override
    public boolean stillValid(Player player) {
        return stock.stillValid(player);
    }
}
