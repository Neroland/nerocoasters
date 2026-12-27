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

import org.jetbrains.annotations.Nullable;

import za.co.neroland.nerocoasters.registry.ModBlocks;
import za.co.neroland.nerocoasters.registry.ModMenus;
import za.co.neroland.nerocoasters.ride.Ride;
import za.co.neroland.nerocoasters.ride.RideTrack;
import za.co.neroland.nerocoasters.server.RideRun;
import za.co.neroland.nerocoasters.server.RideServer;
import za.co.neroland.nerocoasters.server.TrackWork;
import za.co.neroland.nerocoasters.track.Section;
import za.co.neroland.nerocoasters.track.TrackChain;
import za.co.neroland.nerocoasters.track.TrackNode;
import za.co.neroland.nerocoasters.track.Vec;

/**
 * A Track Node's settings: which way the track runs through it, how far it leans and what the stretch after it is. It
 * holds no items. Everything is synced as menu data, and every change is a vanilla menu button the server checks again:
 * the menu still valid, the node still there, the player's right to change the ride, and no more
 * than {@link ClickLimit} takes.
 */
public class NodeMenu extends AbstractContainerMenu {

    /** 0 = the track finds its own way through the node, 1 = steered. */
    public static final int STEERED = 0;
    /** Whole degrees: 0 south, 90 west, -180 to 179. */
    public static final int YAW = 1;
    /** Whole degrees up, -180 to 179; past 90 the track is upside down. */
    public static final int PITCH = 2;
    /** 0 = leans by itself, 1 = fixed. */
    public static final int LEANING = 3;
    /** Whole degrees, -180 to 179. */
    public static final int LEAN = 4;
    /** A {@link Section} by its number. */
    public static final int SECTION = 5;
    /** The node's place in its ride, from 1. */
    public static final int NUMBER = 6;
    public static final int COUNT = 7;
    public static final int CLOSED = 8;
    /** Whether the viewer may change this ride. */
    public static final int EDITABLE = 9;
    /** The number its section works with; 0 for a section without one. */
    public static final int SETTING = 10;
    private static final int DATA = 11;

    public static final int BUTTON_STEER = 0;
    public static final int BUTTON_FIX_LEAN = 1;
    public static final int BUTTON_REVERSE = 2;
    /** From here, one button for each of {@link #STEPS}. */
    public static final int BUTTON_SETTING = 3;
    /** From here, one button for each {@link Section}; room for sixteen. */
    public static final int BUTTON_SECTION = 10;
    /** From here, one button for each of {@link #STEPS}. */
    public static final int BUTTON_YAW = 26;
    public static final int BUTTON_PITCH = 32;
    public static final int BUTTON_LEAN = 38;
    public static final int[] STEPS = {-15, -5, -1, 1, 5, 15};

    private static final double REACH_BUFFER = 4.0;

    private final BlockPos pos;
    private final ContainerData data;
    private final ClickLimit clicks = new ClickLimit();

    /** The client's menu. */
    public NodeMenu(int containerId, Inventory inventory) {
        this(containerId, BlockPos.ZERO, new SimpleContainerData(DATA));
    }

    private NodeMenu(int containerId, BlockPos pos, ContainerData data) {
        super(ModMenus.NODE.get(), containerId);
        this.pos = pos;
        this.data = data;
        addDataSlots(data);
    }

    public static void open(ServerLevel level, BlockPos pos, ServerPlayer player) {
        if (TrackWork.rideOf(level, pos) == null) {
            TrackWork.say(player, "stray");
            return;
        }
        MenuOpener.open(player, new SimpleMenuProvider((id, inventory, viewer) -> new NodeMenu(id, pos.immutable(),
                view(level, pos.immutable(), player)), Component.translatable("nerocoasters.node.title")));
    }

    private static ContainerData view(ServerLevel level, BlockPos pos, ServerPlayer player) {
        return new ContainerData() {
            @Override
            public int get(int index) {
                Ride ride = ride(level, pos);
                if (ride == null) {
                    return 0;
                }
                int at = ride.indexOf(pos);
                TrackNode node = ride.nodes().get(at);
                return switch (index) {
                    case STEERED -> node.steered() ? 1 : 0;
                    case YAW -> Math.round(node.steered() ? node.yaw() : way(level, ride, at)[0]);
                    case PITCH -> Math.round(node.steered() ? node.pitch() : way(level, ride, at)[1]);
                    case LEANING -> node.leaning() ? 1 : 0;
                    case LEAN -> Math.round(node.lean());
                    case SECTION -> node.section().ordinal();
                    case NUMBER -> at + 1;
                    case COUNT -> ride.nodes().size();
                    case CLOSED -> ride.closed() ? 1 : 0;
                    case EDITABLE -> TrackWork.mayEdit(player, ride) ? 1 : 0;
                    case SETTING -> node.section().adjustable() ? node.setting() : 0;
                    default -> 0;
                };
            }

            @Override
            public void set(int index, int value) {
                // Changed by buttons only.
            }

            @Override
            public int getCount() {
                return DATA;
            }
        };
    }

    /** One of the values above, as last synced. */
    public int value(int index) {
        return data.get(index);
    }

    private static @Nullable Ride ride(ServerLevel level, BlockPos pos) {
        if (!level.getBlockState(pos).is(ModBlocks.TRACK_NODE.get())) {
            return null;
        }
        return TrackWork.rideOf(level, pos);
    }

    /** The yaw and pitch the track runs through node {@code index} with. */
    private static float[] way(ServerLevel level, Ride ride, int index) {
        RideRun run = RideServer.run(level, ride);
        RideTrack track = run == null ? null : run.track();
        if (track == null || track.path().nodes() <= index) {
            return new float[] {0, 0};
        }
        return way(track.path().direction(track.path().nodeAt(index)));
    }

    /** The yaw and pitch of {@code d}, in degrees. */
    static float[] way(Vec d) {
        return new float[] {(float) Math.toDegrees(Math.atan2(-d.x(), d.z())),
                (float) Math.toDegrees(Math.asin(Math.max(-1, Math.min(1, d.y()))))};
    }

    /** {@code node} after {@code button}; null for a button that changes no node. */
    static @Nullable TrackNode pressed(TrackNode node, int button, float yaw, float pitch) {
        if (button == BUTTON_STEER) {
            return node.steered() ? node.withDirection(false, 0, 0)
                    : node.withDirection(true, Math.round(yaw), Math.round(pitch));
        }
        if (button == BUTTON_FIX_LEAN) {
            return node.withLean(!node.leaning(), 0);
        }
        int section = button - BUTTON_SECTION;
        if (section >= 0 && section < Section.values().length) {
            return node.withSection(Section.byNumber(section));
        }
        int set = step(button, BUTTON_SETTING);
        if (set != 0) {
            Section kind = node.section();
            return kind.adjustable() ? node.withSection(kind, stepped(kind, node.setting(), set)) : null;
        }
        float fromYaw = node.steered() ? node.yaw() : Math.round(yaw);
        float fromPitch = node.steered() ? node.pitch() : Math.round(pitch);
        int step = step(button, BUTTON_YAW);
        if (step != 0) {
            return node.withDirection(true, TrackChain.wrap(fromYaw + step), fromPitch);
        }
        step = step(button, BUTTON_PITCH);
        if (step != 0) {
            return node.withDirection(true, fromYaw, TrackChain.wrap(fromPitch + step));
        }
        step = step(button, BUTTON_LEAN);
        return step == 0 ? null : node.withLean(true, TrackChain.wrap(node.lean() + step));
    }

    /**
     * A section's number changed by {@code step}, within its limits; never 0, which would mean the usual one. Only
     * brakes have it below their least: a crawl.
     */
    private static int stepped(Section kind, int from, int step) {
        if (kind == Section.BRAKE && step < 0 && from + step < kind.least()) {
            return 0;
        }
        int next = Math.max(kind.least(), Math.min(kind.most(), from + step));
        return next != 0 ? next : step > 0 ? 1 : -1;
    }

    private static int step(int button, int first) {
        int i = button - first;
        return i >= 0 && i < STEPS.length ? STEPS[i] : 0;
    }

    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        return ItemStack.EMPTY;
    }

    @Override
    public boolean stillValid(Player player) {
        return !(player instanceof ServerPlayer sp) || sp.isAlive()
                && sp.level().getBlockState(pos).is(ModBlocks.TRACK_NODE.get())
                && sp.isWithinBlockInteractionRange(pos, REACH_BUFFER);
    }

    @Override
    public boolean clickMenuButton(Player player, int id) {
        if (!(player instanceof ServerPlayer sp) || !stillValid(sp) || !clicks.allows(System.nanoTime())) {
            return false;
        }
        ServerLevel level = (ServerLevel) sp.level();
        Ride ride = ride(level, pos);
        if (ride == null) {
            return false;
        }
        if (id == BUTTON_REVERSE) {
            return TrackWork.reverse(level, ride, sp);
        }
        int index = ride.indexOf(pos);
        float[] way = way(level, ride, index);
        TrackNode next = pressed(ride.nodes().get(index), id, way[0], way[1]);
        return next != null && TrackWork.change(level, ride, index, next, sp);
    }
}
