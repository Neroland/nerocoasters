package za.co.neroland.nerocoasters.client;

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

import za.co.neroland.nerocoasters.client.screen.DesignerScreen;
import za.co.neroland.nerocoasters.client.screen.DeskScreen;
import za.co.neroland.nerocoasters.client.screen.GeneratorScreen;
import za.co.neroland.nerocoasters.client.screen.NodeScreen;
import za.co.neroland.nerocoasters.registry.ModEntities;
import za.co.neroland.nerocoasters.registry.ModMenus;

/** Everything NeroCoasters does on a client. Each loader's client setup calls this; only a physical client loads it. */
public final class CoasterClient {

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
    }

    public static void screens(Screens screens) {
        screens.add(ModMenus.NODE.get(), NodeScreen::new);
        screens.add(ModMenus.DESK.get(), DeskScreen::new);
        screens.add(ModMenus.GENERATOR.get(), GeneratorScreen::new);
        screens.add(ModMenus.DESIGNER.get(), DesignerScreen::new);
    }

    public static void renderers(Renderers renderers) {
        // The train is drawn with its track, not entity by entity.
        renderers.add(ModEntities.CAR.get(), NoopRenderer::new);
    }
}
