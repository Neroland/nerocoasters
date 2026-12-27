package za.co.neroland.nerocoasters.neoforge;

//? if >=26.4 {
import net.minecraft.client.core.registries.ClientRegistries;
import net.minecraft.core.registries.BuiltInRegistries;
import net.neoforged.neoforge.registries.RegisterEvent;
//?} else {
/*import net.neoforged.neoforge.client.event.EntityRenderersEvent;
*///?}
import net.minecraft.client.gui.screens.MenuScreens;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.MenuAccess;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.MenuType;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.neoforge.client.event.RegisterClientCommandsEvent;
import net.neoforged.neoforge.client.event.RegisterKeyMappingsEvent;
import net.neoforged.neoforge.common.NeoForge;

import za.co.neroland.nerocoasters.client.CoasterClient;
import za.co.neroland.nerocoasters.client.HologramRenderer;
import za.co.neroland.nerocoasters.client.RideHud;
import za.co.neroland.nerocoasters.client.RideKeys;
import za.co.neroland.nerocoasters.client.SignRenderer;
import za.co.neroland.nerocoasters.client.screen.SettingsScreen;
import za.co.neroland.nerocoasters.registry.ModBlockEntities;

/**
 * NeoForge client wiring: the client tick, the screens and the renderers (26.4 keeps both in client registries, filled
 * through {@code RegisterEvent}). Only loaded on a physical client.
 */
final class NeoForgeClientSetup {

    private NeoForgeClientSetup() {
    }

    static void init(IEventBus modEventBus, ModContainer container) {
        CoasterClient.init();
        rider(modEventBus, container);
        //? if >=1.20.5 {
        NeoForge.EVENT_BUS.addListener(
                (net.neoforged.neoforge.client.event.ClientTickEvent.Post event) -> CoasterClient.tick());
        //?} else {
        /*// Before 1.20.5 the client tick is one event with a phase.
        NeoForge.EVENT_BUS.addListener((net.neoforged.neoforge.event.TickEvent.ClientTickEvent event) -> {
            if (event.phase == net.neoforged.neoforge.event.TickEvent.Phase.END) {
                CoasterClient.tick();
            }
        });
        *///?}
        //? if >=26.4 {
        modEventBus.addListener((RegisterEvent event) -> event.register(ClientRegistries.MENU_SCREEN,
                helper -> CoasterClient.screens(new CoasterClient.Screens() {
                    @Override
                    public <M extends AbstractContainerMenu, S extends Screen & MenuAccess<M>> void add(MenuType<M> type,
                            MenuScreens.ScreenConstructor<M, S> screen) {
                        helper.register(BuiltInRegistries.MENU.getKey(type), screen);
                    }
                })));
        modEventBus.addListener((RegisterEvent event) -> event.register(ClientRegistries.ENTITY_RENDERER,
                helper -> CoasterClient.renderers(new CoasterClient.Renderers() {
                    @Override
                    public <E extends Entity> void add(EntityType<E> type, EntityRendererProvider<E> renderer) {
                        helper.register(BuiltInRegistries.ENTITY_TYPE.getKey(type), renderer);
                    }
                })));
        modEventBus.addListener((RegisterEvent event) -> event.register(ClientRegistries.BLOCK_ENTITY_RENDERER,
                helper -> helper.register(
                        BuiltInRegistries.BLOCK_ENTITY_TYPE.getKey(ModBlockEntities.RIDE_DESIGNER.get()), hologram())));
        modEventBus.addListener((RegisterEvent event) -> event.register(ClientRegistries.BLOCK_ENTITY_RENDERER,
                helper -> helper.register(
                        BuiltInRegistries.BLOCK_ENTITY_TYPE.getKey(ModBlockEntities.RIDE_SIGN.get()), sign())));
        //?} else {
        /*modEventBus.addListener((EntityRenderersEvent.RegisterRenderers event) ->
                CoasterClient.renderers(new CoasterClient.Renderers() {
                    @Override
                    public <E extends Entity> void add(EntityType<E> type, EntityRendererProvider<E> renderer) {
                        event.registerEntityRenderer(type, renderer);
                    }
                }));
        modEventBus.addListener((EntityRenderersEvent.RegisterRenderers event) -> event.registerBlockEntityRenderer(
                ModBlockEntities.RIDE_DESIGNER.get(), context -> new HologramRenderer()));
        modEventBus.addListener((EntityRenderersEvent.RegisterRenderers event) -> event.registerBlockEntityRenderer(
                ModBlockEntities.RIDE_SIGN.get(), context -> new SignRenderer()));
        *///?}
        //? if >=1.20.4 <26.4 {
        /*modEventBus.addListener((net.neoforged.neoforge.client.event.RegisterMenuScreensEvent event) ->
                CoasterClient.screens(new CoasterClient.Screens() {
                    @Override
                    public <M extends AbstractContainerMenu, S extends Screen & MenuAccess<M>> void add(MenuType<M> type,
                            MenuScreens.ScreenConstructor<M, S> screen) {
                        event.register(type, screen);
                    }
                }));
        *///?} else if <1.20.4 {
        /*// Before 1.20.4 menu screens are registered on client setup (NeoForge opens MenuScreens.register).
        modEventBus.addListener((net.neoforged.fml.event.lifecycle.FMLClientSetupEvent event) ->
                event.enqueueWork(() -> CoasterClient.screens(new CoasterClient.Screens() {
                    @Override
                    public <M extends AbstractContainerMenu, S extends Screen & MenuAccess<M>> void add(MenuType<M> type,
                            MenuScreens.ScreenConstructor<M, S> screen) {
                        MenuScreens.register(type, screen);
                    }
                })));
        *///?}
    }

    /** The panel, the keys, the settings and the command of whoever rides. */
    private static void rider(IEventBus modEventBus, ModContainer container) {
        modEventBus.addListener((RegisterKeyMappingsEvent event) -> RideKeys.all().forEach(event::register));
        NeoForge.EVENT_BUS.addListener((RegisterClientCommandsEvent event) -> CoasterClient.commands(event.getDispatcher()));
        //? if >=26.4 {
        modEventBus.addListener((net.neoforged.neoforge.client.event.RegisterHudLayersEvent event) ->
                event.registerAboveAll(RideHud.ID, graphics -> RideHud.render(graphics)));
        //?} else if >=1.20.5 {
        /*modEventBus.addListener((net.neoforged.neoforge.client.event.RegisterGuiLayersEvent event) ->
                event.registerAboveAll(RideHud.ID, (graphics, delta) -> RideHud.render(graphics)));
        *///?} else {
        /*modEventBus.addListener((net.neoforged.neoforge.client.event.RegisterGuiOverlaysEvent event) ->
                event.registerAboveAll(RideHud.ID.getPath(), (gui, graphics, partialTick, width, height) -> RideHud.render(graphics)));
        *///?}
        //? if >=1.20.5 {
        container.registerExtensionPoint(net.neoforged.neoforge.client.gui.IConfigScreenFactory.class,
                (net.neoforged.neoforge.client.gui.IConfigScreenFactory) (mod, parent) -> new SettingsScreen(parent));
        //?} else {
        /*container.registerExtensionPoint(net.neoforged.neoforge.client.ConfigScreenHandler.ConfigScreenFactory.class,
                () -> new net.neoforged.neoforge.client.ConfigScreenHandler.ConfigScreenFactory(
                        (minecraft, parent) -> new SettingsScreen(parent)));
        *///?}
    }

    //? if >=26.4 {
    private static net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider<?, ?> hologram() {
        net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider<
                za.co.neroland.nerocoasters.block.RideDesignerBlockEntity, HologramRenderer.State> provider =
                context -> new HologramRenderer();
        return provider;
    }

    private static net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider<?, ?> sign() {
        net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider<
                za.co.neroland.nerocoasters.block.RideSignBlockEntity, SignRenderer.State> provider =
                context -> new SignRenderer();
        return provider;
    }
    //?}
}
