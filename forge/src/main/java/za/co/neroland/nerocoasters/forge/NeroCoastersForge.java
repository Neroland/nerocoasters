package za.co.neroland.nerocoasters.forge;

import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;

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
        // Common init created NeroCoasters' deferred registers through Core's registration seam; this attaches
        // them to our mod bus group.
        //? if >=1.21.6 {
        RegistrationProvider.attach(context.getModBusGroup());
        //?} else {
        /*RegistrationProvider.attach(context.getModEventBus());
        *///?}
        //? if >=1.21.6 {
        net.minecraftforge.event.server.ServerStartedEvent.BUS.addListener(
                event -> NeroCoastersCommon.onServerStarted(event.getServer()));
        net.minecraftforge.event.server.ServerStoppingEvent.BUS.addListener(
                event -> NeroCoastersCommon.onServerStopping(event.getServer()));
        //?} else {
        /*net.minecraftforge.common.MinecraftForge.EVENT_BUS.addListener(
                (net.minecraftforge.event.server.ServerStartedEvent event) ->
                        NeroCoastersCommon.onServerStarted(event.getServer()));
        net.minecraftforge.common.MinecraftForge.EVENT_BUS.addListener(
                (net.minecraftforge.event.server.ServerStoppingEvent event) ->
                        NeroCoastersCommon.onServerStopping(event.getServer()));
        *///?}
    }
}
