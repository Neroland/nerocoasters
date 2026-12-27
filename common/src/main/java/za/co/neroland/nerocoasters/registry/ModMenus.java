package za.co.neroland.nerocoasters.registry;

import net.minecraft.core.registries.Registries;
import net.minecraft.world.flag.FeatureFlags;
import net.minecraft.world.inventory.MenuType;

import za.co.neroland.nerolandcore.registry.RegistrationProvider;
import za.co.neroland.nerolandcore.registry.RegistrationProvider.RegistryEntry;

import za.co.neroland.nerocoasters.NeroCoastersCommon;
import za.co.neroland.nerocoasters.menu.DesignerMenu;
import za.co.neroland.nerocoasters.menu.DeskMenu;
import za.co.neroland.nerocoasters.menu.FlatMenu;
import za.co.neroland.nerocoasters.menu.GeneratorMenu;
import za.co.neroland.nerocoasters.menu.NodeMenu;
import za.co.neroland.nerocoasters.menu.PhotoBoothMenu;

/** NeroCoasters' menu types. Each loader registers the matching screens in its client setup. */
public final class ModMenus {

    public static final RegistrationProvider<MenuType<?>> MENUS =
            RegistrationProvider.get(Registries.MENU, NeroCoastersCommon.MOD_ID);

    public static final RegistryEntry<MenuType<NodeMenu>> NODE =
            MENUS.register("node", key -> new MenuType<>(NodeMenu::new, FeatureFlags.VANILLA_SET));

    public static final RegistryEntry<MenuType<DeskMenu>> DESK =
            MENUS.register("desk", key -> new MenuType<>(DeskMenu::new, FeatureFlags.VANILLA_SET));

    public static final RegistryEntry<MenuType<GeneratorMenu>> GENERATOR =
            MENUS.register("generator", key -> new MenuType<>(GeneratorMenu::new, FeatureFlags.VANILLA_SET));

    public static final RegistryEntry<MenuType<DesignerMenu>> DESIGNER =
            MENUS.register("designer", key -> new MenuType<>(DesignerMenu::new, FeatureFlags.VANILLA_SET));

    public static final RegistryEntry<MenuType<PhotoBoothMenu>> PHOTO_BOOTH =
            MENUS.register("photo_booth", key -> new MenuType<>(PhotoBoothMenu::new, FeatureFlags.VANILLA_SET));

    public static final RegistryEntry<MenuType<FlatMenu>> FLAT =
            MENUS.register("flat", key -> new MenuType<>(FlatMenu::new, FeatureFlags.VANILLA_SET));

    private ModMenus() {
    }

    /** Forces registration (common init step 3). */
    public static void init() {
    }
}
