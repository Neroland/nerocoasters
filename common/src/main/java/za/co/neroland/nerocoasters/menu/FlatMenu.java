package za.co.neroland.nerocoasters.menu;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Container;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.inventory.SimpleContainerData;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;

import org.jetbrains.annotations.Nullable;

import za.co.neroland.nerocoasters.block.FlatBaseBlock;
import za.co.neroland.nerocoasters.block.FlatBaseBlockEntity;
import za.co.neroland.nerocoasters.block.PartsBlockEntity;
import za.co.neroland.nerocoasters.config.NeroCoastersConfig;
import za.co.neroland.nerocoasters.flat.Flat;
import za.co.neroland.nerocoasters.flat.FlatKind;
import za.co.neroland.nerocoasters.registry.ModMenus;
import za.co.neroland.nerocoasters.ride.Livery;
import za.co.neroland.nerocoasters.ride.Ride;
import za.co.neroland.nerocoasters.ride.RideStore;
import za.co.neroland.nerocoasters.server.BuildRun;
import za.co.neroland.nerocoasters.server.FlatWork;
import za.co.neroland.nerocoasters.server.RideBlock;
import za.co.neroland.nerocoasters.server.RideRun;
import za.co.neroland.nerocoasters.server.RideServer;
import za.co.neroland.nerocoasters.server.TrackWork;

/**
 * The base of a flat ride: its supports, its size, its colours and the Builder Cart that sets its frame. Every button is
 * checked again on the server against the ride of this base.
 */
public class FlatMenu extends AbstractContainerMenu {

    /** Where the slots stand; the screen draws their wells there. */
    public static final int STOCK_X = 212;
    public static final int STOCK_Y = 112;
    public static final int INVENTORY_Y = 154;
    public static final int HOTBAR_Y = INVENTORY_Y + 58;
    private static final int CELL = 18;
    private static final int SLOTS = FlatBaseBlockEntity.SLOTS;
    private static final int INVENTORY_END = SLOTS + 36;

    /** The {@link FlatKind} by its number. */
    public static final int KIND = 0;
    public static final int SIZE = 1;
    /** A {@link za.co.neroland.nerocoasters.ride.RideStatus}. */
    public static final int STATUS = 2;
    /** A {@link za.co.neroland.nerocoasters.ride.CartState}, and why a waiting cart waits, a {@link BuildRun.Halt}. */
    public static final int CART = 3;
    public static final int HALT = 4;
    public static final int RIDERS = 5;
    /** How many supports the frame takes, and how many of them are still to be set. */
    public static final int WHOLE = 6;
    public static final int LEFT = 7;
    /** Supports in stock; two values. */
    public static final int HAVE = 8;
    /** Seconds the cart still needs. */
    public static final int TIME_LEFT = 10;
    public static final int FLAGS = 11;
    /** The paint of the supports and of the cars, as in {@link Livery}, by the number of the coat. */
    public static final int PAINT = 12;
    public static final int DATA = PAINT + Livery.Coat.values().length;

    /** There is a ride at this base. */
    public static final int FLAG_RIDE = 1;
    public static final int FLAG_EDITABLE = 1 << 1;
    public static final int FLAG_RUNNABLE = 1 << 2;
    public static final int FLAG_BUILDING = 1 << 3;
    public static final int FLAG_HAS_CART = 1 << 4;
    public static final int FLAG_REPAIRS = 1 << 5;
    public static final int FLAG_CREATIVE = 1 << 6;

    /** From here, one for each size. */
    public static final int BUTTON_SIZE = 0;
    public static final int BUTTON_BUILD = BUTTON_SIZE + FlatKind.SIZES;
    public static final int BUTTON_STOP = BUTTON_BUILD + 1;
    public static final int BUTTON_FINISH_NOW = BUTTON_BUILD + 2;
    public static final int BUTTON_REPAIRS = BUTTON_BUILD + 3;
    public static final int BUTTON_TAKE_CART = BUTTON_BUILD + 4;
    /** From here, every paint for each coat. A flat ride has no track to paint, so those do nothing. */
    public static final int BUTTON_PAINT = 10;

    private final Container stock;
    private final ContainerData data;
    private final ClickLimit clicks = new ClickLimit();

    /** The client's menu. */
    public FlatMenu(int containerId, Inventory inventory) {
        this(containerId, inventory, new SimpleContainer(SLOTS), new SimpleContainerData(DATA));
    }

    public FlatMenu(int containerId, Inventory inventory, FlatBaseBlockEntity base) {
        this(containerId, inventory, base, null);
    }

    private FlatMenu(int containerId, Inventory inventory, Container stock, @Nullable ContainerData data) {
        super(ModMenus.FLAT.get(), containerId);
        this.stock = stock;
        this.data = data == null ? new Readings(inventory.player) : data;
        for (int slot = 0; slot < SLOTS; slot++) {
            addSlot(new Slot(stock, slot, STOCK_X + slot % 9 * CELL, STOCK_Y + slot / 9 * CELL, Slot.Section.CONTAINER) {
                @Override
                public boolean mayPlace(ItemStack stack) {
                    return PartsBlockEntity.isPart(stack);
                }
            });
        }
        for (int row = 0; row < 3; row++) {
            for (int column = 0; column < 9; column++) {
                addSlot(new Slot(inventory, 9 + row * 9 + column, STOCK_X + column * CELL, INVENTORY_Y + row * CELL,
                        Slot.Section.INVENTORY));
            }
        }
        for (int column = 0; column < 9; column++) {
            addSlot(new Slot(inventory, column, STOCK_X + column * CELL, HOTBAR_Y, Slot.Section.HOTBAR));
        }
        addDataSlots(this.data);
    }

    // ---- what the screen shows --------------------------------------------------------------------------------

    /** The values, read from the ride once a tick. */
    private final class Readings implements ContainerData {

        private final Player viewer;
        private int[] values = new int[DATA];
        private long readAt = Long.MIN_VALUE;

        Readings(Player viewer) {
            this.viewer = viewer;
        }

        @Override
        public int get(int index) {
            if (viewer instanceof ServerPlayer player && readAt != player.level().getGameTime()) {
                readAt = player.level().getGameTime();
                values = read(player);
            }
            return values[index];
        }

        @Override
        public void set(int index, int value) {
            // Changed by buttons only.
        }

        @Override
        public int getCount() {
            return DATA;
        }
    }

    private @Nullable BlockPos pos() {
        return stock instanceof FlatBaseBlockEntity base ? base.getBlockPos() : null;
    }

    /** The ride of this base, asked every time; null when there was no room for one. */
    private @Nullable Ride ride(ServerLevel level) {
        BlockPos pos = pos();
        Ride ride = pos == null ? null : RideStore.get(level).designedAt(pos);
        return ride == null || ride.flat() == null ? null : ride;
    }

    private int[] read(ServerPlayer player) {
        int[] out = new int[DATA];
        ServerLevel level = (ServerLevel) player.level();
        BlockPos pos = pos();
        if (pos != null && level.getBlockState(pos).getBlock() instanceof FlatBaseBlock base) {
            out[KIND] = base.kind().ordinal();
        }
        Ride ride = ride(level);
        if (ride == null) {
            return out;
        }
        Flat flat = ride.flat();
        RideRun run = RideServer.runNow(level, ride);
        out[KIND] = flat.kind().ordinal();
        out[SIZE] = flat.size();
        out[STATUS] = run.status().ordinal();
        out[CART] = run.build().state().ordinal();
        out[HALT] = run.build().halt().ordinal();
        out[RIDERS] = run.riders();
        out[WHOLE] = flat.frame().size();
        out[LEFT] = ride.broken().size();
        int have = run.build().stock()[RideBlock.SUPPORT.ordinal()];
        out[HAVE] = Halves.low(have);
        out[HAVE + 1] = Halves.high(have);
        out[TIME_LEFT] = Halves.one(Math.ceil((double) out[LEFT] / NeroCoastersConfig.builderBlocksPerSecond()), 1);
        for (Livery.Coat coat : Livery.Coat.values()) {
            out[PAINT + coat.ordinal()] = ride.livery().paint(coat);
        }
        out[FLAGS] = FLAG_RIDE | flag(TrackWork.mayEdit(player, ride), FLAG_EDITABLE)
                | flag(TrackWork.mayRun(player, ride), FLAG_RUNNABLE)
                | flag(BuildRun.building(ride), FLAG_BUILDING)
                | flag(ride.works().cart(), FLAG_HAS_CART)
                | flag(ride.works().repairs(), FLAG_REPAIRS)
                | flag(player.hasInfiniteMaterials(), FLAG_CREATIVE);
        return out;
    }

    private static int flag(boolean is, int flag) {
        return is ? flag : 0;
    }

    /** One of the values above, as last synced. */
    public int value(int index) {
        return data.get(index);
    }

    public boolean flag(int flag) {
        return (data.get(FLAGS) & flag) != 0;
    }

    /** How many supports are in stock. */
    public int have() {
        return Halves.join(data.get(HAVE), data.get(HAVE + 1));
    }

    /** Whether {@code button} would do something for this viewer now. */
    public boolean active(int button) {
        return active(button, value(FLAGS), value(SIZE), value(LEFT));
    }

    static boolean active(int button, int flags, int size, int left) {
        if ((flags & FLAG_RIDE) == 0 || (flags & (runs(button) ? FLAG_RUNNABLE : FLAG_EDITABLE)) == 0) {
            return false;
        }
        boolean building = (flags & FLAG_BUILDING) != 0;
        return switch (button) {
            case BUTTON_BUILD -> left > 0;
            case BUTTON_STOP -> building;
            case BUTTON_FINISH_NOW -> left > 0 && (flags & FLAG_CREATIVE) != 0;
            case BUTTON_REPAIRS, BUTTON_TAKE_CART -> (flags & FLAG_HAS_CART) != 0;
            default -> button < BUTTON_BUILD ? button - BUTTON_SIZE != size : coat(button);
        };
    }

    /** Whether {@code button} is for an operator of the ride too; everything else changes it. */
    static boolean runs(int button) {
        return button == BUTTON_BUILD || button == BUTTON_FINISH_NOW || button == BUTTON_REPAIRS;
    }

    /** Whether {@code button} paints something a flat ride has. */
    static boolean coat(int button) {
        return button >= BUTTON_PAINT + Livery.Coat.SUPPORTS.ordinal() * Livery.PAINTS
                && button < BUTTON_PAINT + Livery.Coat.values().length * Livery.PAINTS;
    }

    // ---- the slots and the buttons ----------------------------------------------------------------------------

    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        Slot slot = slots.get(index);
        if (!slot.hasItem()) {
            return ItemStack.EMPTY;
        }
        ItemStack stack = slot.getItem();
        ItemStack before = stack.copy();
        boolean moved = index < SLOTS ? moveItemStackTo(stack, SLOTS, INVENTORY_END, true)
                : slots.get(0).mayPlace(stack) && moveItemStackTo(stack, 0, SLOTS, false);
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
        return stock.stillValid(player) && (!(player instanceof ServerPlayer sp) || sp.isAlive() && pos() != null
                && sp.level().getBlockState(pos()).getBlock() instanceof FlatBaseBlock);
    }

    @Override
    public boolean clickMenuButton(Player player, int button) {
        // Older Minecraft sends one signed byte.
        int id = button & 255;
        if (!(player instanceof ServerPlayer sp) || !stillValid(sp) || !clicks.allows(System.nanoTime())) {
            return false;
        }
        ServerLevel level = (ServerLevel) sp.level();
        Ride ride = ride(level);
        if (ride == null) {
            return false;
        }
        if (!(runs(id) ? TrackWork.mayRun(sp, ride) : TrackWork.mayEdit(sp, ride))) {
            TrackWork.say(sp, "not_yours");
            return false;
        }
        BuildRun build = RideServer.runNow(level, ride).build();
        return switch (id) {
            case BUTTON_BUILD -> build.start(sp, false);
            case BUTTON_STOP -> build.stop(sp);
            case BUTTON_FINISH_NOW -> build.start(sp, true);
            case BUTTON_REPAIRS -> build.switchRepairs(sp);
            case BUTTON_TAKE_CART -> build.takeCart(sp);
            default -> {
                if (id < BUTTON_BUILD) {
                    yield FlatWork.size(level, ride, sp, id - BUTTON_SIZE);
                }
                Livery next = coat(id) ? ride.livery().pressed(id - BUTTON_PAINT) : null;
                yield next != null && TrackWork.paint(level, ride, next, sp);
            }
        };
    }
}
