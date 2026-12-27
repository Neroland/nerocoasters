package za.co.neroland.nerocoasters.gametest;

import java.util.List;
import java.util.Set;

import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.NbtOps;
import net.minecraft.nbt.Tag;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Container;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;

import za.co.neroland.nerocoasters.design.Presets;
import za.co.neroland.nerocoasters.design.Problem;
import za.co.neroland.nerocoasters.gametest.DesignerTests.Table;
import za.co.neroland.nerocoasters.menu.DeskMenu;
import za.co.neroland.nerocoasters.menu.DesignerData;
import za.co.neroland.nerocoasters.registry.ModBlocks;
import za.co.neroland.nerocoasters.registry.ModItems;
import za.co.neroland.nerocoasters.ride.Family;
import za.co.neroland.nerocoasters.ride.Livery;
import za.co.neroland.nerocoasters.ride.Material;
import za.co.neroland.nerocoasters.ride.Ride;
import za.co.neroland.nerocoasters.ride.RideStore;
import za.co.neroland.nerocoasters.server.TrackWork;
import za.co.neroland.nerocoasters.track.Support;
import za.co.neroland.nerocoasters.track.TrackNode;
import za.co.neroland.nerocoasters.track.Vec;

/** The kinds of coaster in the world: their ready-made rides, hanging track, their cars, their paint and their material. */
final class FamilyTests {

    /** How far around the designer the ready-made rides may go, in chunks. */
    private static final int CHUNKS = 14;
    /** Above the barriers around the field of the test. */
    private static final int UP = 50;
    private static final List<Item> PARTS = List.of(ModItems.TRACK_NODE.get(), ModItems.STEEL_TRACK.get(),
            ModItems.TIMBER_TRACK.get(), ModItems.STEEL_SUPPORT.get(), ModItems.TIMBER_SUPPORT.get(), ModItems.STEEL_CAR.get(),
            ModItems.MINE_TRAIN_CAR.get());

    private FamilyTests() {
    }

    private static boolean built(Table table) {
        return table.broken() == 0 && !table.ride().works().building();
    }

    /** The ready-made ride of every kind is planned without a problem and built in one go. */
    static void aRideOfEveryKind(GameTestHelper helper) {
        Table table = new Table(helper, DesignerTests::round, UP);
        BuiltRide built = table.built;
        int x = table.designer.getX() >> 4;
        int z = table.designer.getZ() >> 4;
        Runnable away = () -> {
            Ride ride = table.ride();
            if (ride != null) {
                TrackWork.removeShow(built.level, ride);
            }
            built.level.setBlockAndUpdate(table.designer, Blocks.AIR.defaultBlockState());
        };
        Steps steps = new Steps(helper, () -> {
            away.run();
            built.level.setBlockAndUpdate(table.designer.below(), Blocks.AIR.defaultBlockState());
            force(built, x, z, false);
            built.clear();
        });
        steps.now(() -> {
            force(built, x, z, true);
            built.player.setGameMode(GameType.CREATIVE);
            built.level.setBlockAndUpdate(table.designer.below(), Blocks.STONE.defaultBlockState());
            built.player.snapTo(table.designer.getX() + 0.5, table.designer.getY(), table.designer.getZ() + 1.5, 180, 0);
        });
        for (Family family : Family.values()) {
            int preset = 0;
            while (Presets.family(preset) != family) {
                preset++;
            }
            int button = DesignerData.BUTTON_PRESET + preset;
            steps.now(() -> {
                table.place();
                built.check(table.press(button), family + " was refused");
            }).then(() -> table.ride() != null && table.worked()).now(() -> {
                List<Problem> problems = table.known().report().problems().stream().map(f -> f.problem()).toList();
                built.check(problems.isEmpty(), family + " has " + problems);
                built.check(table.press(DesignerData.BUTTON_FINISH_NOW), family + " was not built");
            }).then(() -> built(table)).now(() -> {
                Ride ride = table.ride();
                table.whole(ride);
                built.check(ride.livery().equals(Livery.of(family)) && ride.cars() > 0, "it should be a " + family);
                built.check(!ride.works().supports().isEmpty() && ride.works().supports().stream()
                        .allMatch(support -> support.reaches() == family.hangs()), family + " has the wrong supports");
                away.run();
            });
        }
        steps.start();
    }

    private static void force(BuiltRide built, int x, int z, boolean on) {
        for (int i = -CHUNKS; i <= CHUNKS; i++) {
            for (int j = -CHUNKS; j <= CHUNKS; j++) {
                built.level.setChunkForced(x + i, z + j, on);
            }
        }
    }

    private static List<TrackNode> high(int x, int y, int z) {
        return DesignerTests.round(x, y + 4, z);
    }

    /**
     * Hanging track stands on posts beside it, for exactly what it takes. A broken post stops the ride until it is mended,
     * a post put up by hand holds track too, and only cars that hang go on the train.
     */
    static void hangingTrackStands(GameTestHelper helper) {
        Table table = new Table(helper, FamilyTests::high);
        BuiltRide built = table.built;
        BlockPos[] post = new BlockPos[1];
        int[] posts = new int[1];
        table.steps().now(() -> table.plan(Livery.of(Family.INVERTED))).then(table::worked).now(() -> {
            built.check(table.known().report().problems().stream().noneMatch(f -> f.problem() == Problem.NO_ROOM
                    || f.problem().stopsBuilding()), "problems: " + table.known().report().problems());
            table.dock();
            int[] need = table.known().need();
            built.check(need[2] > 0, "no supports");
            table.stock(table.designer, Material.ALLOY, need[0], need[1], need[2]);
            built.check(table.press(DesignerData.BUTTON_BUILD), "the build did not start");
        }).then(() -> built(table)).then(() -> built.run().track() != null).now(() -> {
            Ride ride = table.ride();
            table.whole(ride);
            built.check(((Container) built.level.getBlockEntity(table.designer)).isEmpty(), "one item for one block");
            built.check(ride.works().supports().stream().allMatch(Support::reaches), "the posts should stand beside it");
            table.press(DesignerData.BUTTON_REPAIRS);
            post[0] = RideStore.get(built.level).supports(ride).iterator().next();
            built.check(built.player.gameMode.destroyBlock(post[0]), "the post did not break");
            built.check(built.held(ModItems.STEEL_SUPPORT.get()) + dropped(built, ModItems.STEEL_SUPPORT.get()) == 1,
                    "a post is one item");
            built.check(ride.broken().equals(Set.of(post[0])), "it should be broken");
            ItemStack mend = new ItemStack(ModItems.STEEL_SUPPORT.get(), 2);
            built.use(mend, post[0].below());
            built.check(ride.broken().isEmpty() && mend.getCount() == 1, "the post was not mended for one support");
            // Only a car that hangs goes on.
            ItemStack wing = new ItemStack(ModItems.WING_CAR.get());
            built.use(wing, Ride.at(built.plan.get(0)));
            ItemStack steel = new ItemStack(ModItems.STEEL_CAR.get());
            built.use(steel, Ride.at(built.plan.get(0)));
            built.check(wing.getCount() == 1 && steel.getCount() == 1 && ride.cars() == 0
                    && ride.livery().family() == Family.INVERTED, "the wrong car went on");
            ItemStack hung = new ItemStack(ModItems.INVERTED_CAR.get());
            built.use(hung, Ride.at(built.plan.get(0)));
            built.check(hung.isEmpty() && ride.cars() == 1, "the right car did not go on");
            built.check(TrackWork.removeCar(built.level, ride, built.player)
                    && built.held(ModItems.INVERTED_CAR.get()) == 1, "the car did not come back");
        }).then(() -> built.run().track() != null && !built.run().busy()).now(() -> {
            // A post by hand, three blocks beside the station and two above it.
            Ride ride = table.ride();
            posts[0] = ride.works().supports().size();
            Vec at = built.plan.get(0).pos();
            int top = (int) Math.floor(at.y()) + (int) Support.RISE;
            BlockPos foot = BlockPos.containing(at.x(), top - 3, at.z() - 3);
            while (RideStore.get(built.level).at(foot.above(3)) != null) {
                foot = foot.west();
            }
            built.level.setBlockAndUpdate(foot.below(), Blocks.STONE.defaultBlockState());
            for (int i = 0; i <= 3; i++) {
                built.check(ride.works().supports().size() == posts[0], "it holds before it is high enough");
                built.use(new ItemStack(ModItems.STEEL_SUPPORT.get()), foot.above(i - 1));
            }
            built.check(ride.works().supports().size() == posts[0] + 1, "the post does not hold the track");
            Support last = ride.works().supports().get(posts[0]);
            built.check(last.reaches() && last.bottom() == foot.getY() && RideStore.get(built.level).at(foot) == ride,
                    "it should reach over from its foot: " + last);
            table.whole(ride);
        }).start();
    }

    private static int dropped(BuiltRide built, Item item) {
        return built.level.getEntitiesOfClass(ItemEntity.class, new AABB(built.origin).inflate(60)).stream()
                .filter(e -> e.getItem().is(item)).mapToInt(e -> e.getItem().getCount()).sum();
    }

    /** Everything of the ride's material that is not built in: with the player, in the designer and the chest, on the ground. */
    private static int[] loose(Table table) {
        int[] out = new int[PARTS.size()];
        for (int i = 0; i < out.length; i++) {
            Item item = PARTS.get(i);
            out[i] = table.built.held(item) + dropped(table.built, item);
            for (BlockPos pos : List.of(table.designer, table.chest)) {
                if (table.built.level.getBlockEntity(pos) instanceof Container container) {
                    out[i] += container.countItem(item);
                }
            }
        }
        return out;
    }

    /** What is loose and what stands of each part. */
    private static int[] all(Table table) {
        int[] out = loose(table);
        Ride ride = table.ride();
        RideStore store = RideStore.get(table.built.level);
        boolean timber = ride.livery().family().material() == Material.TIMBER;
        out[0] += (int) ride.nodes().stream().filter(n -> !ride.broken().contains(Ride.at(n))).count();
        out[timber ? 2 : 1] += (int) store.pieces(ride).stream().filter(p -> !ride.broken().contains(p)).count();
        out[timber ? 4 : 3] += (int) store.supports(ride).stream().filter(p -> !ride.broken().contains(p)).count();
        out[timber ? 6 : 5] += ride.cars();
        return out;
    }

    /** A steel ride made a mine train and back, with a stop on the way: nothing is lost and nothing comes from nowhere. */
    static void anotherMaterialLosesNothing(GameTestHelper helper) {
        Table table = new Table(helper);
        BuiltRide built = table.built;
        int[][] whole = new int[1][];
        int[] left = new int[1];
        Runnable same = () -> built.check(java.util.Arrays.equals(whole[0], all(table)), "there were "
                + java.util.Arrays.toString(whole[0]) + " and are " + java.util.Arrays.toString(all(table)));
        table.steps().now(table::plan).then(table::worked).now(() -> {
            table.dock();
            int[] need = table.known().need();
            table.stock(need[0], need[1], need[2]);
            built.level.setBlockAndUpdate(table.chest, Blocks.CHEST.defaultBlockState());
            table.stock(table.chest, Material.TIMBER, 0, need[1], need[2]);
            built.player.getInventory().setItem(9, new ItemStack(ModItems.STEEL_CAR.get()));
            built.player.getInventory().setItem(10, new ItemStack(ModItems.MINE_TRAIN_CAR.get()));
            whole[0] = loose(table);
            built.check(table.press(DesignerData.BUTTON_BUILD), "the build did not start");
            same.run();
        }).then(() -> built(table)).then(table::worked).now(() -> {
            same.run();
            built.check(table.press(DesignerData.BUTTON_FAMILY + Family.MINE_TRAIN.ordinal()), "the kind did not change");
            built.check(table.ride().livery().family() == Family.STEEL, "a plan changes nothing that stands");
        }).then(table::worked).now(() -> {
            built.check(table.press(DesignerData.BUTTON_BUILD), "the track was not laid anew");
            built.check(table.ride().livery().family() == Family.MINE_TRAIN && table.ride().cars() == 1, "a mine train");
            same.run();
            left[0] = table.broken() - 10;
        }).then(() -> table.broken() <= left[0]).now(() -> {
            built.check(table.press(DesignerData.BUTTON_STOP), "the build did not stop");
            same.run();
            built.check(table.press(DesignerData.BUTTON_UNDO), "undo after a build");
        }).then(table::worked).now(() -> {
            built.check(table.press(DesignerData.BUTTON_REDO), "redo");
            built.check(table.press(DesignerData.BUTTON_BUILD), "it should go on");
            same.run();
        }).then(() -> built(table)).then(table::worked).now(() -> {
            table.whole(table.ride());
            same.run();
            built.check(table.press(DesignerData.BUTTON_FAMILY + Family.STEEL.ordinal()), "the kind did not change back");
        }).then(table::worked).now(() -> {
            built.check(table.press(DesignerData.BUTTON_BUILD), "the track was not laid anew");
            same.run();
        }).then(() -> built(table)).now(() -> {
            table.whole(table.ride());
            same.run();
        }).start();
    }

    /** Paint goes on in the designer and at the desk, only for those who may change the ride, and it is saved with it. */
    static void paintStays(GameTestHelper helper) {
        Table table = new Table(helper);
        BuiltRide built = table.built;
        int trackRed = Livery.Coat.TRACK.ordinal() * Livery.PAINTS + 15;
        int carsLime = Livery.Coat.CARS.ordinal() * Livery.PAINTS + 6;
        int postsBlack = Livery.Coat.SUPPORTS.ordinal() * Livery.PAINTS + 16;
        table.steps().now(() -> {
            built.player.setGameMode(GameType.CREATIVE);
            table.plan();
            built.check(table.press(DesignerData.BUTTON_PAINT + trackRed), "the plan took no paint");
        }).then(table::worked).now(() -> table.press(DesignerData.BUTTON_FINISH_NOW)).then(() -> built(table)).now(() -> {
            built.check(table.ride().livery().equals(new Livery(Family.STEEL, 15, 0, 0)), "the ride is not painted");
            // What stands is painted at once. A press travels as one signed byte on older Minecraft.
            built.check(table.press((byte) (DesignerData.BUTTON_PAINT + carsLime)), "the cars took no paint");
            built.check(table.ride().works().plan() == null && table.ride().livery().cars() == 6, "it needs no plan");
            built.placeMachines();
        }).then(() -> built.run().ready()).now(() -> {
            built.press(DeskMenu.BUTTON_PAINT + postsBlack);
            Livery painted = new Livery(Family.STEEL, 15, 16, 6);
            built.check(table.ride().livery().equals(painted), "the desk did not paint");
            built.check(built.run().ready(), "paint does not stop the train");
            ServerPlayer other = helper.makeMockServerPlayerInLevel();
            other.setGameMode(GameType.SURVIVAL);
            built.check(!TrackWork.paint(built.level, table.ride(), Livery.PLAIN, other), "a stranger painted it");
            built.level.getServer().getPlayerList().remove(other);
            Tag saved = RideStore.CODEC.encodeStart(NbtOps.INSTANCE, RideStore.get(built.level)).getOrThrow();
            Ride loaded = RideStore.CODEC.parse(NbtOps.INSTANCE, saved).getOrThrow().ride(table.ride().id());
            built.check(loaded != null && loaded.livery().equals(painted), "the paint is not saved");
        }).start();
    }
}
