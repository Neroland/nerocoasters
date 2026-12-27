package za.co.neroland.nerocoasters.gametest;

import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;

import za.co.neroland.nerocoasters.menu.DeskMenu;
import za.co.neroland.nerocoasters.registry.ModBlocks;
import za.co.neroland.nerocoasters.registry.ModItems;
import za.co.neroland.nerocoasters.ride.RideStatus;
import za.co.neroland.nerocoasters.ride.RideStore;
import za.co.neroland.nerocoasters.ride.TrainState;

/** A whole ride on the {@code ride_field} structure, from the first node to the train back in its station. */
final class RideTests {

    /** No train is this fast, in blocks a tick: a longer step means it was put somewhere. */
    private static final double JUMP = 3;
    /** Longer than the ride's own patience with a train that stands still. */
    private static final int LONG_CUT = 260;

    private RideTests() {
    }

    /** Follows the front car and fails when it jumps. */
    private static final class Follower {

        private final BuiltRide built;
        private Vec3 last;
        private double highest;
        private double fastest;

        Follower(BuiltRide built) {
            this.built = built;
        }

        Vec3 look() {
            Vec3 now = built.front();
            if (last != null) {
                double step = now.distanceTo(last);
                built.check(step < JUMP, "the train jumped " + step + " blocks to " + now);
                fastest = Math.max(fastest, step);
            }
            last = now;
            highest = Math.max(highest, now.y);
            return now;
        }

        /** Whether the train is back; it must have been over the hill and fast, and may not stop on the way. */
        boolean back() {
            look();
            TrainState state = built.state();
            if (state == TrainState.RUNNING) {
                return false;
            }
            built.check(state == TrainState.BOARDING, "the train stopped on the way: " + state + " at " + last);
            built.check(highest > 17, "the train never climbed the lift");
            built.check(fastest * 20 > 12, "the train never got fast");
            built.check(last.x > 0 && last.x < 21, "the train is not in the station but at " + last);
            return true;
        }
    }

    /**
     * Built, powered by the generator and sent from the desk, the train goes round and stops in the station; then it
     * goes round once more with a rider, who cannot get off on the way.
     */
    static void trainComesBack(GameTestHelper helper) {
        BuiltRide built = new BuiltRide(helper);
        Follower follower = new Follower(built);
        built.steps().now(() -> {
            built.check(built.status() == RideStatus.BOARDING, "the ride is not ready: " + built.status());
            built.check(built.run().inlets() == 1, "one inlet feeds the ride");
            built.press(DeskMenu.BUTTON_SEND);
            built.check(built.state() == TrainState.RUNNING, "the desk did not send the train");
        }).then(follower::back).now(() -> {
            built.board();
            // A redstone signal beside the desk sends it again, once.
            built.level.setBlockAndUpdate(built.desk.north(), Blocks.REDSTONE_BLOCK.defaultBlockState());
            built.check(built.state() == TrainState.RUNNING, "a redstone signal should send the train");
        }).then(() -> built.front().y > 9).now(() -> {
            built.check(built.run().riders() == 1, "the rider is not on the train");
            built.check(built.player.getVehicle() != null, "the rider fell off");
        }).start();
    }

    /** A broken piece holds the train where it is; Steel Track used beside the gap mends it and the train goes on. */
    static void breakStopsAndRepairResumes(GameTestHelper helper) {
        BuiltRide built = new BuiltRide(helper);
        Follower follower = new Follower(built);
        BlockPos[] gap = new BlockPos[1];
        Vec3[] held = new Vec3[1];
        int[] ticks = new int[1];
        built.steps().now(() -> built.press(DeskMenu.BUTTON_SEND)).then(() -> follower.look().y > 12).now(() -> {
            // Away from the train, on the far side of the ride.
            gap[0] = RideStore.get(built.level).pieces(built.ride()).stream()
                    .filter(pos -> pos.getZ() > built.origin.getZ() + 36 && pos.getX() < built.origin.getX())
                    .findFirst().orElseThrow();
            built.check(built.player.gameMode.destroyBlock(gap[0]), "the piece did not break");
            built.check(built.status() == RideStatus.BROKEN, "a missing piece should stop the ride: " + built.status());
        }).then(() -> built.state() == TrainState.STOPPED).now(() -> held[0] = follower.look()).then(() -> {
            built.check(follower.look().distanceTo(held[0]) < 0.01, "a stopped train should not move");
            return ++ticks[0] > LONG_CUT;
        }).now(() -> {
            ItemStack track = new ItemStack(ModItems.STEEL_TRACK.get(), 2);
            BlockPos beside = RideStore.get(built.level).pieces(built.ride()).stream()
                    .filter(pos -> !pos.equals(gap[0]) && pos.closerThan(gap[0], 3)).findFirst().orElseThrow();
            built.use(track, beside);
            built.check(built.level.getBlockState(gap[0]).is(ModBlocks.TRACK_PIECE.get()), "the gap is not mended");
            built.check(track.getCount() == 1, "a repair costs one Steel Track");
        }).then(() -> built.state() == TrainState.RUNNING).then(follower::back).start();
    }

    /** With the power cut the chain holds the train on the lift, however long; it climbs on once there is power. */
    static void powerCutHoldsTheTrain(GameTestHelper helper) {
        BuiltRide built = new BuiltRide(helper);
        Follower follower = new Follower(built);
        Vec3[] held = new Vec3[1];
        int[] ticks = new int[1];
        built.steps().now(() -> built.press(DeskMenu.BUTTON_SEND)).then(() -> follower.look().y > 9).now(() -> {
            built.level.setBlockAndUpdate(built.generator, Blocks.AIR.defaultBlockState());
            built.inlet().take(built.inlet().stored());
        }).then(() -> {
            follower.look();
            return built.state() == TrainState.NO_POWER;
        }).now(() -> {
            held[0] = follower.look();
            built.check(built.status() == RideStatus.NO_POWER, "the ride has no power: " + built.status());
        }).then(() -> {
            built.check(follower.look().distanceTo(held[0]) < 0.05, "the chain should hold the train");
            return ++ticks[0] > LONG_CUT;
        }).now(built::placeGenerator).then(() -> {
            follower.look();
            return built.state() == TrainState.RUNNING;
        }).then(follower::back).start();
    }
}
