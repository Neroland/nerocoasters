package za.co.neroland.nerocoasters.forge;

//? if >=26.4 {
import net.minecraft.client.core.registries.BuiltInClientRegistries;
import net.minecraft.core.MappedRegistry;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
//?} else {
/*import net.minecraftforge.client.event.EntityRenderersEvent;
*///?}
import net.minecraft.client.gui.screens.MenuScreens;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.MenuAccess;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.MenuType;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.fml.event.lifecycle.FMLClientSetupEvent;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;

import za.co.neroland.nerocoasters.client.CoasterClient;
import za.co.neroland.nerocoasters.client.HologramRenderer;
import za.co.neroland.nerocoasters.client.SignRenderer;
import za.co.neroland.nerocoasters.registry.ModBlockEntities;

/**
 * Forge client wiring: the client tick, the screens and the renderers. Forge 26.4 freezes the client registries before
 * mods load and fires no register event for them, so they are opened just long enough to add ours, as Neroland Core
 * does. Only loaded on a physical client.
 */
final class ForgeClientSetup {

    private ForgeClientSetup() {
    }

    static void init(FMLJavaModLoadingContext context) {
        CoasterClient.init();
        ForgeRiderSetup.init(context);
        //? if >=1.21.6 {
        FMLClientSetupEvent.getBus(context.getModBusGroup()).addListener(
                event -> event.enqueueWork(ForgeClientSetup::register));
        TickEvent.ClientTickEvent.Post.BUS.addListener(event -> CoasterClient.tick());
        //?} else {
        /*context.getModEventBus().addListener(
                (FMLClientSetupEvent event) -> event.enqueueWork(ForgeClientSetup::register));
        *///?}
        // Separate blocks rather than nested ones: Stonecutter does not open a branch that holds a nested condition.
        //? if >=1.20.4 <1.21.6 {
        /*net.minecraftforge.common.MinecraftForge.EVENT_BUS.addListener(
                (TickEvent.ClientTickEvent.Post event) -> CoasterClient.tick());
        *///?} else if <1.20.4 {
        /*// Before 1.20.4 (Forge 49.0) the client tick is one event with a phase.
        net.minecraftforge.common.MinecraftForge.EVENT_BUS.addListener((TickEvent.ClientTickEvent event) -> {
            if (event.phase == TickEvent.Phase.END) {
                CoasterClient.tick();
            }
        });
        *///?}
        //? if >=1.21.9 <26.4 {
        /*EntityRenderersEvent.RegisterRenderers.BUS.addListener(ForgeClientSetup::renderers);
        *///?} else if >=1.21.6 <1.21.9 {
        /*// Before 1.21.9 the renderer event is on the mod bus group.
        EntityRenderersEvent.RegisterRenderers.getBus(context.getModBusGroup()).addListener(ForgeClientSetup::renderers);
        *///?} else if <1.21.6 {
        /*context.getModEventBus().addListener(ForgeClientSetup::renderers);
        *///?}
    }

    private static void register() {
        CoasterClient.screens(new CoasterClient.Screens() {
            @Override
            public <M extends AbstractContainerMenu, S extends Screen & MenuAccess<M>> void add(MenuType<M> type,
                    MenuScreens.ScreenConstructor<M, S> screen) {
                //? if >=26.4 {
                registerClient(BuiltInClientRegistries.MENU_SCREEN, BuiltInRegistries.MENU.getKey(type), screen);
                //?} else {
                /*MenuScreens.register(type, screen);
                *///?}
            }
        });
        //? if >=26.4 {
        CoasterClient.renderers(new CoasterClient.Renderers() {
            @Override
            public <E extends Entity> void add(EntityType<E> type, EntityRendererProvider<E> renderer) {
                registerClient(BuiltInClientRegistries.ENTITY_RENDERER, BuiltInRegistries.ENTITY_TYPE.getKey(type),
                        renderer);
            }
        });
        registerClient(BuiltInClientRegistries.BLOCK_ENTITY_RENDERER,
                BuiltInRegistries.BLOCK_ENTITY_TYPE.getKey(ModBlockEntities.RIDE_DESIGNER.get()), hologram());
        registerClient(BuiltInClientRegistries.BLOCK_ENTITY_RENDERER,
                BuiltInRegistries.BLOCK_ENTITY_TYPE.getKey(ModBlockEntities.RIDE_SIGN.get()), sign());
        //?}
    }

    //? if >=26.4 {
    private static <T> void registerClient(Registry<T> registry, net.minecraft.resources.Identifier id, T value) {
        MappedRegistry<T> mapped = (MappedRegistry<T>) registry;
        mapped.unfreeze();
        try {
            Registry.register(mapped, id, value);
        } finally {
            mapped.freeze();
        }
    }
    //?} else {
    /*private static void renderers(EntityRenderersEvent.RegisterRenderers event) {
        CoasterClient.renderers(new CoasterClient.Renderers() {
            @Override
            public <E extends Entity> void add(EntityType<E> type, EntityRendererProvider<E> renderer) {
                event.registerEntityRenderer(type, renderer);
            }
        });
        event.registerBlockEntityRenderer(ModBlockEntities.RIDE_DESIGNER.get(), context -> new HologramRenderer());
        event.registerBlockEntityRenderer(ModBlockEntities.RIDE_SIGN.get(), context -> new SignRenderer());
    }
    *///?}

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
