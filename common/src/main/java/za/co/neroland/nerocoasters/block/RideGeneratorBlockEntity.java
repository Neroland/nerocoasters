package za.co.neroland.nerocoasters.block;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.NonNullList;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.Container;
import net.minecraft.world.ContainerHelper;
import net.minecraft.world.WorldlyContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BaseContainerBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
//? if >=26.3 {
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.item.component.CookingFuel;
import net.minecraft.world.level.storage.loot.providers.number.ints.ResolvableInt;
//?}

import za.co.neroland.nerolandcore.energy.EnergyBuffer;
import za.co.neroland.nerolandcore.energy.NeroEnergyStorage;
import za.co.neroland.nerolandcore.platform.EnergyLookup;

import za.co.neroland.nerocoasters.menu.GeneratorMenu;
import za.co.neroland.nerocoasters.menu.Halves;
import za.co.neroland.nerocoasters.registry.ModBlockEntities;

/**
 * A Ride Generator's fuel, fire and energy. It pushes energy into its neighbours through Core's energy lookup, asked
 * again every tick. It stores no player data.
 */
public class RideGeneratorBlockEntity extends BaseContainerBlockEntity implements WorldlyContainer, PoweredMachine {

    public static final int CAPACITY = 40_000;
    private static final int MOST_OUT = 1_000;
    private static final int[] FUEL = {0};

    private final EnergyBuffer energy = new EnergyBuffer(CAPACITY, 0, MOST_OUT, this::energyChanged);
    private final Burner burner = new Burner();
    private NonNullList<ItemStack> items = NonNullList.withSize(1, ItemStack.EMPTY);
    private int signal = -1;

    /** What the open screen is sent. */
    private final ContainerData data = new ContainerData() {
        @Override
        public int get(int index) {
            return switch (index) {
                case GeneratorMenu.FIRE -> burner.share();
                case GeneratorMenu.ENERGY_LOW -> Halves.low(energy.getRaw());
                case GeneratorMenu.ENERGY_HIGH -> Halves.high(energy.getRaw());
                default -> 0;
            };
        }

        @Override
        public void set(int index, int value) {
            // Only the server changes it.
        }

        @Override
        public int getCount() {
            return GeneratorMenu.DATA;
        }
    };

    public RideGeneratorBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.RIDE_GENERATOR.get(), pos, state);
    }

    // ---- the fire ---------------------------------------------------------------------------------------------

    void tick(ServerLevel server) {
        if (burner.hungry(energy.getRaw(), CAPACITY)) {
            light(server);
        }
        if (burner.burning()) {
            energy.generate(burner.burn());
            server.blockEntityChanged(worldPosition);
        }
        push(server);
        BlockState state = getBlockState();
        if (state.getValue(RideGeneratorBlock.LIT) != burner.burning()) {
            server.setBlock(worldPosition, state.setValue(RideGeneratorBlock.LIT, burner.burning()), Block.UPDATE_ALL);
        }
        if (signal != signal()) {
            signal = signal();
            server.updateNeighbourForOutputSignal(worldPosition, state.getBlock());
        }
    }

    private void light(ServerLevel server) {
        ItemStack fuel = items.get(0);
        int ticks = fuel.isEmpty() ? 0 : burnTicks(server, fuel);
        if (ticks <= 0) {
            return;
        }
        burner.light(ticks);
        ItemStack left = leftover(fuel.getItem());
        fuel.shrink(1);
        if (fuel.isEmpty()) {
            items.set(0, left);
        } else if (!left.isEmpty()) {
            Block.popResource(server, worldPosition.above(), left);
        }
        setChanged();
    }

    private void push(ServerLevel server) {
        long left = Math.min(MOST_OUT, energy.getRaw());
        for (Direction side : Direction.values()) {
            if (left <= 0) {
                return;
            }
            BlockPos beside = worldPosition.relative(side);
            if (!server.isLoaded(beside)) {
                continue;
            }
            NeroEnergyStorage other = EnergyLookup.INSTANCE.find(server, beside, side.getOpposite());
            if (other != null) {
                long given = Math.min(left, Math.max(0, other.insert(left, false)));
                energy.consume((int) given);
                left -= given;
            }
        }
    }

    private void energyChanged() {
        if (level != null) {
            level.blockEntityChanged(worldPosition);
        }
    }

    int signal() {
        return Burner.signal(energy.getRaw(), CAPACITY);
    }

    /** Whether a furnace would burn {@code stack}. */
    public static boolean isFuel(Level level, ItemStack stack) {
        //? if >=26.3 {
        return stack.has(DataComponents.COOKING_FUEL);
        //?} else if >=1.21.2 {
        /*return level.fuelValues().isFuel(stack);
        *///?} else {
        /*return net.minecraft.world.level.block.entity.AbstractFurnaceBlockEntity.isFuel(stack);
        *///?}
    }

    private int burnTicks(ServerLevel server, ItemStack stack) {
        //? if >=26.3 {
        return ResolvableInt.getFromItem(stack, DataComponents.COOKING_FUEL, CookingFuel::burnTime,
                getLootContext(server), 0);
        //?} else if >=1.21.2 {
        /*return server.fuelValues().burnDuration(stack);
        *///?} else {
        /*return net.minecraft.world.level.block.entity.AbstractFurnaceBlockEntity.getFuel()
                .getOrDefault(stack.getItem(), 0);
        *///?}
    }

    /** What is left of {@code fuel} once it burned: the bucket of a lava bucket. */
    private static ItemStack leftover(Item fuel) {
        //? if >=26.1 {
        net.minecraft.world.item.ItemStackTemplate left = fuel.getCraftingRemainder();
        return left == null ? ItemStack.EMPTY : left.create();
        //?} else if >=1.21.2 {
        /*return fuel.getCraftingRemainder().copy();
        *///?} else {
        /*Item left = fuel.getCraftingRemainingItem();
        return left == null ? ItemStack.EMPTY : new ItemStack(left);
        *///?}
    }

    @Override
    public NeroEnergyStorage energy() {
        return energy;
    }

    public int stored() {
        return energy.getRaw();
    }

    // ---- the slot ---------------------------------------------------------------------------------------------

    //? if >=1.20.5
    @Override
    protected NonNullList<ItemStack> getItems() {
        return items;
    }

    //? if >=1.20.5
    @Override
    protected void setItems(NonNullList<ItemStack> items) {
        this.items = items;
    }

    @Override
    public int getContainerSize() {
        return FUEL.length;
    }

    @Override
    public boolean isEmpty() {
        return items.get(0).isEmpty();
    }

    @Override
    public ItemStack getItem(int slot) {
        return items.get(slot);
    }

    @Override
    public ItemStack removeItem(int slot, int amount) {
        ItemStack taken = ContainerHelper.removeItem(items, slot, amount);
        if (!taken.isEmpty()) {
            setChanged();
        }
        return taken;
    }

    @Override
    public ItemStack removeItemNoUpdate(int slot) {
        return ContainerHelper.takeItem(items, slot);
    }

    @Override
    public void setItem(int slot, ItemStack stack) {
        items.set(slot, stack);
        if (stack.getCount() > getMaxStackSize()) {
            stack.setCount(getMaxStackSize());
        }
        setChanged();
    }

    @Override
    public void clearContent() {
        items.clear();
    }

    @Override
    public boolean stillValid(Player player) {
        return Container.stillValidBlockEntity(this, player);
    }

    @Override
    public boolean canPlaceItem(int slot, ItemStack stack) {
        return level != null && isFuel(level, stack);
    }

    @Override
    public int[] getSlotsForFace(Direction side) {
        return FUEL;
    }

    @Override
    public boolean canPlaceItemThroughFace(int slot, ItemStack stack, Direction side) {
        return canPlaceItem(slot, stack);
    }

    /** Only what no longer burns comes out by itself. */
    @Override
    public boolean canTakeItemThroughFace(int slot, ItemStack stack, Direction side) {
        return !canPlaceItem(slot, stack);
    }

    @Override
    protected Component getDefaultName() {
        return Component.translatable("block.nerocoasters.ride_generator");
    }

    @Override
    protected AbstractContainerMenu createMenu(int id, Inventory inventory) {
        return new GeneratorMenu(id, inventory, this, data);
    }

    // ---- saving -----------------------------------------------------------------------------------------------

    //? if >=1.21.6 {
    @Override
    protected void loadAdditional(ValueInput input) {
        super.loadAdditional(input);
        items = NonNullList.withSize(1, ItemStack.EMPTY);
        ContainerHelper.loadAllItems(input, items);
        energy.setRaw(input.getIntOr("energy", 0));
        burner.restore(input.getIntOr("fire", 0), input.getIntOr("fire_total", 0));
    }

    @Override
    protected void saveAdditional(ValueOutput output) {
        super.saveAdditional(output);
        ContainerHelper.saveAllItems(output, items);
        output.putInt("energy", energy.getRaw());
        output.putInt("fire", burner.left());
        output.putInt("fire_total", burner.total());
    }
    //?} else {
    /*// Before 1.21.6 a block entity saves to a tag with the registries.
    @Override
    protected void loadAdditional(net.minecraft.nbt.CompoundTag tag, net.minecraft.core.HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        items = NonNullList.withSize(1, ItemStack.EMPTY);
        ContainerHelper.loadAllItems(tag, items, registries);
        energy.setRaw(PoweredMachine.number(tag, "energy"));
        burner.restore(PoweredMachine.number(tag, "fire"), PoweredMachine.number(tag, "fire_total"));
    }

    @Override
    protected void saveAdditional(net.minecraft.nbt.CompoundTag tag, net.minecraft.core.HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        ContainerHelper.saveAllItems(tag, items, registries);
        tag.putInt("energy", energy.getRaw());
        tag.putInt("fire", burner.left());
        tag.putInt("fire_total", burner.total());
    }
    *///?}
}
