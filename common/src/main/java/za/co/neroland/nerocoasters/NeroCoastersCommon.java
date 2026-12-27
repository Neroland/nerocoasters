package za.co.neroland.nerocoasters;

import com.mojang.brigadier.CommandDispatcher;

import net.minecraft.commands.CommandSourceStack;
import net.minecraft.server.MinecraftServer;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import za.co.neroland.nerocoasters.command.CoasterCommands;
import za.co.neroland.nerocoasters.compat.nerospace.NerospaceCompat;
import za.co.neroland.nerocoasters.config.NeroCoastersConfig;
import za.co.neroland.nerocoasters.data.CoasterData;
import za.co.neroland.nerocoasters.link.RideLinkModule;
import za.co.neroland.nerocoasters.network.CoasterNetwork;
import za.co.neroland.nerocoasters.park.RideIntegrations;
import za.co.neroland.nerocoasters.platform.Services;
import za.co.neroland.nerocoasters.registry.ModBlockEntities;
import za.co.neroland.nerocoasters.registry.ModBlocks;
import za.co.neroland.nerocoasters.registry.ModCreativeTab;
import za.co.neroland.nerocoasters.registry.ModDataComponents;
import za.co.neroland.nerocoasters.registry.ModEntities;
import za.co.neroland.nerocoasters.registry.ModItems;
import za.co.neroland.nerocoasters.registry.ModMenus;
import za.co.neroland.nerocoasters.registry.ModSounds;
import za.co.neroland.nerocoasters.server.RideServer;
import za.co.neroland.nerocoasters.telemetry.NeroCoastersTelemetry;

/**
 * Loader-agnostic entry point for NeroCoasters. Each loader entry point (Fabric / Forge / NeoForge) calls
 * {@link #init()} once during mod construction.
 *
 * <p>The ordering below is not cosmetic. Fabric registers <em>eagerly</em> (the moment a registry class is
 * touched), so anything that must exist before something else has to be listed before it, on every loader. Later
 * phases fill the reserved steps; nobody inserts work wherever is convenient.
 */
public final class NeroCoastersCommon {

    public static final String MOD_ID = "nerocoasters";
    public static final Logger LOGGER = LoggerFactory.getLogger("NeroCoasters");

    private NeroCoastersCommon() {
    }

    /** Called once per loader during mod construction. */
    public static void init() {
        LOGGER.info("[NeroCoasters] common init");

        // 0. Platform seams (PlatformInfo, NetworkPlatform), resolved here during construction and never lazily on a tick path.
        Services.init();

        // 1. Config first: everything below reads it, including telemetry's opt-out flag.
        NeroCoastersConfig.init();

        // 2. Anonymous, NeroCoasters-only crash reporting (opt-out via telemetryEnabled=false). A build whose DSN is
        //    the placeholder stays inert (see NeroCoastersTelemetry's PLACEHOLDER_DSN guard).
        NeroCoastersTelemetry.init();

        // 3. Content registries, in dependency order: blocks, block entities, entities, item components, items,
        //    menus and sounds; the creative tab stays last.
        ModBlocks.init();
        ModBlockEntities.init();
        ModEntities.init();
        ModDataComponents.init();
        ModItems.init();
        ModMenus.init();
        ModSounds.init();
        ModCreativeTab.init();

        // 4. Player data: every store that names a player registers its eraser and exporter with Neroland Core here.
        //    The ride store is the only one; it names a ride's owner.
        CoasterData.init();
        // 5. Integrations through Neroland Core's APIs and with optional Nero mods: gravity, then the map layers.
        NerospaceCompat.init();
        RideIntegrations.init();
        // 6. Network payloads on NeroCoasters' own channel, nerocoasters:main. Each loader registers the declared
        //    payloads right after this init returns.
        CoasterNetwork.init();
        // 6b. The exhibit in Core's Nero Mods Demo world (26.3 and newer); built only when a player creates that world.
        //? if >=26.3
        za.co.neroland.nerocoasters.demo.NeroCoastersDemoModule.register();
        // 7. The NeroLink module: it goes last and swallows its own failures.
        RideLinkModule.init();
    }

    /** Each loader calls this when the server's commands are built. */
    public static void registerCommands(CommandDispatcher<CommandSourceStack> dispatcher) {
        CoasterCommands.register(dispatcher);
    }

    /** Each loader calls this once the server has started. */
    public static void onServerStarted(MinecraftServer server) {
        RideIntegrations.started(server);
    }

    /** Each loader calls this at the end of every server tick. */
    public static void onServerTick(MinecraftServer server) {
        RideServer.tick(server);
        RideIntegrations.tick(server);
    }

    /** Each loader calls this when the server is stopping. */
    public static void onServerStopping(MinecraftServer server) {
        RideIntegrations.stopping();
        RideServer.stop();
    }
}
