package za.co.neroland.nerocoasters.menu;

import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.inventory.SimpleContainerData;
import net.minecraft.world.item.ItemStack;

import za.co.neroland.nerocoasters.config.NeroCoastersConfig;
import za.co.neroland.nerocoasters.physics.TestRun;
import za.co.neroland.nerocoasters.registry.ModBlocks;
import za.co.neroland.nerocoasters.registry.ModMenus;
import za.co.neroland.nerocoasters.ride.Livery;
import za.co.neroland.nerocoasters.ride.Ride;
import za.co.neroland.nerocoasters.ride.RideStore;
import za.co.neroland.nerocoasters.ride.RideTrack;
import za.co.neroland.nerocoasters.server.RidePower;
import za.co.neroland.nerocoasters.server.RideRun;
import za.co.neroland.nerocoasters.server.RideServer;
import za.co.neroland.nerocoasters.server.TrackWork;

/**
 * A Control Desk's readings and buttons for the ride with the nearest station. It holds no items. Anybody may read it;
 * a button only does something for a player who may change the ride, and the server checks that on every press. Nothing
 * here says who the ride belongs to or who is riding.
 */
public class DeskMenu extends AbstractContainerMenu {

    /** 1 when there is a ride near enough; every other value is 0 without one. */
    public static final int RIDE = 0;
    /** A {@link za.co.neroland.nerocoasters.ride.RideStatus}. */
    public static final int STATUS = 1;
    public static final int CARS = 2;
    /** How many cars the shortest station has room for. */
    public static final int LONGEST = 3;
    public static final int RIDERS = 4;
    /** Tenths of a block a second. */
    public static final int SPEED = 5;
    public static final int ENERGY_LOW = 6;
    public static final int ENERGY_HIGH = 7;
    public static final int INLETS = 8;
    /** 1 for a show ride, which runs without power. */
    public static final int FREE_POWER = 9;
    public static final int DISPATCH = 10;
    public static final int OPEN = 11;
    public static final int HALTED = 12;
    /** Whether the train can be sent now. */
    public static final int READY = 13;
    public static final int LENGTH = 14;
    /** The test run: 1 when the train came back, and what it measured. */
    public static final int TESTED = 15;
    public static final int SECONDS = 16;
    public static final int TOP_SPEED = 17;
    /** Hundredths of a G. */
    public static final int HARDEST = 18;
    public static final int EDITABLE = 19;
    /** The {@link za.co.neroland.nerocoasters.ride.Family} by its number. */
    public static final int FAMILY = 20;
    /** The paint of the track, the supports and the cars, as in {@link Livery}. */
    public static final int PAINT = 21;
    /** All trains of the ride, the stored ones too, and the most it has room for. */
    public static final int TRAINS = 24;
    public static final int MOST_TRAINS = 25;
    public static final int STORED = 26;
    /** Whether a Transfer Track waits for a train to store. */
    public static final int STORING = 27;
    /** Whether the ride has a Transfer Track at all. */
    public static final int TRANSFER = 28;
    public static final int BLOCK_COUNT = 29;
    /** The blocks and then the trains, see {@link DeskTrains}; 0 for a train that is not there. */
    public static final int BLOCK = 30;
    public static final int TRAIN = BLOCK + DeskTrains.BLOCKS;
    public static final int DATA = TRAIN + RideTrack.MOST_TRAINS;

    public static final int BUTTON_SEND = 0;
    public static final int BUTTON_OPEN = 1;
    public static final int BUTTON_STOP = 2;
    public static final int BUTTON_DISPATCH = 3;
    public static final int BUTTON_TAKE_CAR = 4;
    public static final int BUTTON_FEWER_TRAINS = 5;
    public static final int BUTTON_MORE_TRAINS = 6;
    public static final int BUTTON_STORE = 7;
    public static final int BUTTON_BRING_BACK = 8;
    /** From here, every paint for the track, then for the supports, then for the cars. */
    public static final int BUTTON_PAINT = 10;

    private static final double REACH_BUFFER = 4.0;

    private final BlockPos pos;
    private final ContainerData data;
    private final ClickLimit clicks = new ClickLimit();

    /** The client's menu. */
    public DeskMenu(int containerId, Inventory inventory) {
        this(containerId, BlockPos.ZERO, new SimpleContainerData(DATA));
    }

    private DeskMenu(int containerId, BlockPos pos, ContainerData data) {
        super(ModMenus.DESK.get(), containerId);
        this.pos = pos;
        this.data = data;
        addDataSlots(data);
    }

    public static void open(ServerLevel level, BlockPos pos, ServerPlayer player) {
        BlockPos at = pos.immutable();
        MenuOpener.open(player, new SimpleMenuProvider((id, inventory, viewer) -> new DeskMenu(id, at,
                new Readings(level, at, player)), Component.translatable("nerocoasters.desk.title")));
    }

    /** The values, read from the ride once a tick. */
    private static final class Readings implements ContainerData {

        private final ServerLevel level;
        private final BlockPos pos;
        private final ServerPlayer player;
        private int[] values = new int[DATA];
        private long readAt = Long.MIN_VALUE;

        Readings(ServerLevel level, BlockPos pos, ServerPlayer player) {
            this.level = level;
            this.pos = pos;
            this.player = player;
        }

        @Override
        public int get(int index) {
            if (readAt != level.getGameTime()) {
                readAt = level.getGameTime();
                values = read(level, pos, player);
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

    private static int[] read(ServerLevel level, BlockPos pos, ServerPlayer player) {
        int[] out = new int[DATA];
        Ride ride = RidePower.rideNear(level, pos);
        RideRun run = RideServer.run(level, ride);
        if (run == null) {
            return out;
        }
        out[RIDE] = 1;
        out[STATUS] = run.status().ordinal();
        out[CARS] = ride.cars();
        out[RIDERS] = run.riders();
        out[SPEED] = Halves.one(run.speed(), 10);
        out[ENERGY_LOW] = Halves.low(run.energy());
        out[ENERGY_HIGH] = Halves.high(run.energy());
        out[INLETS] = run.inlets();
        out[FREE_POWER] = ride.show() ? 1 : 0;
        out[DISPATCH] = ride.dispatch().ordinal();
        out[OPEN] = ride.open() ? 1 : 0;
        out[HALTED] = run.halted() ? 1 : 0;
        out[READY] = run.ready() ? 1 : 0;
        out[EDITABLE] = TrackWork.mayEdit(player, ride) ? 1 : 0;
        out[FAMILY] = ride.livery().family().ordinal();
        for (Livery.Coat coat : Livery.Coat.values()) {
            out[PAINT + coat.ordinal()] = ride.livery().paint(coat);
        }
        out[TRAINS] = ride.cars() == 0 ? 0 : ride.trains();
        RideTrack track = run.track();
        if (track != null) {
            out[MOST_TRAINS] = Math.min(track.mostTrains(), NeroCoastersConfig.mostTrains());
            DeskTrains.read(out, track, run.traffic());
            out[LONGEST] = Math.min(track.longest(), ride.livery().family().mostCars());
            out[LENGTH] = Halves.one(track.path().length(), 1);
            measured(out, track.test());
        }
        return out;
    }

    /** Fills in what a test run measured; nothing when there was none, and no facts when it did not come back. */
    static void measured(int[] out, TestRun test) {
        if (test != null && test.finished()) {
            out[TESTED] = 1;
            out[SECONDS] = Halves.one(test.seconds(), 1);
            out[TOP_SPEED] = Halves.one(test.topSpeed(), 10);
            out[HARDEST] = Halves.one(test.mostSeat(), 100);
        }
    }

    /** One of the values above, as last synced. */
    public int value(int index) {
        return data.get(index);
    }

    /** Whether one of the yes or no values is yes. */
    public boolean is(int index) {
        return data.get(index) != 0;
    }

    public int energy() {
        return Halves.join(data.get(ENERGY_LOW), data.get(ENERGY_HIGH));
    }

    /** Whether {@code button} would do something for this viewer now. */
    public boolean active(int button) {
        if (!is(RIDE) || !is(EDITABLE)) {
            return false;
        }
        return switch (button) {
            case BUTTON_SEND -> is(READY);
            case BUTTON_TAKE_CAR -> value(CARS) > 0;
            case BUTTON_FEWER_TRAINS -> value(TRAINS) > 1;
            case BUTTON_MORE_TRAINS -> value(TRAINS) > 0 && value(TRAINS) < value(MOST_TRAINS);
            case BUTTON_STORE -> is(TRANSFER) && (is(STORING) || value(TRAINS) - value(STORED) > 1);
            case BUTTON_BRING_BACK -> value(STORED) > 0;
            default -> true;
        };
    }

    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        return ItemStack.EMPTY;
    }

    @Override
    public boolean stillValid(Player player) {
        return !(player instanceof ServerPlayer sp) || sp.isAlive()
                && sp.level().getBlockState(pos).is(ModBlocks.CONTROL_DESK.get())
                && sp.isWithinBlockInteractionRange(pos, REACH_BUFFER);
    }

    @Override
    public boolean clickMenuButton(Player player, int id) {
        if (!(player instanceof ServerPlayer sp) || !stillValid(sp) || !clicks.allows(System.nanoTime())) {
            return false;
        }
        ServerLevel level = (ServerLevel) sp.level();
        Ride ride = RidePower.rideNear(level, pos);
        RideRun run = RideServer.run(level, ride);
        if (run == null) {
            return false;
        }
        if (!TrackWork.mayEdit(sp, ride)) {
            TrackWork.say(sp, "not_yours");
            return false;
        }
        RideStore store = RideStore.get(level);
        switch (id) {
            case BUTTON_SEND -> {
                return run.send();
            }
            case BUTTON_OPEN -> {
                store.setOpen(ride, !ride.open());
                // The player decided; no test lap opens it later.
                store.setWorks(ride, ride.works().withReopen(false));
            }
            // Works with riders aboard too: that is what it is for.
            case BUTTON_STOP -> run.halt(!run.halted());
            case BUTTON_DISPATCH -> store.setDispatch(ride, ride.dispatch().next());
            case BUTTON_TAKE_CAR -> {
                return TrackWork.removeCar(level, ride, sp);
            }
            case BUTTON_FEWER_TRAINS -> {
                return TrackWork.removeTrain(level, ride, sp);
            }
            case BUTTON_MORE_TRAINS -> {
                return TrackWork.addTrain(level, ride, sp);
            }
            case BUTTON_STORE -> {
                return TrackWork.store(level, ride, sp);
            }
            case BUTTON_BRING_BACK -> {
                return TrackWork.bringBack(level, ride, sp);
            }
            default -> {
                Livery next = ride.livery().pressed(id - BUTTON_PAINT);
                return next != null && TrackWork.paint(level, ride, next, sp);
            }
        }
        return true;
    }
}
