package za.co.neroland.nerocoasters.gametest;

import java.util.List;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Container;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

import za.co.neroland.nerocoasters.block.PowerInletBlockEntity;
import za.co.neroland.nerocoasters.command.GalleryLayout;
import za.co.neroland.nerocoasters.entity.CarEntity;
import za.co.neroland.nerocoasters.menu.DeskMenu;
import za.co.neroland.nerocoasters.registry.ModBlocks;
import za.co.neroland.nerocoasters.registry.ModItems;
import za.co.neroland.nerocoasters.ride.Ride;
import za.co.neroland.nerocoasters.ride.RideStatus;
import za.co.neroland.nerocoasters.ride.RideStore;
import za.co.neroland.nerocoasters.ride.TrainState;
import za.co.neroland.nerocoasters.server.RideRun;
import za.co.neroland.nerocoasters.server.RideServer;
import za.co.neroland.nerocoasters.server.TrackWork;
import za.co.neroland.nerocoasters.track.Section;
import za.co.neroland.nerocoasters.track.TrackNode;
import za.co.neroland.nerolandcore.progression.ProgressionGates;

/** The gallery's ride, built by hand by a survival player with the items it takes, with a desk and power beside it. */
final class BuiltRide {

    /** The nodes of a ride for a gallery origin. */
    interface Layout {

        List<TrackNode> at(int x, int y, int z);
    }

    /** The gallery origin inside the {@code ride_field} structure. */
    private static final BlockPos ORIGIN = new BlockPos(52, 1, 5);
    private static final int TRACK_STACKS = 20;

    final GameTestHelper helper;
    final ServerLevel level;
    final ServerPlayer player;
    final BlockPos origin;
    final BlockPos desk;
    final BlockPos inlet;
    final BlockPos generator;
    final List<TrackNode> plan;

    BuiltRide(GameTestHelper helper) {
        this(helper, GalleryLayout::ride);
    }

    BuiltRide(GameTestHelper helper, Layout layout) {
        this.helper = helper;
        this.level = helper.getLevel();
        this.origin = helper.absolutePos(ORIGIN);
        this.desk = origin.offset(3, 1, 9);
        this.inlet = origin.offset(6, 1, 9);
        this.generator = inlet.east();
        this.plan = layout.at(origin.getX(), origin.getY(), origin.getZ());
        this.player = helper.makeMockServerPlayerInLevel();
        player.setGameMode(GameType.SURVIVAL);
        player.snapTo(origin.getX() + 4.5, origin.getY() + 1, origin.getZ() + 11.5, 180.0F, 0.0F);
        for (BlockPos pos : BlockPos.betweenClosed(origin.offset(0, 0, 8), origin.offset(10, 0, 13))) {
            level.setBlockAndUpdate(pos, Blocks.STONE.defaultBlockState());
        }
    }

    // ---- building ---------------------------------------------------------------------------------------------

    /** Places every node, joins them with the wrench and closes the circuit. */
    void layTrack() {
        ItemStack nodes = new ItemStack(ModItems.TRACK_NODE.get(), plan.size());
        for (TrackNode node : plan) {
            BlockPos pos = Ride.at(node);
            level.setBlockAndUpdate(pos.below(), Blocks.STONE.defaultBlockState());
            use(nodes, pos.below());
            level.setBlockAndUpdate(pos.below(), Blocks.AIR.defaultBlockState());
            check(level.getBlockState(pos).is(ModBlocks.TRACK_NODE.get()), "no node at " + pos);
        }
        check(nodes.isEmpty(), "every node takes one item");
        ItemStack wrench = new ItemStack(ModItems.TRACK_WRENCH.get());
        BlockPos first = Ride.at(plan.get(0));
        use(wrench, first);
        use(wrench, Ride.at(plan.get(1)));
        check(ride().nodes().size() == 1, "track costs Steel Track");
        give(ModItems.STEEL_TRACK.get(), TRACK_STACKS);
        for (int i = 0; i < plan.size(); i++) {
            use(wrench, Ride.at(plan.get(i)));
            use(wrench, Ride.at(plan.get((i + 1) % plan.size())));
        }
        Ride ride = ride();
        check(ride.closed() && ride.nodes().size() == plan.size(), "the circuit is not closed");
        int pieces = RideStore.get(level).pieces(ride).size();
        check(held(ModItems.STEEL_TRACK.get()) == TRACK_STACKS * 64 - pieces, "a piece of track costs one Steel Track");
        for (int i = 0; i < plan.size(); i++) {
            TrackNode now = ride.nodes().get(i);
            Section section = plan.get(i).section();
            if (now.section() != section) {
                check(TrackWork.change(level, ride, i, now.withSection(section), player), "node " + i + " did not change");
            }
        }
        check(player.getUUID().equals(ride.owner()), "the ride belongs to the player who built it");
    }

    void placeMachines() {
        use(new ItemStack(ModItems.CONTROL_DESK.get()), desk.below());
        use(new ItemStack(ModItems.POWER_INLET.get()), inlet.below());
        placeGenerator();
        check(level.getBlockState(desk).is(ModBlocks.CONTROL_DESK.get()), "no desk");
        check(level.getBlockState(inlet).is(ModBlocks.POWER_INLET.get()), "no inlet");
    }

    /** Sets a generator down beside the inlet with coal in it. */
    void placeGenerator() {
        use(new ItemStack(ModItems.RIDE_GENERATOR.get()), generator.below());
        check(level.getBlockEntity(generator) instanceof Container, "no generator");
        ((Container) level.getBlockEntity(generator)).setItem(0, new ItemStack(Items.COAL, 16));
    }

    /** Adds every car; false while the track is still being worked out. */
    boolean addCars() {
        RideRun run = run();
        if (run == null || run.track() == null) {
            return false;
        }
        ItemStack cars = new ItemStack(ModItems.STEEL_CAR.get(), GalleryLayout.CARS);
        for (int i = 0; i < GalleryLayout.CARS; i++) {
            use(cars, Ride.at(plan.get(0)));
        }
        check(ride().cars() == GalleryLayout.CARS && cars.isEmpty(), "the cars did not go on the train");
        return true;
    }

    /** Everything up to a train that waits in the station with power. */
    Steps steps() {
        return new Steps(helper, this::clear)
                .now(this::layTrack)
                .now(this::placeMachines)
                .then(this::addCars)
                .then(() -> run().ready() && run().energy() > 2000);
    }

    // ---- using it ---------------------------------------------------------------------------------------------

    /** Presses a button on the Control Desk. */
    void press(int button) {
        use(ItemStack.EMPTY, desk);
        check(player.containerMenu instanceof DeskMenu, "the desk did not open");
        check(player.containerMenu.clickMenuButton(player, button), "the desk refused button " + button);
        player.closeContainer();
    }

    /** Uses {@code stack} on a block. What the player held before is in the hand again afterwards. */
    void use(ItemStack stack, BlockPos pos) {
        ItemStack before = player.getMainHandItem();
        player.setItemInHand(InteractionHand.MAIN_HAND, stack);
        BlockHitResult hit = new BlockHitResult(Vec3.atCenterOf(pos).add(0, 0.5, 0), Direction.UP, pos, false);
        player.gameMode.useItemOn(player, level, stack, InteractionHand.MAIN_HAND, hit);
        player.setItemInHand(InteractionHand.MAIN_HAND, before);
    }

    Ride ride() {
        Ride ride = RideStore.get(level).at(Ride.at(plan.get(0)));
        check(ride != null, "the ride is gone");
        return ride;
    }

    RideRun run() {
        return RideServer.run(level, ride());
    }

    TrainState state() {
        return run().state();
    }

    RideStatus status() {
        return run().status();
    }

    PowerInletBlockEntity inlet() {
        return (PowerInletBlockEntity) level.getBlockEntity(inlet);
    }

    /** The player takes a seat in the front car. */
    void board() {
        car().interact(player, InteractionHand.MAIN_HAND, Vec3.ZERO);
        check(player.getVehicle() instanceof CarEntity, "the car takes no rider");
    }

    /** Where the front car is, seen from the gallery origin. */
    Vec3 front() {
        return car().position().subtract(Vec3.atLowerCornerOf(origin));
    }

    /** {@code guest} clicks a block with an empty hand. */
    void use(ServerPlayer guest, BlockPos pos) {
        BlockHitResult hit = new BlockHitResult(Vec3.atCenterOf(pos), Direction.SOUTH, pos, false);
        guest.gameMode.useItemOn(guest, level, ItemStack.EMPTY, InteractionHand.MAIN_HAND, hit);
    }

    CarEntity car() {
        AABB field = new AABB(origin).inflate(90, 40, 60);
        List<CarEntity> cars = level.getEntitiesOfClass(CarEntity.class, field,
                car -> car.ride() == ride().id() && car.index() == 0);
        check(cars.size() == 1, "there should be one front car, not " + cars.size());
        return cars.get(0);
    }

    private void give(Item item, int stacks) {
        for (int i = 0; i < stacks; i++) {
            player.getInventory().setItem(9 + i, new ItemStack(item, 64));
        }
    }

    int held(Item item) {
        return player.getInventory().countItem(item);
    }

    void check(boolean good, String otherwise) {
        helper.assertTrue(good, otherwise);
    }

    /** Whether {@code who} has a milestone. */
    boolean reached(ServerPlayer who, Identifier gate) {
        return ProgressionGates.isOpen(level.getServer(), who.getUUID(), gate);
    }

    void clear() {
        Ride ride = RideStore.get(level).at(Ride.at(plan.get(0)));
        if (ride != null) {
            TrackWork.removeShow(level, ride);
        }
        level.getServer().getPlayerList().remove(player);
    }
}
