package za.co.neroland.nerocoasters.menu;

import java.util.ArrayList;
import java.util.List;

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

import za.co.neroland.nerocoasters.registry.ModBlocks;
import za.co.neroland.nerocoasters.registry.ModMenus;
import za.co.neroland.nerocoasters.ride.Photo;
import za.co.neroland.nerocoasters.server.PhotoBook;

/**
 * The photos a player can take at a Photo Booth: their own, and nobody else's. They choose for each whether their name
 * goes on it. It holds no items.
 */
public class PhotoBoothMenu extends AbstractContainerMenu {

    /** How many photos it shows. */
    public static final int PHOTOS = 4;
    /** The values of one photo: 1 when there is one, then its family and numbers. */
    public static final int THERE = 0;
    public static final int FAMILY = 1;
    /** Tenths of a block a second. */
    public static final int SPEED = 2;
    /** Hundredths of a G. */
    public static final int FORCE = 3;
    /** Blocks. */
    public static final int HEIGHT = 4;
    /** In credits; 0 is free. */
    public static final int PRICE = 5;
    public static final int VALUES = 6;
    public static final int DATA = PHOTOS * VALUES;

    /** From here, one for each photo: take it with the player's name on it, or without. */
    public static final int BUTTON_NAMED = 0;
    public static final int BUTTON_PLAIN = PHOTOS;

    private static final double REACH_BUFFER = 4.0;

    private final BlockPos pos;
    private final ContainerData data;
    private final ClickLimit clicks = new ClickLimit();

    /** The client's menu. */
    public PhotoBoothMenu(int containerId, Inventory inventory) {
        this(containerId, BlockPos.ZERO, new SimpleContainerData(DATA));
    }

    private PhotoBoothMenu(int containerId, BlockPos pos, ContainerData data) {
        super(ModMenus.PHOTO_BOOTH.get(), containerId);
        this.pos = pos;
        this.data = data;
        addDataSlots(data);
    }

    public static void open(ServerLevel level, BlockPos pos, ServerPlayer player) {
        BlockPos at = pos.immutable();
        MenuOpener.open(player, new SimpleMenuProvider((id, inventory, viewer) -> new PhotoBoothMenu(id, at,
                new Readings(level, player)), Component.translatable("nerocoasters.photo_booth.title")));
    }

    /** The values, read from the player's photos once a tick. */
    private static final class Readings implements ContainerData {

        private final ServerLevel level;
        private final ServerPlayer player;
        /** What the player sees. */
        private Photo[] photos = new Photo[PHOTOS];
        private int[] values = new int[DATA];
        private long readAt = Long.MIN_VALUE;

        Readings(ServerLevel level, ServerPlayer player) {
            this.level = level;
            this.player = player;
        }

        @Override
        public int get(int index) {
            if (readAt != level.getGameTime()) {
                readAt = level.getGameTime();
                List<Photo> now = PhotoBook.of(player);
                photos = arranged(photos, now);
                values = read(photos);
                for (int i = 0; i < PHOTOS; i++) {
                    values[i * VALUES + PRICE] = photos[i] == null ? 0 : PhotoBook.price(player, now.indexOf(photos[i]));
                }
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

    /**
     * The photos of {@code now} in their places on the screen. One that was there stays in its place, so a photo that
     * comes in or runs out never puts another one under the player's mouse; an empty place is null.
     */
    static Photo[] arranged(Photo[] shown, List<Photo> now) {
        Photo[] out = new Photo[PHOTOS];
        List<Photo> left = new ArrayList<>(now);
        for (int i = 0; i < PHOTOS; i++) {
            if (shown[i] != null && left.remove(shown[i])) {
                out[i] = shown[i];
            }
        }
        for (int i = 0; i < PHOTOS && !left.isEmpty(); i++) {
            if (out[i] == null) {
                out[i] = left.remove(0);
            }
        }
        return out;
    }

    static int[] read(Photo[] photos) {
        int[] out = new int[DATA];
        for (int i = 0; i < PHOTOS; i++) {
            Photo photo = photos[i];
            if (photo == null) {
                continue;
            }
            int at = i * VALUES;
            out[at + THERE] = 1;
            out[at + FAMILY] = photo.livery().family().ordinal();
            out[at + SPEED] = Halves.one(photo.speed(), 10);
            out[at + FORCE] = Halves.one(photo.force(), 100);
            out[at + HEIGHT] = Halves.one(photo.height(), 1);
        }
        return out;
    }

    /** One of the values of photo {@code photo}, as last synced. */
    public int value(int photo, int index) {
        return data.get(photo * VALUES + index);
    }

    public boolean has(int photo) {
        return value(photo, THERE) != 0;
    }

    @Override
    public boolean clickMenuButton(Player player, int button) {
        if (!(player instanceof ServerPlayer sp) || button < 0 || button >= 2 * PHOTOS || !stillValid(sp)
                || !clicks.allows(System.nanoTime()) || !(data instanceof Readings readings)) {
            return false;
        }
        Photo wanted = readings.photos[button % PHOTOS];
        int at = wanted == null ? -1 : PhotoBook.of(sp).indexOf(wanted);
        return at >= 0 && PhotoBook.take(sp, at, button < BUTTON_PLAIN);
    }

    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        return ItemStack.EMPTY;
    }

    @Override
    public boolean stillValid(Player player) {
        return !(player instanceof ServerPlayer sp) || sp.isAlive()
                && sp.level().getBlockState(pos).is(ModBlocks.PHOTO_BOOTH.get())
                && sp.isWithinBlockInteractionRange(pos, REACH_BUFFER);
    }
}
