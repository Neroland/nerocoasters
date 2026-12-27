package za.co.neroland.nerocoasters.fabric;

import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;

import za.co.neroland.nerocoasters.NeroCoastersCommon;

/**
 * Fabric entry point for NeroCoasters: common init (Fabric registers eagerly, so nothing needs attaching), then the
 * payloads on {@code nerocoasters:main} and the server lifecycle.
 */
public final class NeroCoastersFabric implements ModInitializer {

    @Override
    public void onInitialize() {
        NeroCoastersCommon.LOGGER.info("[NeroCoasters] Fabric bootstrap");
        NeroCoastersCommon.init();
        FabricCoasterNetwork.registerCommon();
        ServerLifecycleEvents.SERVER_STARTED.register(NeroCoastersCommon::onServerStarted);
        ServerLifecycleEvents.SERVER_STOPPING.register(NeroCoastersCommon::onServerStopping);
    }
}
