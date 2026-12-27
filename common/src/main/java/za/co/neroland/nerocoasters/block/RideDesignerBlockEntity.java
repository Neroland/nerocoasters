package za.co.neroland.nerocoasters.block;

import java.util.stream.IntStream;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.NonNullList;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.Container;
import net.minecraft.world.ContainerHelper;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.WorldlyContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

import za.co.neroland.nerocoasters.menu.DesignerMenu;
import za.co.neroland.nerocoasters.registry.ModBlockEntities;
import za.co.neroland.nerocoasters.registry.ModItems;
import za.co.neroland.nerocoasters.ride.Ride;
import za.co.neroland.nerocoasters.ride.RideStore;

/**
 * What a Ride Designer holds: the parts for its ride, and the number of that ride for the picture over its table. The
 * ride itself and its plan are in the ride store. Not one of vanilla's container block entities: Forge would hand the
 * slots of those out on every side, and nothing may be taken out by itself.
 */
public class RideDesignerBlockEntity extends BlockEntity implements WorldlyContainer, MenuProvider {

    public static final int SLOTS = 18;
    private static final int[] ALL = IntStream.range(0, SLOTS).toArray();
    private static final int LOOK_EVERY = 20;

    private NonNullList<ItemStack> items = NonNullList.withSize(SLOTS, ItemStack.EMPTY);
    private int ride;

    public RideDesignerBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.RIDE_DESIGNER.get(), pos, state);
    }

    /** The ride it works on, 0 while it has none. */
    public int ride() {
        return ride;
    }

    /** Looks up its ride again every second, so it lets go of one that is no longer there. */
    void tick(ServerLevel server) {
        if (server.getGameTime() % LOOK_EVERY == 0) {
            look(server);
        }
    }

    public void look(ServerLevel server) {
        Ride bound = RideStore.get(server).designedAt(worldPosition);
        int id = bound == null ? 0 : bound.id();
        if (id != ride) {
            ride = id;
            setChanged();
            server.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), Block.UPDATE_CLIENTS);
        }
    }

    // ---- the slots --------------------------------------------------------------------------------------------

    /** Whether {@code stack} is something a ride is built of. */
    public static boolean isPart(ItemStack stack) {
        return stack.is(ModItems.TRACK_NODE.get()) || stack.is(ModItems.STEEL_TRACK.get())
                || stack.is(ModItems.STEEL_SUPPORT.get());
    }

    @Override
    public int getContainerSize() {
        return SLOTS;
    }

    @Override
    public boolean isEmpty() {
        return items.stream().allMatch(ItemStack::isEmpty);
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
        return isPart(stack);
    }

    @Override
    public int[] getSlotsForFace(Direction side) {
        return ALL;
    }

    @Override
    public boolean canPlaceItemThroughFace(int slot, ItemStack stack, Direction side) {
        return canPlaceItem(slot, stack);
    }

    /** Parts only go in by themselves; a player takes them out on the screen. */
    @Override
    public boolean canTakeItemThroughFace(int slot, ItemStack stack, Direction side) {
        return false;
    }

    @Override
    public Component getDisplayName() {
        return Component.translatable("block.nerocoasters.ride_designer");
    }

    @Override
    public AbstractContainerMenu createMenu(int id, Inventory inventory, Player player) {
        return new DesignerMenu(id, inventory, this);
    }

    // ---- saving -----------------------------------------------------------------------------------------------

    @Override
    public Packet<ClientGamePacketListener> getUpdatePacket() {
        return ClientboundBlockEntityDataPacket.create(this);
    }

    /** The client is told which ride it is, never what is in the slots. */
    private CompoundTag shown() {
        CompoundTag tag = new CompoundTag();
        tag.putInt("ride", ride);
        return tag;
    }

    //? if >=26.4 {
    @Override
    public CompoundTag getUpdateTag(net.minecraft.core.HolderGetter.Provider registries) {
        return shown();
    }
    //?} else if >=1.20.5 {
    /*@Override
    public CompoundTag getUpdateTag(net.minecraft.core.HolderLookup.Provider registries) {
        return shown();
    }
    *///?} else {
    /*@Override
    public CompoundTag getUpdateTag() {
        return shown();
    }
    *///?}

    //? if >=1.21.6 {
    @Override
    protected void loadAdditional(ValueInput input) {
        super.loadAdditional(input);
        items = NonNullList.withSize(SLOTS, ItemStack.EMPTY);
        ContainerHelper.loadAllItems(input, items);
        ride = input.getIntOr("ride", 0);
    }

    @Override
    protected void saveAdditional(ValueOutput output) {
        super.saveAdditional(output);
        ContainerHelper.saveAllItems(output, items);
        output.putInt("ride", ride);
    }
    //?} else {
    /*@Override
    protected void loadAdditional(CompoundTag tag, net.minecraft.core.HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        items = NonNullList.withSize(SLOTS, ItemStack.EMPTY);
        ContainerHelper.loadAllItems(tag, items, registries);
        ride = PoweredMachine.number(tag, "ride");
    }

    @Override
    protected void saveAdditional(CompoundTag tag, net.minecraft.core.HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        ContainerHelper.saveAllItems(tag, items, registries);
        tag.putInt("ride", ride);
    }
    *///?}
}
