package za.co.neroland.nerocoasters.gametest;

import java.util.List;
import java.util.Set;

import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.Container;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;

import za.co.neroland.nerocoasters.block.RideDesignerBlockEntity;
import za.co.neroland.nerocoasters.design.RidePlan;
import za.co.neroland.nerocoasters.menu.DesignerData;
import za.co.neroland.nerocoasters.menu.DesignerMenu;
import za.co.neroland.nerocoasters.registry.ModBlocks;
import za.co.neroland.nerocoasters.registry.ModItems;
import za.co.neroland.nerocoasters.ride.CartState;
import za.co.neroland.nerocoasters.ride.Livery;
import za.co.neroland.nerocoasters.ride.Material;
import za.co.neroland.nerocoasters.ride.Ride;
import za.co.neroland.nerocoasters.ride.RideStatus;
import za.co.neroland.nerocoasters.ride.RideStore;
import za.co.neroland.nerocoasters.ride.TrainState;
import za.co.neroland.nerocoasters.server.BuildRun;
import za.co.neroland.nerocoasters.server.PlanWork;
import za.co.neroland.nerocoasters.server.RideRun;
import za.co.neroland.nerocoasters.server.RideServer;
import za.co.neroland.nerocoasters.track.Section;
import za.co.neroland.nerocoasters.track.TrackNode;
import za.co.neroland.nerocoasters.track.Vec;

/** A Ride Designer, its plan and its Builder Cart on the {@code ride_field} structure. */
final class DesignerTests {

    private DesignerTests() {
    }

    /** A small round with a lift on its far side; one node is off the middle of its block. */
    static List<TrackNode> round(int x, int y, int z) {
        return List.of(node(x, y, z, 0, 3, 0, Section.STATION), node(x, y, z, 14, 3, 0, Section.TRACK),
                node(x, y, z, 20.3, 2.4, 6, Section.TRACK), node(x, y, z, 14, 2, 12, Section.LIFT),
                node(x, y, z, 0, 5, 12, Section.TRACK), node(x, y, z, -6, 4, 6, Section.TRACK));
    }

    private static TrackNode node(int x, int y, int z, double dx, double dy, double dz, Section section) {
        return TrackNode.free(new Vec(x + 0.5 + dx, y + 1.5 + dy, z + 4.5 + dz), section);
    }

    /** The designer with the plan on it, and what the player does there. */
    static final class Table {

        final BuiltRide built;
        final BlockPos designer;
        final BlockPos chest;

        Table(GameTestHelper helper) {
            this(helper, DesignerTests::round);
        }

        Table(GameTestHelper helper, BuiltRide.Layout layout) {
            this(helper, layout, 1);
        }

        /** @param up how high the designer stands over the ground */
        Table(GameTestHelper helper, BuiltRide.Layout layout, int up) {
            built = new BuiltRide(helper, layout);
            designer = built.origin.offset(4, up, 12);
            chest = designer.east();
        }

        void place() {
            built.use(new ItemStack(ModItems.RIDE_DESIGNER.get()), designer.below());
            built.check(built.level.getBlockState(designer).is(ModBlocks.RIDE_DESIGNER.get()), "no designer");
        }

        void plan() {
            plan(Livery.PLAIN);
        }

        void plan(Livery livery) {
            place();
            built.check(PlanWork.start(built.level, designer, RidePlan.of(built.plan, true, 1, livery), built.player),
                    "the plan was refused");
            built.check(ride() != null && ride().nodes().isEmpty(), "a plan is not a track");
        }

        Ride ride() {
            return RideStore.get(built.level).designedAt(designer);
        }

        RideRun run() {
            return RideServer.runNow(built.level, ride());
        }

        PlanWork.Known known() {
            return run().plan().known();
        }

        /** Whether the numbers of the plan are there. */
        boolean worked() {
            known();
            return !run().plan().working();
        }

        void dock() {
            built.use(new ItemStack(ModItems.BUILDER_CART.get()), designer);
            built.check(ride().works().cart() && ride().works().repairs(), "the cart did not dock");
        }

        /** Presses a button on the designer; whether it did something. */
        boolean press(int button) {
            built.use(ItemStack.EMPTY, designer);
            built.check(built.player.containerMenu instanceof DesignerMenu, "the designer did not open");
            built.player.containerMenu.broadcastChanges();
            boolean did = built.player.containerMenu.clickMenuButton(built.player, button);
            built.player.closeContainer();
            return did;
        }

        void put(BlockPos into, int slot, Item item, int count) {
            Container container = (Container) built.level.getBlockEntity(into);
            for (int left = count; left > 0; left -= 64) {
                container.setItem(slot++, new ItemStack(item, Math.min(64, left)));
            }
        }

        void stock(int nodes, int track, int supports) {
            stock(designer, Material.STEEL, nodes, track, supports);
        }

        void stock(BlockPos into, Material material, int nodes, int track, int supports) {
            put(into, 0, ModItems.TRACK_NODE.get(), nodes);
            put(into, 1, ModItems.trackOf(material), track);
            put(into, 9, ModItems.supportOf(material), supports);
        }

        int broken() {
            return ride().broken().size();
        }

        /** Every block of the track stands. */
        void whole(Ride ride) {
            built.check(ride.broken().isEmpty() && ride.closed(), "the ride is not whole");
            for (TrackNode node : ride.nodes()) {
                built.check(built.level.getBlockState(Ride.at(node)).is(ModBlocks.TRACK_NODE.get()), "a node is missing");
            }
            for (BlockPos pos : RideStore.get(built.level).pieces(ride)) {
                built.check(built.level.getBlockState(pos).is(ModBlocks.TRACK_PIECE.get()), "no track at " + pos);
            }
            for (BlockPos pos : RideStore.get(built.level).supports(ride)) {
                built.check(built.level.getBlockState(pos).is(ModBlocks.support(ride.livery().family().material()).get()),
                        "no support at " + pos);
            }
        }

        boolean dropped(Item item) {
            return !built.level.getEntitiesOfClass(ItemEntity.class, new AABB(designer).inflate(4),
                    e -> e.getItem().is(item)).isEmpty();
        }

        Steps steps() {
            return new Steps(built.helper, () -> {
                if (ride() != null && ride().nodes().isEmpty()) {
                    RideStore.get(built.level).remove(ride());
                }
                built.clear();
            });
        }
    }

    /**
     * The cart builds from the designer, waits when it has nothing more, goes on from a chest beside it, and later
     * mends a broken ride, which then opens again after an empty round.
     */
    static void cartBuildsAndRepairs(GameTestHelper helper) {
        Table table = new Table(helper);
        BuiltRide built = table.built;
        int[] track = new int[1];
        boolean[] ran = new boolean[1];
        table.steps().now(table::plan).then(table::worked).now(() -> {
            built.check(!table.press(DesignerData.BUTTON_BUILD), "nothing builds without a cart");
            table.dock();
            int[] need = table.known().need();
            built.check(need[0] == built.plan.size() && need[1] > 40, "wrong needs: " + need[0] + " " + need[1]);
            track[0] = need[1];
            table.stock(need[0], need[1] / 2, need[2]);
            built.player.getInventory().setItem(9, new ItemStack(ModItems.STEEL_CAR.get()));
            built.check(table.press(DesignerData.BUTTON_BUILD), "the build did not start");
            built.check(table.ride().works().plan() == null, "the plan is the track now");
            built.check(table.broken() == table.known().whole() || table.broken() > track[0], "nothing stands yet");
            built.check(table.run().status() == RideStatus.BUILDING, "it should say it is being built");
            built.check(table.ride().cars() == 1 && built.held(ModItems.STEEL_CAR.get()) == 0, "the car comes from the player");
        }).then(() -> table.run().build().halt() == BuildRun.Halt.MISSING).now(() -> {
            built.check(table.run().build().state() == CartState.WAITING, "the cart should wait");
            built.check(((RideDesignerBlockEntity) built.level.getBlockEntity(table.designer))
                    .countItem(ModItems.STEEL_TRACK.get()) == 0, "it stopped with track in stock");
            built.level.setBlockAndUpdate(table.chest, Blocks.CHEST.defaultBlockState());
            table.put(table.chest, 0, ModItems.STEEL_TRACK.get(), track[0] - track[0] / 2);
        }).then(() -> !table.ride().works().building()).now(() -> {
            table.whole(table.ride());
            built.check(((Container) built.level.getBlockEntity(table.chest)).isEmpty(), "one item for one block");
            built.check(((Container) built.level.getBlockEntity(table.designer)).isEmpty(), "one item for one block");
            built.placeMachines();
        }).then(() -> built.run().ready() && built.run().energy() > 2000).now(() -> {
            built.check(built.ride().open(), "a new ride is open");
            BlockPos gap = RideStore.get(built.level).pieces(built.ride()).stream()
                    .filter(pos -> pos.getZ() > built.origin.getZ() + 14).findFirst().orElseThrow();
            BlockPos node = Ride.at(built.plan.get(4));
            built.check(built.player.gameMode.destroyBlock(gap) && built.player.gameMode.destroyBlock(node),
                    "the track did not break");
            built.check(built.ride().nodes().size() == built.plan.size(), "a designed ride keeps its broken node");
            built.check(table.broken() == 2 && built.status() == RideStatus.BROKEN, "it should be broken");
            built.check(!built.ride().open(), "a broken ride closes");
        }).then(() -> table.run().build().halt() == BuildRun.Halt.MISSING).now(() -> table.stock(1, 1, 0))
                .then(() -> table.broken() == 0).now(() -> table.whole(built.ride())).then(() -> {
                    ran[0] |= built.state() == TrainState.RUNNING;
                    return built.ride().open();
                }).now(() -> built.check(ran[0], "it opens after an empty round only")).start();
    }

    /** Stop keeps what is built, a broken designer drops the cart, and the next one goes on; creative ends it at once. */
    static void buildStopsAndGoesOn(GameTestHelper helper) {
        Table table = new Table(helper);
        BuiltRide built = table.built;
        int[] left = new int[1];
        int[] ticks = new int[1];
        table.steps().now(table::plan).then(table::worked).now(() -> {
            table.dock();
            int[] need = table.known().need();
            table.stock(need[0], need[1], need[2]);
            built.check(table.press(DesignerData.BUTTON_BUILD), "the build did not start");
            left[0] = table.broken() - 8;
        }).then(() -> table.broken() <= left[0]).now(() -> {
            built.check(!table.press(DesignerData.BUTTON_FINISH_NOW), "only creative players finish at once");
            built.check(table.press(DesignerData.BUTTON_STOP), "the build did not stop");
            left[0] = table.broken();
        }).then(() -> ++ticks[0] > 60).now(() -> {
            built.check(table.broken() == left[0], "a stopped cart lays nothing");
            built.check(table.press(DesignerData.BUTTON_BUILD), "it should go on");
        }).then(() -> table.broken() < left[0]).now(() -> {
            Ride ride = table.ride();
            built.check(built.player.gameMode.destroyBlock(table.designer), "the designer did not break");
            built.check(ride.works().designer() == null && !ride.works().cart() && !ride.works().building(),
                    "nothing builds without a designer");
            built.check(table.dropped(ModItems.BUILDER_CART.get()), "the cart should drop");
            left[0] = ride.broken().size();
            table.place();
            built.use(ItemStack.EMPTY, table.designer);
            built.player.closeContainer();
            built.check(table.ride() == ride && ride.broken().size() == left[0], "the new designer takes the ride over");
            built.player.setGameMode(GameType.CREATIVE);
        }).then(table::worked).now(() -> built.check(table.press(DesignerData.BUTTON_FINISH_NOW), "it did not finish"))
                .then(() -> table.broken() == 0 && !table.ride().works().building())
                .now(() -> table.whole(table.ride())).start();
    }

    /** A free build lays everything but the block somebody took out of it: that one waits for material. */
    static void brokenBlocksOfAFreeBuildCost(GameTestHelper helper) {
        Table table = new Table(helper);
        BuiltRide built = table.built;
        BlockPos[] gap = new BlockPos[1];
        int[] left = new int[1];
        table.steps().now(() -> {
            built.player.setGameMode(GameType.CREATIVE);
            table.plan();
        }).then(table::worked).now(() -> {
            table.dock();
            built.check(table.press(DesignerData.BUTTON_BUILD), "the build did not start");
            left[0] = table.broken() - 12;
        }).then(() -> table.broken() <= left[0]).now(() -> {
            RideStore store = RideStore.get(built.level);
            gap[0] = store.pieces(table.ride()).stream().filter(pos -> !table.ride().broken().contains(pos)).findFirst()
                    .orElseThrow();
            built.player.setGameMode(GameType.SURVIVAL);
            built.check(built.player.gameMode.destroyBlock(gap[0]), "the track did not break");
            built.check(table.ride().owed().equals(Set.of(gap[0])), "it should cost now");
        }).then(() -> table.run().build().halt() == BuildRun.Halt.MISSING).now(() -> {
            built.check(table.ride().broken().equals(Set.of(gap[0])), "the rest should be built");
            table.stock(0, 1, 0);
        }).then(() -> !table.ride().works().building()).now(() -> {
            table.whole(table.ride());
            built.check(((Container) built.level.getBlockEntity(table.designer)).isEmpty(), "it should take the track");
        }).start();
    }

    /** A change to a ride that stands is a plan first; undo, redo and undo after the build all work. */
    static void plansChangeABuiltRide(GameTestHelper helper) {
        Table table = new Table(helper);
        BuiltRide built = table.built;
        table.steps().now(() -> {
            built.player.setGameMode(GameType.CREATIVE);
            table.plan();
        }).then(table::worked).now(() -> table.press(DesignerData.BUTTON_FINISH_NOW))
                .then(() -> table.broken() == 0 && !table.ride().works().building()).then(table::worked).now(() -> {
                    Set<BlockPos> stands = Set.copyOf(RideStore.get(built.level).pieces(table.ride()));
                    built.check(table.press(DesignerData.BUTTON_MOVE + 2), "the node did not move");
                    RidePlan plan = table.ride().works().plan();
                    built.check(plan != null && plan.nodes().get(0).pos().y() == built.plan.get(0).pos().y() + 1,
                            "the plan has the node one higher");
                    built.check(table.ride().nodes().equals(built.plan) && stands.equals(
                            Set.copyOf(RideStore.get(built.level).pieces(table.ride()))), "the track itself stays");
                    built.check(table.press(DesignerData.BUTTON_UNDO) && table.ride().works().plan() == null, "undo");
                    built.check(table.press(DesignerData.BUTTON_REDO) && plan.equals(table.ride().works().plan()), "redo");
                }).then(table::worked).now(() -> built.check(table.press(DesignerData.BUTTON_FINISH_NOW), "no build"))
                .then(() -> table.broken() == 0 && !table.ride().works().building()).then(table::worked).now(() -> {
                    table.whole(table.ride());
                    built.check(!table.ride().nodes().equals(built.plan), "the track did not change");
                    built.check(built.level.getBlockState(Ride.at(built.plan.get(0))).isAir()
                            || RideStore.get(built.level).at(Ride.at(built.plan.get(0))) != null, "the old node is left over");
                    built.check(table.press(DesignerData.BUTTON_UNDO), "undo after a build");
                    built.check(table.ride().works().plan().nodes().equals(built.plan), "undo brings the old track back");
                }).then(table::worked).now(() -> built.check(table.press(DesignerData.BUTTON_FINISH_NOW), "no build"))
                .then(() -> table.broken() == 0 && !table.ride().works().building()).now(() -> {
                    table.whole(table.ride());
                    built.check(table.ride().nodes().equals(built.plan), "the old track stands again");
                }).start();
    }

    /** A plan costs the cars of all its trains; those the track has no room for come back. */
    static void trainsWithoutRoomComeBack(GameTestHelper helper) {
        Table table = new Table(helper);
        BuiltRide built = table.built;
        table.steps().now(() -> {
            table.place();
            built.check(PlanWork.start(built.level, table.designer,
                    RidePlan.of(built.plan, true, 1, Livery.PLAIN).withTrains(3), built.player), "the plan was refused");
        }).then(table::worked).now(() -> {
            table.dock();
            built.player.getInventory().setItem(9, new ItemStack(ModItems.STEEL_CAR.get(), 2));
            built.check(table.press(DesignerData.BUTTON_BUILD), "the build did not start");
            built.check(built.held(ModItems.STEEL_CAR.get()) == 0, "the cars come from the player");
            built.check(table.ride().carItems() == 2, "two cars are there, not " + table.ride().carItems());
        }).then(() -> table.ride().trains() == 1).now(() -> built.check(table.dropped(ModItems.STEEL_CAR.get()),
                "the other train should come back")).start();
    }
}
