package za.co.neroland.nerocoasters.registry;

import net.minecraft.core.registries.Registries;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;

import za.co.neroland.nerolandcore.registry.PropertiesCompat;
import za.co.neroland.nerolandcore.registry.RegistrationProvider;
import za.co.neroland.nerolandcore.registry.RegistrationProvider.RegistryEntry;

import za.co.neroland.nerocoasters.NeroCoastersCommon;
import za.co.neroland.nerocoasters.item.RideBlockItem;
import za.co.neroland.nerocoasters.item.RideTool;

/** NeroCoasters' items, all in its own creative tab in this order. */
public final class ModItems {

    public static final RegistrationProvider<Item> ITEMS =
            RegistrationProvider.get(Registries.ITEM, NeroCoastersCommon.MOD_ID);

    public static final RegistryEntry<Item> TRACK_WRENCH = tool("track_wrench", RideTool.Job.JOIN, 1);
    public static final RegistryEntry<Item> TRACK_NODE = block("track_node", ModBlocks.TRACK_NODE);
    public static final RegistryEntry<Item> STEEL_TRACK = tool("steel_track", RideTool.Job.MEND, 64);
    public static final RegistryEntry<Item> STEEL_SUPPORT = block("steel_support", ModBlocks.STEEL_SUPPORT);
    public static final RegistryEntry<Item> STEEL_CAR = tool("steel_car", RideTool.Job.ADD_CAR, 16);
    public static final RegistryEntry<Item> RIDE_DESIGNER = block("ride_designer", ModBlocks.RIDE_DESIGNER);
    public static final RegistryEntry<Item> BUILDER_CART = tool("builder_cart", RideTool.Job.DOCK, 1);
    public static final RegistryEntry<Item> CONTROL_DESK = block("control_desk", ModBlocks.CONTROL_DESK);
    public static final RegistryEntry<Item> POWER_INLET = block("power_inlet", ModBlocks.POWER_INLET);
    public static final RegistryEntry<Item> RIDE_GENERATOR = block("ride_generator", ModBlocks.RIDE_GENERATOR);

    private ModItems() {
    }

    private static RegistryEntry<Item> tool(String id, RideTool.Job job, int stack) {
        RegistryEntry<Item> entry = ITEMS.register(id, key -> new RideTool(job, PropertiesCompat.item(key).stacksTo(stack)));
        ModCreativeTab.add(entry::get);
        return entry;
    }

    private static RegistryEntry<Item> block(String id, RegistryEntry<Block> block) {
        RegistryEntry<Item> entry = ITEMS.register(id,
                key -> new RideBlockItem(block.get(), PropertiesCompat.item(key).useBlockDescriptionPrefix()));
        ModCreativeTab.add(entry::get);
        return entry;
    }

    /** Forces registration (common init step 3, after the blocks). */
    public static void init() {
    }
}
