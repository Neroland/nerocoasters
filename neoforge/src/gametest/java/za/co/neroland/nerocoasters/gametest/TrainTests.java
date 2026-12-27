package za.co.neroland.nerocoasters.gametest;

import java.util.ArrayList;
import java.util.List;
import java.util.function.BiPredicate;

import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import za.co.neroland.nerocoasters.entity.CarEntity;
import za.co.neroland.nerocoasters.menu.DeskMenu;
import za.co.neroland.nerocoasters.registry.ModBlocks;
import za.co.neroland.nerocoasters.registry.ModItems;
import za.co.neroland.nerocoasters.ride.Dispatch;
import za.co.neroland.nerocoasters.ride.Family;
import za.co.neroland.nerocoasters.ride.Livery;
import za.co.neroland.nerocoasters.ride.Ride;
import za.co.neroland.nerocoasters.ride.RideStatus;
import za.co.neroland.nerocoasters.ride.RideStore;
import za.co.neroland.nerocoasters.ride.Traffic;
import za.co.neroland.nerocoasters.ride.TrainState;
import za.co.neroland.nerocoasters.server.RideRun;
import za.co.neroland.nerocoasters.server.RideServer;
import za.co.neroland.nerocoasters.server.TrackWork;
import za.co.neroland.nerocoasters.server.WorldGravity;
import za.co.neroland.nerocoasters.track.Section;
import za.co.neroland.nerocoasters.track.TrackNode;
import za.co.neroland.nerocoasters.track.Vec;

/** Several trains on one ride, and track that moves, on the {@code ride_field} structure. */
final class TrainTests {

    private static final int CARS = 3;
    /** No car is this fast, in blocks a tick: a longer step means it was put somewhere. */
    private static final double JUMP = 3;
    private static final int CUT = 120;
    /** A share of Earth's gravity. */
    private static final double WEAK = 0.4;

    private TrainTests() {
    }

    // ---- the rides --------------------------------------------------------------------------------------------

    private static TrackNode n(BlockPos at, double x, double y, double z, Section section) {
        return TrackNode.free(new Vec(at.getX() + x + 0.5, at.getY() + y + 0.5, at.getZ() + z + 0.5), section);
    }

    /** A family ride with a brake before its station, where a train can wait, and {@code home} as its last node. */
    private static List<TrackNode> hills(BlockPos at, TrackNode home) {
        return List.of(n(at, 0, 0, 0, Section.STATION), n(at, 20, 0, 0, Section.TRACK), n(at, 26, 1, 0, Section.LIFT),
                n(at, 62, 23, 0, Section.TRACK), n(at, 76, 24, 7, Section.TRACK), n(at, 80, 23, 20, Section.TRACK),
                n(at, 66, 14, 32, Section.TRACK), n(at, 48, 2, 34, Section.TRACK), n(at, 28, 11, 34, Section.TRACK),
                n(at, 8, 1, 34, Section.TRACK), n(at, -12, 6, 32, Section.TRACK), n(at, -28, 3, 18, Section.BLOCK),
                home.section() == Section.TRANSFER ? n(at, -34, 1, 4, Section.BRAKE) : n(at, -24, 1, 2, Section.BRAKE),
                home);
    }

    private static List<TrackNode> blocks(BlockPos at) {
        return hills(at, n(at, -10, 0, 0, Section.TRACK));
    }

    private static List<TrackNode> transfer(BlockPos at) {
        return hills(at, n(at, -20, 0, 0, Section.TRANSFER));
    }

    private static List<TrackNode> drop(BlockPos at) {
        BlockPos up = at.above(8);
        return List.of(n(up, 0, 0, 0, Section.STATION), n(up, 20, 0, 0, Section.TRACK), n(up, 24, 0, 0, Section.LAUNCH),
                n(up, 50, 0, 0, Section.TRACK), n(up, 70, 0, 20, Section.TRACK), n(up, 50, 0, 40, Section.BRAKE),
                n(up, 36, 0, 40, Section.DROP), n(up, 20, 0, 40, Section.TRACK), n(up, 10, -6, 40, Section.CABLE),
                n(up, -6, 0, 40, Section.TRACK), n(up, -24, 0, 20, Section.BRAKE));
    }

    /** The table needs 8 blocks on both sides of the track it stands in. */
    private static List<TrackNode> turntable(BlockPos origin) {
        BlockPos at = origin.south(5);
        return List.of(n(at, 0, 0, 0, Section.STATION), n(at, 20, 0, 0, Section.BOOSTER),
                n(at, 30, 0, 0, Section.TURNTABLE), n(at, 46, 0, 0, Section.TRACK), n(at, 38, 0, 10, Section.BOOSTER),
                n(at, 38, 0, 18, Section.TRACK), n(at, 20, 0, 34, Section.BOOSTER), n(at, 0, 0, 34, Section.TRACK),
                n(at, -20, 0, 17, Section.BRAKE));
    }

    private static List<TrackNode> spur(BlockPos at) {
        BlockPos west = at.west(30);
        return List.of(n(west, 0, 0, 0, Section.STATION), n(west, 20, 0, 0, Section.LAUNCH),
                n(west, 50, 0, 0, Section.TRACK), n(west, 66, 0, 0, Section.TRACK), n(west, 100, 14, 0, Section.SPUR),
                n(west, 44, 0, 14, Section.TRACK), n(west, 20, 0, 24, Section.BOOSTER), n(west, 0, 0, 24, Section.TRACK),
                n(west, -14, 0, 12, Section.BRAKE));
    }

    // ---- looking at trains ------------------------------------------------------------------------------------

    /** The cars of a ride, by train and place in it; every look checks that none jumped or left its neighbours. */
    private static final class Watch {

        private final GameTestHelper helper;
        private final ServerLevel level;
        private final Ride ride;
        private final AABB field;
        private Vec3[][] last;

        Watch(GameTestHelper helper, Ride ride) {
            this.helper = helper;
            this.level = helper.getLevel();
            this.ride = ride;
            this.field = new AABB(Ride.at(ride.nodes().get(0))).inflate(140, 60, 90);
        }

        RideRun run() {
            return RideServer.runNow(level, ride);
        }

        List<CarEntity> cars() {
            return level.getEntitiesOfClass(CarEntity.class, field, car -> car.ride() == ride.id());
        }

        Vec3[][] look() {
            Vec3[][] now = new Vec3[ride.trains()][ride.cars()];
            List<CarEntity> cars = cars();
            helper.assertTrue(cars.size() == ride.carItems(), cars.size() + " cars, not " + ride.carItems());
            cars.forEach(car -> now[car.train()][car.index()] = car.position());
            double apart = ride.forces(1).spacing();
            for (int t = 0; t < now.length; t++) {
                for (int c = 0; c < now[t].length; c++) {
                    if (last != null) {
                        double step = now[t][c].distanceTo(last[t][c]);
                        helper.assertTrue(step < JUMP, "car " + c + " of train " + t + " jumped " + step + " to " + now[t][c]);
                    }
                    if (c > 0) {
                        double gap = now[t][c].distanceTo(now[t][c - 1]);
                        helper.assertTrue(gap > apart * 0.6 && gap < apart * 1.2,
                                "car " + c + " of train " + t + " is " + gap + " from the next at " + now[t][c]);
                    }
                }
            }
            last = now;
            return now;
        }

        /** The two trains keep clear of each other. */
        void apart() {
            Vec3[][] now = look();
            for (Vec3 a : now[0]) {
                for (Vec3 b : now[1]) {
                    helper.assertTrue(a.distanceTo(b) > 2.5, "the trains touch at " + a + " and " + b);
                }
            }
        }

        /** Whether the cars are out: they come up a tick after the track is worked out. */
        boolean out() {
            return run().traffic() != null && cars().size() == ride.carItems();
        }

        Traffic.Train train(int number) {
            for (Traffic.Train train : run().traffic().trains()) {
                if (train.number() == number) {
                    return train;
                }
            }
            throw helper.assertionException("train " + number + " is not on the ride");
        }

        double laps(int number) {
            return train(number).motion().distance / run().track().path().length();
        }
    }

    // ---- the tests --------------------------------------------------------------------------------------------

    /**
     * An empty lap opens a mended ride with two trains on it. Then both go round three times and never touch, and a
     * train that comes home with a rider gets the station that an empty one stands in.
     */
    static void twoTrainsShareARide(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        RideStore store = RideStore.get(level);
        BlockPos at = helper.absolutePos(new BlockPos(40, 1, 5));
        ServerPlayer player = near(helper, at);
        Ride ride = TrackWork.buildShow(level, blocks(at), CARS, Livery.of(Family.STEEL), 2);
        Watch watch = new Watch(helper, ride);
        double[] from = new double[2];
        int[] rider = {-1};
        new Steps(helper, () -> clear(level, player, ride)).now(() -> {
            helper.assertTrue(ride.trains() == 2, "two trains");
            store.setDispatch(ride, Dispatch.BY_HAND);
            store.setOpen(ride, false);
            store.setWorks(ride, ride.works().withReopen(true));
        }).then(watch::out).then(() -> {
            watch.apart();
            return ride.open();
        }).now(() -> {
            helper.assertTrue(!ride.works().reopen(), "one lap is enough");
            helper.assertTrue(watch.laps(0) > 0.9 || watch.laps(1) > 0.9, "it opened without a lap");
            store.setDispatch(ride, Dispatch.NON_STOP);
            from[0] = watch.laps(0);
            from[1] = watch.laps(1);
        }).then(() -> {
            watch.apart();
            return watch.laps(0) - from[0] > 3 && watch.laps(1) - from[1] > 3;
        }).now(() -> store.setDispatch(ride, Dispatch.BY_HAND)).then(() -> {
            watch.apart();
            for (int i = 0; i < 2; i++) {
                if (watch.train(i).state() == TrainState.BOARDING && watch.train(1 - i).state() == TrainState.WAITING) {
                    rider[0] = i;
                }
            }
            return rider[0] >= 0;
        }).now(() -> {
            CarEntity car = watch.cars().stream().filter(c -> c.train() == rider[0] && c.index() == 1).findFirst()
                    .orElseThrow();
            car.interact(player, InteractionHand.MAIN_HAND, Vec3.ZERO);
            helper.assertTrue(player.getVehicle() == car, "the car takes no rider");
            helper.assertTrue(watch.run().send(), "the train did not leave");
        }).then(() -> {
            watch.apart();
            return watch.train(rider[0]).state() == TrainState.WAITING
                    && watch.train(1 - rider[0]).state() == TrainState.BOARDING;
        }).then(() -> {
            watch.apart();
            return watch.train(rider[0]).state() == TrainState.BOARDING;
        }).now(() -> helper.assertTrue(player.getVehicle() instanceof CarEntity, "the rider fell off")).start();
    }

    /** A drop track, a turntable, a spur and a transfer track: a train goes round each with its cars in line. */
    static void movingTrackGoesRound(GameTestHelper helper) {
        BlockPos at = helper.absolutePos(new BlockPos(52, 1, 4));
        ServerPlayer player = near(helper, at);
        List<Runnable> clean = new ArrayList<>();
        Steps steps = new Steps(helper, () -> {
            clean.forEach(Runnable::run);
            helper.getLevel().getServer().getPlayerList().remove(player);
        });
        around(helper, steps, clean, drop(at), (watch, cars) -> cars[1].y < at.getY() + 3.5);
        around(helper, steps, clean, turntable(at), (watch, cars) -> watch.run().traffic().phase(0) == 1);
        around(helper, steps, clean, spur(at), (watch, cars) -> watch.train(0).motion().turns > 0);
        around(helper, steps, clean, transfer(at), (watch, cars) -> cars[0].x < at.getX() - 18);
        steps.start();
    }

    /** One lap of one ride, on which {@code there} has to be true at some time. */
    private static void around(GameTestHelper helper, Steps steps, List<Runnable> clean, List<TrackNode> nodes,
            BiPredicate<Watch, Vec3[]> there) {
        ServerLevel level = helper.getLevel();
        Watch[] watch = new Watch[1];
        boolean[] was = new boolean[1];
        steps.now(() -> {
            Ride ride = TrackWork.buildShow(level, nodes, CARS, Livery.of(Family.STEEL));
            watch[0] = new Watch(helper, ride);
            clean.add(() -> TrackWork.removeShow(level, ride));
            RideStore.get(level).setDispatch(ride, Dispatch.BY_HAND);
        }).then(() -> watch[0].out() && watch[0].run().send()).then(() -> {
            was[0] |= there.test(watch[0], watch[0].look()[0]);
            TrainState state = watch[0].run().state();
            helper.assertTrue(state == TrainState.RUNNING || state == TrainState.BOARDING, "it stopped: " + state);
            return state == TrainState.BOARDING;
        }).now(() -> {
            helper.assertTrue(was[0], "the train never came to the " + nodes.stream().map(TrackNode::section).toList());
            helper.assertTrue(watch[0].laps(0) > 0.9, "that was no lap");
            clean.remove(0).run();
        });
    }

    /**
     * A turntable: what cannot work is refused, a hole in the table stops the ride until it is mended, and without power
     * it stands still half way and goes on with the train afterwards.
     */
    static void aTurntableStopsAndGoesOn(GameTestHelper helper) {
        BuiltRide built = new BuiltRide(helper, (x, y, z) -> turntable(new BlockPos(x, y, z)));
        Watch[] watch = new Watch[1];
        double[] held = new double[1];
        int[] ticks = new int[1];
        built.steps().now(() -> {
            watch[0] = new Watch(helper, built.ride());
            List<TrackNode> nodes = built.ride().nodes();
            built.check(!TrackWork.change(built.level, built.ride(), 4, nodes.get(4).withSection(Section.SPUR),
                    built.player), "a spur right behind a turntable");
            built.check(!TrackWork.addTrain(built.level, built.ride(), built.player), "there is room for one train only");
            built.check(!TrackWork.store(built.level, built.ride(), built.player), "there is no transfer track");
            BlockPos table = RideStore.get(built.level).pieces(built.ride()).stream()
                    .filter(pos -> RideStore.get(built.level).swept(built.ride()).contains(pos)
                            && pos.getX() == built.origin.getX() + 41).findFirst().orElseThrow();
            BlockPos beside = RideStore.get(built.level).pieces(built.ride()).stream()
                    .filter(pos -> !pos.equals(table) && pos.closerThan(table, 3)).findFirst().orElseThrow();
            built.check(built.player.gameMode.destroyBlock(table), "the table did not break");
            built.check(built.status() == RideStatus.BROKEN, "a hole in the table stops the ride: " + built.status());
            built.use(new ItemStack(ModItems.STEEL_TRACK.get()), beside);
            built.check(built.level.getBlockState(table).is(ModBlocks.TRACK_PIECE.get()), "the table is not mended");
        }).then(() -> watch[0].out() && built.run().ready()).now(() -> built.press(DeskMenu.BUTTON_SEND)).then(() -> {
            watch[0].look();
            double phase = built.run().traffic().phase(0);
            return phase > 0.3 && phase < 0.7;
        }).now(() -> cut(built)).then(() -> {
            watch[0].look();
            return built.status() == RideStatus.NO_POWER;
        }).now(() -> held[0] = built.run().traffic().phase(0)).then(() -> {
            watch[0].look();
            built.check(built.run().traffic().phase(0) == held[0], "the table turned without power");
            return ++ticks[0] > CUT;
        }).now(built::placeGenerator).then(() -> {
            watch[0].look();
            return built.state() == TrainState.BOARDING;
        }).now(() -> built.check(watch[0].laps(0) > 0.9, "that was no lap")).start();
    }

    /** Without power on its launch a train waits, and comes home once there is power again. */
    static void aLaunchWaitsForPower(GameTestHelper helper) {
        BuiltRide built = new BuiltRide(helper, (x, y, z) -> drop(new BlockPos(x, y, z)));
        Watch[] watch = new Watch[1];
        int[] ticks = new int[1];
        built.steps().now(() -> watch[0] = new Watch(helper, built.ride())).then(() -> watch[0].out())
                .now(() -> built.press(DeskMenu.BUTTON_SEND))
                .then(() -> watch[0].look()[0][0].x > built.origin.getX() + 26).now(() -> cut(built)).then(() -> {
                    watch[0].look();
                    return built.state() == TrainState.NO_POWER;
                }).then(() -> {
                    watch[0].look();
                    return ++ticks[0] > CUT;
                }).now(built::placeGenerator).then(() -> {
                    watch[0].look();
                    return built.state() == TrainState.BOARDING;
                }).now(() -> built.check(watch[0].laps(0) > 0.9, "that was no lap")).start();
    }

    /** A second train costs its cars, is stored and stays stored, comes back on the ride and is given back. */
    static void aTrainIsStoredAndComesBack(GameTestHelper helper) {
        BuiltRide built = new BuiltRide(helper, (x, y, z) -> transfer(new BlockPos(x, y, z)));
        built.steps().now(() -> {
            Ride ride = built.ride();
            int cars = ride.cars();
            RideStore.get(built.level).setDispatch(ride, Dispatch.NON_STOP);
            built.check(!TrackWork.store(built.level, ride, built.player), "the last train stays on the ride");
            built.check(!TrackWork.removeTrain(built.level, ride, built.player), "the last train stays");
            built.player.getInventory().setItem(40, new ItemStack(ModItems.STEEL_CAR.get(), cars - 1));
            built.check(!TrackWork.addTrain(built.level, ride, built.player), "a train costs all its cars");
            built.check(built.held(ModItems.STEEL_CAR.get()) == cars - 1, "it took some of them");
            built.player.getInventory().setItem(40, new ItemStack(ModItems.STEEL_CAR.get(), cars));
            built.check(TrackWork.addTrain(built.level, ride, built.player), "the train was refused");
            built.check(built.held(ModItems.STEEL_CAR.get()) == 0 && ride.carItems() == 2 * cars, "it costs its cars");
        }).then(() -> built.run().traffic() != null && built.run().traffic().trains().size() == 2).now(() -> {
            built.check(TrackWork.store(built.level, built.ride(), built.player), "no train will be stored");
        }).then(() -> built.ride().away() != 0).now(() -> {
            // The same as leaving and coming back: the ride starts again from what is saved.
            built.check(TrackWork.change(built.level, built.ride(), 8, built.ride().nodes().get(8), built.player), "no change");
        }).then(() -> built.run().ready() && built.run().traffic() != null && !built.run().traffic().away().isEmpty())
                .now(() -> built.check(built.run().traffic().trains().size() == 1, "one train is on the ride"))
                .then(() -> TrackWork.bringBack(built.level, built.ride(), built.player))
                .then(() -> built.ride().away() == 0 && built.run().traffic().trains().size() == 2).now(() -> {
                    int cars = built.ride().cars();
                    built.check(TrackWork.removeTrain(built.level, built.ride(), built.player), "the train was not taken off");
                    built.check(built.held(ModItems.STEEL_CAR.get()) == cars && built.ride().trains() == 1, "its cars come back");
                }).start();
    }

    /** Cuts the power for good. */
    private static void cut(BuiltRide built) {
        built.level.setBlockAndUpdate(built.generator, Blocks.AIR.defaultBlockState());
        built.inlet().take(built.inlet().stored());
    }

    /** Somebody to run the rides for: a ride nobody is near stands still. */
    private static ServerPlayer near(GameTestHelper helper, BlockPos at) {
        ServerPlayer player = helper.makeMockServerPlayerInLevel();
        player.snapTo(at.getX() + 10.5, at.getY() + 1, at.getZ() + 8.5, 180.0F, 0.0F);
        return player;
    }

    private static void clear(ServerLevel level, ServerPlayer player, Ride ride) {
        player.stopRiding();
        TrackWork.removeShow(level, ride);
        level.getServer().getPlayerList().remove(player);
    }

    /** Where little pulls the train a lap takes longer, and a change of the world waits until nobody is out. */
    static void weakWorld(GameTestHelper helper) {
        BuiltRide built = new BuiltRide(helper);
        AABB field = new AABB(built.origin).inflate(90, 40, 60);
        long[] laps = new long[3];
        WorldGravity.use((level, pos) -> field.contains(Vec3.atCenterOf(pos)) ? WEAK : 1);
        new Steps(helper, () -> {
            WorldGravity.use(null);
            built.clear();
        }).now(built::layTrack).now(built::placeMachines).then(built::addCars)
                .then(() -> built.run().ready() && built.run().energy() > 2000).now(() -> {
            built.check(Math.abs(built.run().gravity() - WEAK) < 1.0E-6, "it runs at " + built.run().gravity() + " g");
            built.board();
            built.check(built.run().send(), "the train did not leave");
            laps[0] = built.level.getGameTime();
        }).then(() -> built.front().y > 9).now(() -> WorldGravity.use(null)).then(() -> {
            boolean back = built.state() == TrainState.BOARDING;
            built.check(back || built.run().gravity() < 1, "the gravity changed under a rider");
            return back;
        }).now(() -> laps[1] = built.level.getGameTime()).then(() -> built.run().gravity() == 1 && built.run().ready())
                .then(() -> built.run().energy() > 2000).now(() -> {
            built.player.stopRiding();
            built.board();
            built.check(built.run().send(), "the train did not leave again");
            laps[2] = built.level.getGameTime();
        }).then(() -> built.front().y > 9).then(() -> built.state() == TrainState.BOARDING).now(() -> {
            long weak = laps[1] - laps[0];
            long earth = built.level.getGameTime() - laps[2];
            built.check(weak > earth * 1.15, "a lap took " + weak + " ticks there and " + earth + " here");
        }).start();
    }
}
