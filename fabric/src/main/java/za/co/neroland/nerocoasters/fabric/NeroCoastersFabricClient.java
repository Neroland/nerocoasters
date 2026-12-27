package za.co.neroland.nerocoasters.fabric;

import net.fabricmc.api.ClientModInitializer;

/** Fabric client entry point: the clientbound payload receivers. Screens and renderers join here with the first ride. */
public final class NeroCoastersFabricClient implements ClientModInitializer {

    @Override
    public void onInitializeClient() {
        FabricCoasterNetwork.registerClient();
    }
}
