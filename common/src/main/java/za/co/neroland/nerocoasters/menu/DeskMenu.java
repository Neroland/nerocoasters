package za.co.neroland.nerocoasters.menu;

import java.util.List;

import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Container;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.inventory.SimpleContainerData;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;

import org.jetbrains.annotations.Nullable;

import za.co.neroland.nerolandcore.economy.Businesses;

import za.co.neroland.nerocoasters.compat.MusicDisk;
import za.co.neroland.nerocoasters.config.NeroCoastersConfig;
import za.co.neroland.nerocoasters.design.PlanCode;
import za.co.neroland.nerocoasters.flat.Flat;
import za.co.neroland.nerocoasters.flat.FlatKind;
import za.co.neroland.nerocoasters.music.Music;
import za.co.neroland.nerocoasters.music.SongReader;
import za.co.neroland.nerocoasters.network.CoasterNetwork;
import za.co.neroland.nerocoasters.network.RidePayloads;
import za.co.neroland.nerocoasters.physics.TestRun;
import za.co.neroland.nerocoasters.registry.ModBlocks;
import za.co.neroland.nerocoasters.registry.ModMenus;
import za.co.neroland.nerocoasters.ride.Livery;
import za.co.neroland.nerocoasters.ride.Park;
import za.co.neroland.nerocoasters.ride.Ride;
import za.co.neroland.nerocoasters.ride.RideStore;
import za.co.neroland.nerocoasters.ride.RideTrack;
import za.co.neroland.nerocoasters.server.RidePower;
import za.co.neroland.nerocoasters.server.RideRun;
import za.co.neroland.nerocoasters.server.RideServer;
import za.co.neroland.nerocoasters.server.TrackWork;

/**
 * A Control Desk's readings and buttons for the ride with the nearest station or base. It keeps no items: a disk
 * put in for its song goes back to whoever put it there. Anybody may read it;
 * a button only does something for a player who may run or change the ride, and the server checks that on every press.
 * Nothing here says who the ride belongs to or who is riding; only its owner sees who else may run it, and
 * whether a company of theirs is paid for it.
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
    /** Whether the viewer may run the ride: its owner, one of its operators, or an operator of the server. */
    public static final int RUNNABLE = TRAIN + RideTrack.MOST_TRAINS;
    public static final int PRICE = RUNNABLE + 1;
    /** The most a ticket may cost here; 0 where rides are always free. */
    public static final int MOST_PRICE = RUNNABLE + 2;
    /** Seconds between two trains, for the timer. */
    public static final int EVERY = RUNNABLE + 3;
    public static final int MOBS = RUNNABLE + 4;
    /** How many trains left and how many guests were on them; both take two values. */
    public static final int RUNS = RUNNABLE + 5;
    public static final int GUESTS = RUNNABLE + 7;
    /** For a flat ride the number of its {@link FlatKind} plus one, and its size; 0 for a coaster. */
    public static final int FLAT = RUNNABLE + 9;
    public static final int FLAT_SIZE = RUNNABLE + 10;
    public static final int PHOTO_PRICE = RUNNABLE + 11;
    /** The credits guests paid; two values. */
    public static final int TAKINGS = RUNNABLE + 12;
    /** The choice of {@link Music}. */
    public static final int MUSIC = RUNNABLE + 14;
    /** The song in the ride: its notes, 0 while there is none, and its length. */
    public static final int SONG_NOTES = RUNNABLE + 15;
    public static final int SONG_SECONDS = RUNNABLE + 16;
    /** What came of the last copy at this desk: a {@link SongReader.Said} by its number plus one. */
    public static final int SONG_SAID = RUNNABLE + 17;
    public static final int DATA = RUNNABLE + 18;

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

    /** From here, a button for each of {@link #PRICE_STEPS}, then for each of {@link #EVERY_STEPS}. */
    public static final int BUTTON_PRICE = 61;
    static final int[] PRICE_STEPS = {-100, -10, -1, 1, 10, 100};
    public static final int BUTTON_EVERY = 67;
    static final int[] EVERY_STEPS = {-30, -5, 5, 30};
    public static final int BUTTON_MOBS = 71;
    /** From here, a button for each of {@link #PRICE_STEPS}, for the price of a photo. */
    public static final int BUTTON_PHOTO_PRICE = 72;
    /** Changes who is paid for the ride: its owner or one of their companies. For the owner alone. */
    public static final int BUTTON_PAYEE = 78;
    /** From here, a button for each choice of {@link Music}, and one that copies the song of the disk. */
    public static final int BUTTON_MUSIC = 85;
    public static final int BUTTON_COPY = BUTTON_MUSIC + Music.CHOICES;
    /** From here, one for each player on the list, by the number the server gave them. */
    public static final int BUTTON_REMOVE = 100;
    public static final int BUTTON_ADD = BUTTON_REMOVE + DeskPeople.MOST;

    /** Where the slot for a disk and the player's own slots are; all of them only on the music page. */
    public static final int DISK_X = 9;
    public static final int DISK_Y = 115;
    public static final int INVENTORY_X = 48;
    public static final int INVENTORY_Y = 144;
    public static final int HOTBAR_Y = 202;
    private static final int CELL = 18;

    private static final double REACH_BUFFER = 4.0;
    /** How often the names are looked up again. */
    private static final int LOOK_TICKS = 20;

    private final BlockPos pos;
    private final ContainerData data;
    private final ClickLimit clicks = new ClickLimit();
    /** Null on the client. */
    private final @Nullable ServerPlayer viewer;
    private final DeskPeople people = new DeskPeople();
    /** The last words sent, on the client the last ones that came. */
    private RidePayloads.@Nullable DeskInfo info;
    private long lookAt;
    private final Container disk = new SimpleContainer(1);
    /** Client only: whether the slots are shown. */
    private boolean music;

    /** The client's menu. */
    public DeskMenu(int containerId, Inventory inventory) {
        this(containerId, inventory, BlockPos.ZERO, new SimpleContainerData(DATA), null);
    }

    private DeskMenu(int containerId, Inventory inventory, BlockPos pos, ContainerData data, @Nullable ServerPlayer viewer) {
        super(ModMenus.DESK.get(), containerId);
        this.pos = pos;
        this.data = data;
        this.viewer = viewer;
        addSlot(new Slot(disk, 0, DISK_X, DISK_Y, Slot.Section.CONTAINER) {
            @Override
            public boolean mayPlace(ItemStack stack) {
                return MusicDisk.is(stack);
            }

            @Override
            public int getMaxStackSize() {
                return 1;
            }

            @Override
            public boolean isActive() {
                return music;
            }
        });
        for (int slot = 9; slot < 36; slot++) {
            addSlot(new Slot(inventory, slot, INVENTORY_X + slot % 9 * CELL, INVENTORY_Y + (slot / 9 - 1) * CELL,
                    Slot.Section.INVENTORY) {
                @Override
                public boolean isActive() {
                    return music;
                }
            });
        }
        for (int slot = 0; slot < 9; slot++) {
            addSlot(new Slot(inventory, slot, INVENTORY_X + slot * CELL, HOTBAR_Y, Slot.Section.HOTBAR) {
                @Override
                public boolean isActive() {
                    return music;
                }
            });
        }
        addDataSlots(data);
    }

    /** Client only: shows or hides the slots. */
    public void showMusic(boolean shown) {
        music = shown;
    }

    public static void open(ServerLevel level, BlockPos pos, ServerPlayer player) {
        BlockPos at = pos.immutable();
        MenuOpener.open(player, new SimpleMenuProvider((id, inventory, viewer) -> new DeskMenu(id, inventory, at,
                new Readings(level, at, player), player), Component.translatable("nerocoasters.desk.title")));
    }

    /** The values, read from the ride once a tick. */
    private static final class Readings implements ContainerData {

        private final ServerLevel level;
        private final BlockPos pos;
        private final ServerPlayer player;
        private int[] values = new int[DATA];
        private long readAt = Long.MIN_VALUE;
        private int said;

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
                values[SONG_SAID] = said;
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
        out[RUNNABLE] = TrackWork.mayRun(player, ride) ? 1 : 0;
        Park park = ride.park();
        out[MOST_PRICE] = mostPrice();
        out[PRICE] = Math.min(park.price(), out[MOST_PRICE]);
        out[PHOTO_PRICE] = Math.min(park.photoPrice(), out[MOST_PRICE]);
        out[EVERY] = park.every();
        out[MOBS] = park.mobs() ? 1 : 0;
        two(out, RUNS, park.runs());
        two(out, GUESTS, park.guests());
        two(out, TAKINGS, park.takings());
        out[MUSIC] = ride.music().choice();
        out[SONG_NOTES] = ride.music().song().size();
        out[SONG_SECONDS] = ride.music().song().seconds();
        out[FAMILY] = ride.livery().family().ordinal();
        for (Livery.Coat coat : Livery.Coat.values()) {
            out[PAINT + coat.ordinal()] = ride.livery().paint(coat);
        }
        if (ride.flat() != null) {
            flat(out, ride.flat());
            return out;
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

    /** What a desk shows of a flat ride in place of trains and track. */
    static void flat(int[] out, Flat flat) {
        out[FLAT] = flat.kind().ordinal() + 1;
        out[FLAT_SIZE] = flat.size();
    }

    private static int mostPrice() {
        return NeroCoastersConfig.ticketsEnabled() ? Math.min(Park.HIGHEST_PRICE, NeroCoastersConfig.maxTicketPrice()) : 0;
    }

    private static void two(int[] out, int at, long value) {
        int kept = (int) Math.min(Integer.MAX_VALUE, value);
        out[at] = Halves.low(kept);
        out[at + 1] = Halves.high(kept);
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

    /** One of the values that take two places. */
    public int both(int index) {
        return Halves.join(data.get(index), data.get(index + 1));
    }

    public int energy() {
        return both(ENERGY_LOW);
    }

    // ---- the words --------------------------------------------------------------------------------------------

    /** What the desk said last; null before it came. Client only. */
    public RidePayloads.@Nullable DeskInfo info() {
        return info;
    }

    /** Client only. */
    public void told(RidePayloads.DeskInfo said) {
        info = said;
    }

    @Override
    public void broadcastChanges() {
        super.broadcastChanges();
        if (viewer != null && viewer.level() instanceof ServerLevel level && level.getGameTime() >= lookAt) {
            lookAt = level.getGameTime() + LOOK_TICKS;
            Ride ride = RidePower.rideNear(level, pos);
            RidePayloads.DeskInfo now = ride == null ? new RidePayloads.DeskInfo(containerId, "", List.of(), List.of(),
                    false, "")
                    : new RidePayloads.DeskInfo(containerId, ride.name(), people.operators(viewer, ride),
                            people.near(viewer, ride, pos), DeskPeople.choice(viewer, ride), DeskPeople.company(viewer, ride));
            if (!now.equals(info) && CoasterNetwork.send(viewer, now)) {
                info = now;
            }
        }
    }

    /** {@code sender} typed a name for the ride at the desk they have open. */
    public static void named(RidePayloads.RideName sent, ServerPlayer sender) {
        if (!(sender.containerMenu instanceof DeskMenu desk) || desk.containerId != sent.menu()
                || !desk.stillValid(sender) || !desk.clicks.allows(System.nanoTime())) {
            return;
        }
        ServerLevel level = (ServerLevel) sender.level();
        Ride ride = RidePower.rideNear(level, desk.pos);
        if (ride == null) {
            return;
        }
        if (!TrackWork.mayEdit(sender, ride)) {
            TrackWork.say(sender, "not_yours");
            return;
        }
        String name = PlanCode.name(sent.name());
        if (!name.equals(ride.name())) {
            RideStore.get(level).setName(ride, name);
        }
        desk.lookAt = 0;
    }

    // ---- the buttons ------------------------------------------------------------------------------------------

    /** The button that changes the price by {@code step}, one of {@link #PRICE_STEPS}; -1 for any other. */
    public static int price(int step) {
        return button(BUTTON_PRICE, PRICE_STEPS, step);
    }

    /** The button that changes the price of a photo by {@code step}, one of {@link #PRICE_STEPS}; -1 for any other. */
    public static int photoPrice(int step) {
        return button(BUTTON_PHOTO_PRICE, PRICE_STEPS, step);
    }

    /** The button that changes the seconds between trains by {@code step}, one of {@link #EVERY_STEPS}. */
    public static int every(int step) {
        return button(BUTTON_EVERY, EVERY_STEPS, step);
    }

    private static int button(int first, int[] steps, int step) {
        for (int i = 0; i < steps.length; i++) {
            if (steps[i] == step) {
                return first + i;
            }
        }
        return -1;
    }

    /** Whether {@code button} runs the ride, which its operators may; everything else changes it. */
    static boolean runs(int button) {
        return switch (button) {
            case BUTTON_SEND, BUTTON_OPEN, BUTTON_STOP, BUTTON_DISPATCH, BUTTON_STORE, BUTTON_BRING_BACK, BUTTON_MOBS -> true;
            default -> button >= BUTTON_PRICE && button < BUTTON_PRICE + PRICE_STEPS.length
                    || button >= BUTTON_EVERY && button < BUTTON_EVERY + EVERY_STEPS.length || pricesPhotos(button);
        };
    }

    /** Whether the viewer may choose who is paid for the ride. Client only. */
    public boolean choosesPayee() {
        return info != null && info.choice();
    }

    private static boolean pricesPhotos(int button) {
        return button >= BUTTON_PHOTO_PRICE && button < BUTTON_PHOTO_PRICE + PRICE_STEPS.length;
    }

    /** The price or the seconds after {@code button}; {@code now} for a button that is no step. */
    static int stepped(int button, int now, int first, int[] steps, int least, int most) {
        int step = button - first;
        return step < 0 || step >= steps.length ? now : Math.max(least, Math.min(most, now + steps[step]));
    }

    /** Whether the desk runs a flat ride. */
    public boolean flat() {
        return is(FLAT);
    }

    /** The kind of flat ride, when it is one. */
    public FlatKind kind() {
        return FlatKind.byNumber(value(FLAT) - 1);
    }

    /** Whether {@code button} is about cars, trains or track, which a flat ride has not. */
    static boolean coasterOnly(int button) {
        return button >= BUTTON_TAKE_CAR && button <= BUTTON_BRING_BACK
                || button >= BUTTON_PAINT && button < BUTTON_PAINT + Livery.PAINTS;
    }

    /** Whether {@code button} would do something for this viewer now. */
    public boolean active(int button) {
        if (!is(RIDE) || flat() && coasterOnly(button) || !is(runs(button) ? RUNNABLE : EDITABLE)) {
            return false;
        }
        return switch (button) {
            case BUTTON_SEND -> is(READY);
            case BUTTON_TAKE_CAR -> value(CARS) > 0;
            case BUTTON_FEWER_TRAINS -> value(TRAINS) > 1;
            case BUTTON_MORE_TRAINS -> value(TRAINS) > 0 && value(TRAINS) < value(MOST_TRAINS);
            case BUTTON_STORE -> is(TRANSFER) && (is(STORING) || value(TRAINS) - value(STORED) > 1);
            case BUTTON_BRING_BACK -> value(STORED) > 0;
            case BUTTON_MUSIC + Music.SONG -> value(SONG_NOTES) > 0;
            case BUTTON_COPY -> !disk.getItem(0).isEmpty();
            default -> {
                if (button >= BUTTON_PRICE && button < BUTTON_PRICE + PRICE_STEPS.length) {
                    yield stepped(button, value(PRICE), BUTTON_PRICE, PRICE_STEPS, 0, value(MOST_PRICE)) != value(PRICE);
                }
                if (pricesPhotos(button)) {
                    yield stepped(button, value(PHOTO_PRICE), BUTTON_PHOTO_PRICE, PRICE_STEPS, 0, value(MOST_PRICE))
                            != value(PHOTO_PRICE);
                }
                yield button < BUTTON_EVERY || button >= BUTTON_EVERY + EVERY_STEPS.length || stepped(button, value(EVERY),
                        BUTTON_EVERY, EVERY_STEPS, Park.SHORTEST, Park.LONGEST) != value(EVERY);
            }
        };
    }

    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        Slot slot = slots.get(index);
        ItemStack stack = slot.getItem();
        ItemStack before = stack.copy();
        // From the disk's slot to the player, and from the player to it.
        if (stack.isEmpty() || !(index == 0 ? moveItemStackTo(stack, 1, slots.size(), true)
                : moveItemStackTo(stack, 0, 1, false))) {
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
    public void removed(Player player) {
        super.removed(player);
        if (player instanceof ServerPlayer) {
            clearContainer(player, disk);
        }
    }

    /** Copies the notes of the disk into the ride; the disk stays where it is. */
    private boolean copy(RideStore store, Ride ride) {
        SongReader.Result read = MusicDisk.read(disk.getItem(0));
        if (data instanceof Readings readings) {
            readings.said = read.said().ordinal() + 1;
        }
        if (read.song().size() == 0) {
            return false;
        }
        store.setMusic(ride, ride.music().with(read.song()));
        return true;
    }

    @Override
    public boolean stillValid(Player player) {
        return !(player instanceof ServerPlayer sp) || sp.isAlive()
                && sp.level().getBlockState(pos).is(ModBlocks.CONTROL_DESK.get())
                && sp.isWithinBlockInteractionRange(pos, REACH_BUFFER);
    }

    @Override
    public boolean clickMenuButton(Player player, int button) {
        // Older Minecraft sends one signed byte.
        int id = button & 255;
        if (!(player instanceof ServerPlayer sp) || !stillValid(sp) || !clicks.allows(System.nanoTime())) {
            return false;
        }
        ServerLevel level = (ServerLevel) sp.level();
        Ride ride = RidePower.rideNear(level, pos);
        RideRun run = RideServer.run(level, ride);
        if (run == null || ride.flat() != null && coasterOnly(id)) {
            return false;
        }
        if (id == BUTTON_PAYEE) {
            if (!DeskPeople.paid(sp, ride)) {
                return false;
            }
            RideStore.get(level).setPark(ride, ride.park().withCompany(
                    Businesses.next(sp.getUUID(), ride.park().company().orElse(null))));
            lookAt = 0;
            return true;
        }
        if (!(runs(id) ? TrackWork.mayRun(sp, ride) : TrackWork.mayEdit(sp, ride))) {
            TrackWork.say(sp, "not_yours");
            return false;
        }
        RideStore store = RideStore.get(level);
        switch (id) {
            case BUTTON_SEND -> {
                return run.send();
            }
            case BUTTON_OPEN -> TrackWork.setOpen(level, ride, !ride.open());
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
            case BUTTON_COPY -> {
                return copy(store, ride);
            }
            case BUTTON_MOBS -> store.setPark(ride, ride.park().withMobs(!ride.park().mobs()));
            default -> {
                if (runs(id)) {
                    Park park = ride.park();
                    int most = mostPrice();
                    // With tickets switched off on the server the prices stay as they were.
                    store.setPark(ride, pricesPhotos(id)
                            ? most == 0 ? park : park.withPhotoPrice(stepped(id, Math.min(park.photoPrice(), most),
                                    BUTTON_PHOTO_PRICE, PRICE_STEPS, 0, most))
                            : id >= BUTTON_EVERY
                            ? park.withEvery(stepped(id, park.every(), BUTTON_EVERY, EVERY_STEPS, Park.SHORTEST, Park.LONGEST))
                            : most == 0 ? park : park.withPrice(stepped(id, Math.min(park.price(), most), BUTTON_PRICE,
                                    PRICE_STEPS, 0, most)));
                    return true;
                }
                if (id >= BUTTON_MUSIC && id < BUTTON_COPY) {
                    store.setMusic(ride, ride.music().with(id - BUTTON_MUSIC));
                    return true;
                }
                if (id >= BUTTON_REMOVE) {
                    Park next = people.pressed(sp, ride, pos, id - BUTTON_REMOVE);
                    if (next == null) {
                        return false;
                    }
                    store.setPark(ride, next);
                    lookAt = 0;
                    return true;
                }
                Livery next = ride.livery().pressed(id - BUTTON_PAINT);
                return next != null && TrackWork.paint(level, ride, next, sp);
            }
        }
        return true;
    }
}
