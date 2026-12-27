package za.co.neroland.nerocoasters.forge;

import net.minecraftforge.client.ConfigScreenHandler;
import net.minecraftforge.client.event.RegisterClientCommandsEvent;
import net.minecraftforge.client.event.RegisterKeyMappingsEvent;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;

import za.co.neroland.nerocoasters.NeroCoastersCommon;
import za.co.neroland.nerocoasters.client.CoasterClient;
import za.co.neroland.nerocoasters.client.RideKeys;
import za.co.neroland.nerocoasters.client.screen.SettingsScreen;

/** The panel, the keys, the settings and the command of whoever rides, on Forge. Only loaded on a physical client. */
final class ForgeRiderSetup {

    private ForgeRiderSetup() {
    }

    static void init(FMLJavaModLoadingContext context) {
        //? if >=1.21.9 {
        RegisterKeyMappingsEvent.BUS.addListener(event -> RideKeys.all().forEach(event::register));
        //?} else if >=1.21.6 {
        /*RegisterKeyMappingsEvent.getBus(context.getModBusGroup()).addListener(
                event -> RideKeys.all().forEach(event::register));
        *///?} else {
        /*context.getModEventBus().addListener(
                (RegisterKeyMappingsEvent event) -> RideKeys.all().forEach(event::register));
        *///?}
        //? if >=1.21.6 {
        RegisterClientCommandsEvent.BUS.addListener(event -> CoasterClient.commands(event.getDispatcher()));
        //?} else {
        /*net.minecraftforge.common.MinecraftForge.EVENT_BUS.addListener(
                (RegisterClientCommandsEvent event) -> CoasterClient.commands(event.getDispatcher()));
        *///?}
        //? if >=1.20.5 {
        context.registerExtensionPoint(ConfigScreenHandler.ConfigScreenFactory.class,
        //?} else {
        /*net.minecraftforge.fml.ModLoadingContext.get().registerExtensionPoint(ConfigScreenHandler.ConfigScreenFactory.class,
        *///?}
                () -> new ConfigScreenHandler.ConfigScreenFactory((minecraft, parent) -> new SettingsScreen(parent)));
        try {
            Class.forName(ForgeRideHud.EVENT_CLASS, false, ForgeRiderSetup.class.getClassLoader());
            ForgeRideHud.register(context);
        } catch (ClassNotFoundException | LinkageError e) {
            NeroCoastersCommon.LOGGER.info("[NeroCoasters] This Forge build has no HUD layers; riders see no panel");
        }
    }
}
