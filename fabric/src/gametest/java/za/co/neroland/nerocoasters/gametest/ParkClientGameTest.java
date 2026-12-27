package za.co.neroland.nerocoasters.gametest;

import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;

import net.minecraft.client.CameraType;
import net.minecraft.client.gui.screens.worldselection.WorldCreationUiState;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;

import za.co.neroland.nerocoasters.client.RideSettings;
import za.co.neroland.nerocoasters.client.screen.PhotoBoothScreen;
import za.co.neroland.nerocoasters.client.screen.PhotoScreen;
import za.co.neroland.nerocoasters.client.screen.SettingsScreen;
import za.co.neroland.nerocoasters.entity.CarEntity;
import za.co.neroland.nerocoasters.item.PhotoItem;
import za.co.neroland.nerocoasters.menu.PhotoBoothMenu;
import za.co.neroland.nerocoasters.ride.Ride;
import za.co.neroland.nerocoasters.ride.RideStore;
import za.co.neroland.nerocoasters.server.PhotoBook;
import za.co.neroland.nerocoasters.server.TrackWork;

/**
 * DEV ONLY: a guest's visit in a real client. Rides past a Ride Camera with raised arms, takes the photo at the booth,
 * opens it, and opens the settings. Fails when an arm stays down, no photo is taken or a screen does not open.
 */
@SuppressWarnings("UnstableApiUsage")
public final class ParkClientGameTest implements FabricClientGameTest {

    private static final BlockPos BOOTH = new BlockPos(10, -60, -2);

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
            context.runOnClient(mc -> mc.options.renderDistance().set(8));
            world.getServer().runCommand("time set noon");
            world.getServer().runCommand("execute as @a run tp @s 10 -60 0 0 0");
            context.waitTicks(40);
            world.getServer().runOnServer(server -> {
                TrackWork.buildShow(FirstRideClientGameTest.level(server), FirstRideClientGameTest.loop(), 3);
                RideStore store = RideStore.get(FirstRideClientGameTest.level(server));
                Ride ride = store.rides().iterator().next();
                store.setPark(ride, ride.park().withMobs(true));
            });
            world.getServer().runCommand("setblock 10 -60 -2 nerocoasters:photo_booth[facing=south]");
            world.getServer().runCommand("setblock 104 -60 6 nerocoasters:ride_camera[facing=south]");
            for (int x = 4; x < 16; x += 4) {
                world.getServer().runCommand("summon minecraft:villager " + x + " -60 1");
            }
            context.waitTicks(100);
            world.getServer().runOnServer(FirstRideClientGameTest::board);
            context.getInput().holdKey(options -> options.keyJump);
            boolean raised = false;
            for (int shot = 0; shot < 70; shot++) {
                context.waitTicks(10);
                boolean outside = shot % 4 == 3;
                context.runOnClient(mc -> mc.options.setCameraType(
                        outside ? CameraType.THIRD_PERSON_FRONT : CameraType.FIRST_PERSON));
                context.waitTicks(2);
                context.takeScreenshot("park_ride_" + String.format("%03d", shot));
                raised |= context.computeOnClient(mc -> mc.player.getVehicle() instanceof CarEntity car
                        && (car.arms() >> car.seat(mc.player) & 1) == 1);
                if (shot == 30) {
                    context.runOnClient(mc -> RideSettings.change(RideSettings.Option.values()[0], true));
                }
                if (shot > 45 && context.computeOnClient(mc -> mc.player.getX() < 22 && mc.player.getX() > 0)) {
                    break;
                }
            }
            context.getInput().releaseKey(options -> options.keyJump);
            if (!raised) {
                throw new AssertionError("no arm went up");
            }
            world.getServer().runOnServer(server -> {
                ServerPlayer player = server.getPlayerList().getPlayers().get(0);
                player.stopRiding();
                if (PhotoBook.of(player).isEmpty()) {
                    throw new AssertionError("the camera took no photo");
                }
            });
            context.runOnClient(mc -> mc.options.setCameraType(CameraType.FIRST_PERSON));
            world.getServer().runCommand("execute as @a run tp @s 10.5 -60 0.5 180 10");
            context.waitTicks(20);
            world.getServer().runOnServer(server -> PhotoBoothMenu.open(FirstRideClientGameTest.level(server), BOOTH,
                    server.getPlayerList().getPlayers().get(0)));
            context.waitForScreen(PhotoBoothScreen.class);
            context.waitTicks(10);
            context.takeScreenshot("park_booth");
            context.runOnClient(mc -> mc.gameMode.handleInventoryButtonClick(mc.player.containerMenu.containerId,
                    PhotoBoothMenu.BUTTON_NAMED));
            context.waitTicks(10);
            context.runOnClient(mc -> mc.player.closeContainer());
            world.getServer().runOnServer(server -> {
                ServerPlayer player = server.getPlayerList().getPlayers().get(0);
                for (int slot = 0; slot < 36; slot++) {
                    if (PhotoItem.photo(player.getInventory().getItem(slot)) != null) {
                        player.setItemInHand(InteractionHand.MAIN_HAND, player.getInventory().getItem(slot).copy());
                        return;
                    }
                }
                throw new AssertionError("the booth gave no photo");
            });
            context.waitTicks(10);
            context.runOnClient(mc -> mc.gameMode.useItem(mc.player, InteractionHand.MAIN_HAND));
            context.waitForScreen(PhotoScreen.class);
            context.waitTicks(20);
            context.takeScreenshot("park_photo");
            context.setScreen(() -> new SettingsScreen(null));
            context.waitTicks(10);
            context.takeScreenshot("park_settings");
            context.setScreen(() -> null);
        }
    }
}
