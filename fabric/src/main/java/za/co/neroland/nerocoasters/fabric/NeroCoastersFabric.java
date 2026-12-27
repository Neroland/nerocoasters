package za.co.neroland.nerocoasters.fabric;

import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;

import za.co.neroland.nerolandcore.platform.FabricEnergyLookup;

import za.co.neroland.nerocoasters.NeroCoastersCommon;
import za.co.neroland.nerocoasters.registry.ModBlockEntities;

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
        // Both machines on Core's shared energy lookup, so any Nero machine and other mods' sources reach them.
        FabricEnergyLookup.ENERGY.registerForBlockEntity((inlet, side) -> inlet.energy(),
                ModBlockEntities.POWER_INLET.get());
        FabricEnergyLookup.ENERGY.registerForBlockEntity((generator, side) -> generator.energy(),
                ModBlockEntities.RIDE_GENERATOR.get());
        CommandRegistrationCallback.EVENT.register((dispatcher, registryAccess, environment) ->
                NeroCoastersCommon.registerCommands(dispatcher));
        ServerLifecycleEvents.SERVER_STARTED.register(NeroCoastersCommon::onServerStarted);
        ServerTickEvents.END_SERVER_TICK.register(NeroCoastersCommon::onServerTick);
        ServerLifecycleEvents.SERVER_STOPPING.register(NeroCoastersCommon::onServerStopping);
    }
}
