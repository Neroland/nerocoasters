package za.co.neroland.nerocoasters.forge;

import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.event.RegisterCommandsEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.server.ServerStartedEvent;
import net.minecraftforge.event.server.ServerStoppingEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;
import net.minecraftforge.fml.loading.FMLEnvironment;

import za.co.neroland.nerolandcore.registry.RegistrationProvider;

import za.co.neroland.nerocoasters.NeroCoastersCommon;

/** MinecraftForge entry point for NeroCoasters. */
@Mod(NeroCoastersCommon.MOD_ID)
public final class NeroCoastersForge {

    //? if >=1.20.5 {
    public NeroCoastersForge(FMLJavaModLoadingContext context) {
    //?} else {
    /*public NeroCoastersForge() {
        FMLJavaModLoadingContext context = FMLJavaModLoadingContext.get();
    *///?}
        NeroCoastersCommon.LOGGER.info("[NeroCoasters] Forge bootstrap");
        NeroCoastersCommon.init();
        // Forge seals the channel at build(), so the payloads are registered straight after common init.
        ForgeCoasterNetwork.register();
        ForgeCoasterCapabilities.register();
        // Common init created NeroCoasters' deferred registers through Core's registration seam; this attaches
        // them to our mod bus group.
        //? if >=1.21.6 {
        RegistrationProvider.attach(context.getModBusGroup());
        //?} else {
        /*RegistrationProvider.attach(context.getModEventBus());
        *///?}
        //? if >=1.21.6 {
        // From 1.21.6 Forge has no single global bus: each event class owns its BUS.
        RegisterCommandsEvent.BUS.addListener(event -> NeroCoastersCommon.registerCommands(event.getDispatcher()));
        ServerStartedEvent.BUS.addListener(event -> NeroCoastersCommon.onServerStarted(event.getServer()));
        ServerStoppingEvent.BUS.addListener(event -> NeroCoastersCommon.onServerStopping(event.getServer()));
        //?} else {
        /*net.minecraftforge.common.MinecraftForge.EVENT_BUS.addListener((RegisterCommandsEvent event) ->
                NeroCoastersCommon.registerCommands(event.getDispatcher()));
        net.minecraftforge.common.MinecraftForge.EVENT_BUS.addListener((ServerStartedEvent event) ->
                NeroCoastersCommon.onServerStarted(event.getServer()));
        net.minecraftforge.common.MinecraftForge.EVENT_BUS.addListener((ServerStoppingEvent event) ->
                NeroCoastersCommon.onServerStopping(event.getServer()));
        *///?}
        // Separate blocks rather than nested ones: Stonecutter does not open a branch that holds a nested condition.
        //? if >=1.21.9 {
        TickEvent.ServerTickEvent.Post.BUS.addListener(event -> NeroCoastersCommon.onServerTick(event.server()));
        //?} else if >=1.21.6 {
        /*TickEvent.ServerTickEvent.Post.BUS.addListener(event -> NeroCoastersCommon.onServerTick(event.getServer()));
        *///?} else if >=1.20.4 {
        /*net.minecraftforge.common.MinecraftForge.EVENT_BUS.addListener((TickEvent.ServerTickEvent.Post event) ->
                NeroCoastersCommon.onServerTick(event.getServer()));
        *///?} else {
        /*// Before 1.20.4 (Forge 49.0) the server tick is one event with a phase.
        net.minecraftforge.common.MinecraftForge.EVENT_BUS.addListener((TickEvent.ServerTickEvent event) -> {
            if (event.phase == TickEvent.Phase.END) {
                NeroCoastersCommon.onServerTick(event.getServer());
            }
        });
        *///?}
        // Client-only wiring; never loaded on a dedicated server.
        if (FMLEnvironment.dist == Dist.CLIENT) {
            ForgeClientSetup.init(context);
        }
    }
}
