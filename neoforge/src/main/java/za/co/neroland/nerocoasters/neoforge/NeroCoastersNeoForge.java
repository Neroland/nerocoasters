package za.co.neroland.nerocoasters.neoforge;

import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.loading.FMLEnvironment;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.RegisterCommandsEvent;
import net.neoforged.neoforge.event.server.ServerStartedEvent;
import net.neoforged.neoforge.event.server.ServerStoppingEvent;
//? if >=1.20.5 {
import net.neoforged.neoforge.event.tick.ServerTickEvent;
//?}

import za.co.neroland.nerolandcore.registry.RegistrationProvider;

import za.co.neroland.nerocoasters.NeroCoastersCommon;

/** NeoForge entry point for NeroCoasters. */
@Mod(NeroCoastersCommon.MOD_ID)
public final class NeroCoastersNeoForge {

    public NeroCoastersNeoForge(IEventBus modEventBus, ModContainer modContainer) {
        NeroCoastersCommon.LOGGER.info("[NeroCoasters] NeoForge bootstrap");
        NeroCoastersCommon.init();
        // Common init created NeroCoasters' deferred registers through Core's registration seam; this attaches
        // them to our mod event bus.
        RegistrationProvider.attach(modEventBus);
        NeoForgeCoasterNetwork.register(modEventBus);
        NeoForgeCoasterCapabilities.register(modEventBus);
        NeoForge.EVENT_BUS.addListener((RegisterCommandsEvent event) ->
                NeroCoastersCommon.registerCommands(event.getDispatcher()));
        NeoForge.EVENT_BUS.addListener((ServerStartedEvent event) ->
                NeroCoastersCommon.onServerStarted(event.getServer()));
        //? if >=1.20.5 {
        NeoForge.EVENT_BUS.addListener((ServerTickEvent.Post event) ->
                NeroCoastersCommon.onServerTick(event.getServer()));
        //?} else {
        /*// Before 1.20.5 the server tick is one event with a phase.
        NeoForge.EVENT_BUS.addListener((net.neoforged.neoforge.event.TickEvent.ServerTickEvent event) -> {
            if (event.phase == net.neoforged.neoforge.event.TickEvent.Phase.END) {
                NeroCoastersCommon.onServerTick(event.getServer());
            }
        });
        *///?}
        NeoForge.EVENT_BUS.addListener((ServerStoppingEvent event) ->
                NeroCoastersCommon.onServerStopping(event.getServer()));
        // Client-only wiring; never loaded on a dedicated server.
        //? if >=1.21.9 {
        if (FMLEnvironment.getDist() == Dist.CLIENT) {
        //?} else {
        /*if (FMLEnvironment.dist == Dist.CLIENT) {
        *///?}
            NeoForgeClientSetup.init(modEventBus, modContainer);
        }
    }
}
