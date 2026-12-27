package za.co.neroland.nerocoasters.gametest;

import java.util.List;

import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;

import net.minecraft.client.CameraType;
import net.minecraft.client.gui.screens.worldselection.WorldCreationUiState;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;

import za.co.neroland.nerocoasters.entity.CarEntity;
import za.co.neroland.nerocoasters.ride.Dispatch;
import za.co.neroland.nerocoasters.ride.Ride;
import za.co.neroland.nerocoasters.ride.RideStore;
import za.co.neroland.nerocoasters.server.TrackWork;
import za.co.neroland.nerocoasters.track.Section;
import za.co.neroland.nerocoasters.track.TrackNode;
import za.co.neroland.nerocoasters.track.Vec;

/**
 * DEV ONLY: rides a coaster with a loop once round in a real client, in first and then in third person, and fails when
 * the rider is not carried or does not come back. Its pictures (every second of the ride) go to the run directory's
 * {@code screenshots}.
 */
@SuppressWarnings("UnstableApiUsage")
public final class FirstRideClientGameTest implements FabricClientGameTest {

    private static final int EVERY = 20;
    private static final int LAP = 1400;

    @Override
    public void runTest(ClientGameTestContext context) {
        if (za.co.neroland.nerocoasters.client.SpeedClientGameTest.asked() || Boolean.getBoolean("neroland.gallery.capture") || Boolean.getBoolean("neroland.demo.capture")) {
            return;
        }
        try (TestSingleplayerContext world = context.worldBuilder()
                .adjustSettings(settings -> {
                    settings.setGameMode(WorldCreationUiState.SelectedGameMode.CREATIVE);
                    settings.setAllowCommands(true);
                })
                .create()) {
            context.getInput().resizeWindow(1280, 720);
            context.runOnClient(mc -> {
                mc.options.bobView().set(false);
                mc.options.renderDistance().set(6);
            });
            world.getServer().runCommand("time set noon");
            world.getServer().runCommand("execute as @a run tp @s 0 -58 0 0 0");
            context.waitTicks(40);
            world.getServer().runOnServer(server -> TrackWork.buildShow(level(server), loop(), 3));
            context.waitTicks(200);
            context.takeScreenshot("ride_built");
            getOn(context, world);
            lap(context, world, CameraType.FIRST_PERSON, "first");
            lap(context, world, CameraType.THIRD_PERSON_BACK, "third");
        }
    }

    /** Walks into the standing train, which stops the player, and gets on and off with the keys the screen names. */
    private static void getOn(ClientGameTestContext context, TestSingleplayerContext world) {
        world.getServer().runCommand("fill -6 -60 -4 22 -60 3 stone");
        world.getServer().runOnServer(server -> send(server, Dispatch.WITH_RIDERS));
        context.waitFor(mc -> !mc.level.getEntitiesOfClass(CarEntity.class, mc.player.getBoundingBox().inflate(30),
                car -> !car.locked()).isEmpty(), LAP);
        context.waitTicks(40);
        double x = context.computeOnClient(mc -> mc.level.getEntitiesOfClass(CarEntity.class,
                mc.player.getBoundingBox().inflate(60)).get(0).getBoundingBox().getCenter().x);
        world.getServer().runCommand("gamemode survival @a");
        world.getServer().runCommand("execute as @a run tp @s " + x + " -59 -2 0 5");
        // Until the chat has faded.
        context.waitTicks(230);
        context.takeScreenshot("ride_get_on");
        context.getInput().holdKeyFor(options -> options.keyUp, 40);
        context.runOnClient(mc -> {
            // The middle of the track is at 4.5.
            if (mc.player.getZ() > 3.6 || mc.player.getY() > -58.5) {
                throw new AssertionError("the train did not stop the player: " + mc.player.position() + " "
                        + mc.level.getEntitiesOfClass(CarEntity.class, mc.player.getBoundingBox().inflate(3)).stream()
                                .map(CarEntity::getBoundingBox).toList());
            }
        });
        context.takeScreenshot("ride_blocked");
        context.getInput().pressKey(options -> options.keyUse);
        context.waitTicks(30);
        context.takeScreenshot("ride_seated");
        context.runOnClient(mc -> {
            if (!(mc.player.getVehicle() instanceof CarEntity)) {
                throw new AssertionError("a click on the train takes no seat");
            }
        });
        context.getInput().holdKeyFor(options -> options.keyShift, 5);
        context.waitTicks(20);
        context.takeScreenshot("ride_got_off");
        context.runOnClient(mc -> {
            if (mc.player.isPassenger()) {
                throw new AssertionError("sneaking does not get the player off");
            }
        });
        world.getServer().runCommand("gamemode creative @a");
        world.getServer().runOnServer(server -> send(server, Dispatch.NON_STOP));
    }

    private static void send(MinecraftServer server, Dispatch when) {
        RideStore store = RideStore.get(level(server));
        store.setDispatch(store.rides().iterator().next(), when);
    }

    private static void lap(ClientGameTestContext context, TestSingleplayerContext world, CameraType camera,
            String name) {
        context.runOnClient(mc -> mc.options.setCameraType(camera));
        world.getServer().runOnServer(FirstRideClientGameTest::board);
        boolean left = false;
        for (int tick = 0; tick < LAP; tick += EVERY) {
            context.waitTicks(EVERY);
            context.takeScreenshot("ride_" + name + String.format("_%03d", tick / EVERY));
            double x = context.computeOnClient(mc -> {
                if (!(mc.player.getVehicle() instanceof CarEntity)) {
                    throw new AssertionError("the rider is not in a car");
                }
                return mc.player.getX();
            });
            left |= x > 60;
            if (left && x < 22 && x > 0) {
                context.waitTicks(60);
                return;
            }
        }
        throw new AssertionError("the train did not come back");
    }

    static void board(MinecraftServer server) {
        ServerLevel level = level(server);
        ServerPlayer player = server.getPlayerList().getPlayers().get(0);
        Ride ride = RideStore.get(level).rides().iterator().next();
        CarEntity front = level.getEntitiesOfClass(CarEntity.class, player.getBoundingBox().inflate(120),
                car -> car.ride() == ride.id() && car.index() == 0).get(0);
        if (player.getVehicle() == null && !player.startRiding(front)) {
            throw new AssertionError("the car takes no rider");
        }
    }

    static ServerLevel level(MinecraftServer server) {
        return server.overworld();
    }

    /** A station, a lift, a drop into a loop, a hill and the way back. */
    static List<TrackNode> loop() {
        return List.of(
                node(0, 0, 0, Section.STATION),
                node(20, 0, 0, Section.TRACK),
                node(26, 1, 0, Section.LIFT),
                node(62, 27, 0, Section.TRACK),
                node(76, 24, 1, Section.TRACK),
                node(94, 3, 2, Section.TRACK),
                node(112, 1, 2, Section.TRACK),
                node(121, 10, 3, Section.TRACK),
                node(112, 18, 4, Section.TRACK),
                node(103, 10, 5, Section.TRACK),
                node(112, 1, 6, Section.TRACK),
                node(134, 2, 8, Section.TRACK),
                node(146, 7, 22, Section.TRACK),
                node(132, 9, 36, Section.TRACK),
                node(100, 2, 38, Section.TRACK),
                node(66, 8, 38, Section.TRACK),
                node(30, 1, 38, Section.TRACK),
                node(-10, 3, 34, Section.TRACK),
                node(-26, 2, 18, Section.TRACK),
                node(-18, 1, 3, Section.BRAKE));
    }

    private static TrackNode node(int x, int y, int z, Section section) {
        return TrackNode.free(new Vec(x + 0.5, y - 58.5, z + 4.5), section);
    }
}
