package za.co.neroland.nerocoasters.gametest;

import java.util.ArrayList;
import java.util.List;
import java.util.function.BooleanSupplier;

import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;

import za.co.neroland.nerocoasters.command.FamilyRow;
import za.co.neroland.nerocoasters.ride.Family;
import za.co.neroland.nerocoasters.ride.Livery;
import za.co.neroland.nerocoasters.ride.Ride;
import za.co.neroland.nerocoasters.ride.RideStore;
import za.co.neroland.nerocoasters.ride.TrainState;
import za.co.neroland.nerocoasters.server.RideServer;
import za.co.neroland.nerocoasters.server.TrackWork;
import za.co.neroland.nerocoasters.track.TrackNode;
import za.co.neroland.nerocoasters.track.Vec;

/** The row of small rides, one of every family, that the gallery and the demo world show. */
final class FamilyRowTests {

    /** Where the row starts inside the {@code ride_field} structure. */
    private static final BlockPos CORNER = new BlockPos(4, 1, 4);

    private FamilyRowTests() {
    }

    /** Every family's train leaves its station and comes back, and taking the row away leaves nothing behind. */
    static void everyFamilyGoesRound(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        BlockPos at = helper.absolutePos(CORNER);
        ServerPlayer player = helper.makeMockServerPlayerInLevel();
        List<Ride> rides = new ArrayList<>();
        List<BlockPos> blocks = new ArrayList<>();
        new Steps(helper, () -> {
            remove(level, rides);
            level.getServer().getPlayerList().remove(player);
        }).now(() -> {
            RideStore store = RideStore.get(level);
            for (Family family : Family.values()) {
                List<TrackNode> nodes = FamilyRow.ride(family, at.getX(), at.getY(), at.getZ());
                Ride ride = TrackWork.buildShow(level, nodes, FamilyRow.CARS, Livery.of(family));
                rides.add(ride);
                helper.assertTrue(ride.cars() == FamilyRow.CARS, family.id() + " has " + ride.cars() + " cars");
                helper.assertTrue(ride.livery().equals(Livery.of(family)), family.id() + " has other colours");
                helper.assertTrue(!store.supports(ride).isEmpty(), family.id() + " stands on nothing");
                blocks.addAll(store.pieces(ride));
                blocks.addAll(store.supports(ride));
            }
        }).then(new RoundTrip(level, player, rides)).now(() -> {
            remove(level, rides);
            for (BlockPos pos : blocks) {
                helper.assertTrue(level.getBlockState(pos).isAir(), "something was left at " + pos);
            }
        }).start();
    }

    /** Watches one ride after the other leave and come back, from the middle of it: a ride nobody is near stands still. */
    private static final class RoundTrip implements BooleanSupplier {

        private final ServerLevel level;
        private final ServerPlayer player;
        private final List<Ride> rides;
        private int at;
        private boolean out;

        RoundTrip(ServerLevel level, ServerPlayer player, List<Ride> rides) {
            this.level = level;
            this.player = player;
            this.rides = rides;
        }

        @Override
        public boolean getAsBoolean() {
            Ride ride = rides.get(at);
            Vec first = ride.nodes().get(0).pos();
            player.snapTo(first.x() + 3, first.y(), first.z() - 10, 180.0F, 0.0F);
            TrainState state = RideServer.runNow(level, ride).state();
            if (state == TrainState.RUNNING) {
                out = true;
            } else if (out && state == TrainState.BOARDING) {
                out = false;
                at++;
            }
            return at == rides.size();
        }
    }

    private static void remove(ServerLevel level, List<Ride> rides) {
        rides.forEach(ride -> TrackWork.removeShow(level, ride));
        rides.clear();
    }
}
