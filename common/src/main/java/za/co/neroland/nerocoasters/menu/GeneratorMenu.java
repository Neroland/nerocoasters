package za.co.neroland.nerocoasters.menu;

import net.minecraft.world.Container;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.inventory.SimpleContainerData;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;

import za.co.neroland.nerocoasters.block.RideGeneratorBlockEntity;
import za.co.neroland.nerocoasters.registry.ModMenus;

/** A Ride Generator's fuel slot, with its fire and energy synced as menu data. */
public class GeneratorMenu extends AbstractContainerMenu {

    /** What is left of the fire, in thousandths. */
    public static final int FIRE = 0;
    /** The energy, in two halves (see {@link Halves}). */
    public static final int ENERGY_LOW = 1;
    public static final int ENERGY_HIGH = 2;
    public static final int DATA = 3;

    /** Where the slots stand; the screen draws their wells there. */
    public static final int FUEL_X = 26;
    public static final int FUEL_Y = 48;
    public static final int INVENTORY_X = 8;
    public static final int INVENTORY_Y = 94;
    public static final int HOTBAR_Y = INVENTORY_Y + 58;
    private static final int CELL = 18;

    private final Container generator;
    private final ContainerData data;

    /** The client's menu. */
    public GeneratorMenu(int containerId, Inventory inventory) {
        this(containerId, inventory, new SimpleContainer(1), new SimpleContainerData(DATA));
    }

    public GeneratorMenu(int containerId, Inventory inventory, Container generator, ContainerData data) {
        super(ModMenus.GENERATOR.get(), containerId);
        this.generator = generator;
        this.data = data;
        addSlot(new Slot(generator, 0, FUEL_X, FUEL_Y, Slot.Section.FUEL) {
            @Override
            public boolean mayPlace(ItemStack stack) {
                return RideGeneratorBlockEntity.isFuel(inventory.player.level(), stack);
            }
        });
        for (int row = 0; row < 3; row++) {
            for (int column = 0; column < 9; column++) {
                addSlot(new Slot(inventory, 9 + row * 9 + column, INVENTORY_X + column * CELL,
                        INVENTORY_Y + row * CELL, Slot.Section.INVENTORY));
            }
        }
        for (int column = 0; column < 9; column++) {
            addSlot(new Slot(inventory, column, INVENTORY_X + column * CELL, HOTBAR_Y, Slot.Section.HOTBAR));
        }
        addDataSlots(data);
    }

    public int energy() {
        return Halves.join(data.get(ENERGY_LOW), data.get(ENERGY_HIGH));
    }

    public int fire() {
        return data.get(FIRE);
    }

    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        Slot slot = slots.get(index);
        if (!slot.hasItem()) {
            return ItemStack.EMPTY;
        }
        ItemStack stack = slot.getItem();
        ItemStack before = stack.copy();
        boolean moved = index == 0 ? moveItemStackTo(stack, 1, slots.size(), true)
                : slots.get(0).mayPlace(stack) && moveItemStackTo(stack, 0, 1, false);
        if (!moved) {
            return ItemStack.EMPTY;
        }
        if (stack.isEmpty()) {
            slot.setByPlayer(ItemStack.EMPTY);
        } else {
            slot.setChanged();
        }
        return before;
    }

    @Override
    public boolean stillValid(Player player) {
        return generator.stillValid(player);
    }
}
