package za.co.neroland.nerocoasters.neoforge;

import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;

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
        net.neoforged.neoforge.common.NeoForge.EVENT_BUS.addListener(
                (net.neoforged.neoforge.event.server.ServerStartedEvent event) ->
                        NeroCoastersCommon.onServerStarted(event.getServer()));
        net.neoforged.neoforge.common.NeoForge.EVENT_BUS.addListener(
                (net.neoforged.neoforge.event.server.ServerStoppingEvent event) ->
                        NeroCoastersCommon.onServerStopping(event.getServer()));
    }
}
