package za.co.neroland.nerocoasters.fabric;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
//? if >=26.4 {
import net.minecraft.client.core.registries.BuiltInClientRegistries;
import net.minecraft.client.core.registries.ClientRegistries;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceKey;
//?} else {
/*import net.fabricmc.fabric.api.client.rendering.v1.EntityRendererRegistry;
*///?}
import net.minecraft.client.gui.screens.MenuScreens;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.MenuAccess;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.MenuType;

import za.co.neroland.nerocoasters.client.CoasterClient;

/** Fabric client entry point: the clientbound payload receivers, the client tick, the screens and the renderers. */
public final class NeroCoastersFabricClient implements ClientModInitializer {

    @Override
    public void onInitializeClient() {
        FabricCoasterNetwork.registerClient();
        CoasterClient.init();
        ClientTickEvents.END_CLIENT_TICK.register(client -> CoasterClient.tick());
        CoasterClient.screens(new CoasterClient.Screens() {
            @Override
            public <M extends AbstractContainerMenu, S extends Screen & MenuAccess<M>> void add(MenuType<M> type,
                    MenuScreens.ScreenConstructor<M, S> screen) {
                //? if >=26.4 {
                Registry.register(BuiltInClientRegistries.MENU_SCREEN,
                        ResourceKey.create(ClientRegistries.MENU_SCREEN, BuiltInRegistries.MENU.getKey(type)), screen);
                //?} else {
                /*MenuScreens.register(type, screen);
                *///?}
            }
        });
        CoasterClient.renderers(new CoasterClient.Renderers() {
            @Override
            public <E extends Entity> void add(EntityType<E> type, EntityRendererProvider<E> renderer) {
                //? if >=26.4 {
                Registry.register(BuiltInClientRegistries.ENTITY_RENDERER,
                        ResourceKey.create(ClientRegistries.ENTITY_RENDERER, BuiltInRegistries.ENTITY_TYPE.getKey(type)),
                        renderer);
                //?} else {
                /*EntityRendererRegistry.register(type, renderer);
                *///?}
            }
        });
    }
}
