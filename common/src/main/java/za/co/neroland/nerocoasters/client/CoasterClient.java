package za.co.neroland.nerocoasters.client;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.MenuScreens;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.MenuAccess;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.NoopRenderer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.MenuType;

import za.co.neroland.nerocoasters.NeroCoastersCommon;
import za.co.neroland.nerocoasters.client.screen.DesignerScreen;
import za.co.neroland.nerocoasters.client.screen.DeskScreen;
import za.co.neroland.nerocoasters.client.screen.FlatRideScreen;
import za.co.neroland.nerocoasters.client.screen.GeneratorScreen;
import za.co.neroland.nerocoasters.client.screen.NodeScreen;
import za.co.neroland.nerocoasters.client.screen.PhotoBoothScreen;
import za.co.neroland.nerocoasters.client.screen.SettingsScreen;
import za.co.neroland.nerocoasters.registry.ModEntities;
import za.co.neroland.nerocoasters.registry.ModMenus;

/** Everything NeroCoasters does on a client. Each loader's client setup calls this; only a physical client loads it. */
public final class CoasterClient {

    /** Whether the settings were asked for. */
    private static boolean settings;

    private CoasterClient() {
    }

    /** How a loader takes a menu's screen. */
    public interface Screens {
        <M extends AbstractContainerMenu, S extends Screen & MenuAccess<M>> void add(MenuType<M> type,
                MenuScreens.ScreenConstructor<M, S> screen);
    }

    /** How a loader takes an entity's renderer. */
    public interface Renderers {
        <E extends Entity> void add(EntityType<E> type, EntityRendererProvider<E> renderer);
    }

    /** Once, while the client starts. */
    public static void init() {
        ClientRides.install();
        RideSettings.load();
    }

    /** At the end of every client tick. */
    public static void tick() {
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.isPaused()) {
            return;
        }
        ClientRides.tick();
        RideCamera.tick(minecraft);
        RideRenderer.tick();
        RideSounds.tick(minecraft);
        RideHud.tick(minecraft);
        BoardingHud.tick(minecraft);
        RideKeys.tick(minecraft);
        ShowEffects.tick(minecraft);
        if (settings) {
            settings = false;
            SettingsScreen.open();
        }
    }

    /** The commands of this client alone. They never share the server's own root, which they would hide. */
    public static <S> void commands(CommandDispatcher<S> dispatcher) {
        dispatcher.register(LiteralArgumentBuilder.<S>literal(NeroCoastersCommon.MOD_ID + "-client")
                .then(LiteralArgumentBuilder.<S>literal("settings").executes(context -> {
                    // Once the chat, which closes after its command, is gone.
                    settings = true;
                    return 1;
                })));
    }

    public static void screens(Screens screens) {
        screens.add(ModMenus.NODE.get(), NodeScreen::new);
        screens.add(ModMenus.DESK.get(), DeskScreen::new);
        screens.add(ModMenus.GENERATOR.get(), GeneratorScreen::new);
        screens.add(ModMenus.DESIGNER.get(), DesignerScreen::new);
        screens.add(ModMenus.FLAT.get(), FlatRideScreen::new);
        screens.add(ModMenus.PHOTO_BOOTH.get(), PhotoBoothScreen::new);
    }

    public static void renderers(Renderers renderers) {
        // The train is drawn with its track, not entity by entity.
        renderers.add(ModEntities.CAR.get(), NoopRenderer::new);
    }
}
