package za.co.neroland.nerocoasters.registry;

import java.util.function.Function;

import net.minecraft.core.registries.Registries;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;

import za.co.neroland.nerolandcore.registry.PropertiesCompat;
import za.co.neroland.nerolandcore.registry.RegistrationProvider;
import za.co.neroland.nerolandcore.registry.RegistrationProvider.RegistryEntry;

import za.co.neroland.nerocoasters.NeroCoastersCommon;
import za.co.neroland.nerocoasters.item.BlueprintItem;
import za.co.neroland.nerocoasters.item.CarItem;
import za.co.neroland.nerocoasters.item.PhotoItem;
import za.co.neroland.nerocoasters.item.RideBlockItem;
import za.co.neroland.nerocoasters.item.RideTool;
import za.co.neroland.nerocoasters.flat.FlatKind;
import za.co.neroland.nerocoasters.ride.Family;
import za.co.neroland.nerocoasters.ride.Material;

/** NeroCoasters' items, all in its own creative tab in this order. */
public final class ModItems {

    public static final RegistrationProvider<Item> ITEMS =
            RegistrationProvider.get(Registries.ITEM, NeroCoastersCommon.MOD_ID);

    public static final RegistryEntry<Item> TRACK_WRENCH = tool("track_wrench", RideTool.Job.JOIN, 1);
    public static final RegistryEntry<Item> TRACK_NODE = block("track_node", ModBlocks.TRACK_NODE);
    public static final RegistryEntry<Item> TIMBER_TRACK = track(Material.TIMBER);
    public static final RegistryEntry<Item> STEEL_TRACK = track(Material.STEEL);
    public static final RegistryEntry<Item> ALLOY_TRACK = track(Material.ALLOY);
    public static final RegistryEntry<Item> STARSTEEL_TRACK = track(Material.STARSTEEL);
    public static final RegistryEntry<Item> TIMBER_SUPPORT = block("timber_support", ModBlocks.TIMBER_SUPPORT);
    public static final RegistryEntry<Item> STEEL_SUPPORT = block("steel_support", ModBlocks.STEEL_SUPPORT);
    public static final RegistryEntry<Item> MINE_TRAIN_CAR = car(Family.MINE_TRAIN);
    public static final RegistryEntry<Item> TIMBER_CAR = car(Family.TIMBER);
    public static final RegistryEntry<Item> STEEL_CAR = car(Family.STEEL);
    public static final RegistryEntry<Item> SPINNER_CAR = car(Family.SPINNER);
    public static final RegistryEntry<Item> INVERTED_CAR = car(Family.INVERTED);
    public static final RegistryEntry<Item> WING_CAR = car(Family.WING);
    public static final RegistryEntry<Item> SINGLE_RAIL_CAR = car(Family.SINGLE_RAIL);
    public static final RegistryEntry<Item> MAG_CAR = car(Family.MAG);
    public static final RegistryEntry<Item> RIDE_DESIGNER = block("ride_designer", ModBlocks.RIDE_DESIGNER);
    public static final RegistryEntry<Item> BUILDER_CART = tool("builder_cart", RideTool.Job.DOCK, 1);
    public static final RegistryEntry<Item> CONTROL_DESK = block("control_desk", ModBlocks.CONTROL_DESK);
    public static final RegistryEntry<Item> POWER_INLET = block("power_inlet", ModBlocks.POWER_INLET);
    public static final RegistryEntry<Item> RIDE_GENERATOR = block("ride_generator", ModBlocks.RIDE_GENERATOR);

    public static final RegistryEntry<Item> ENTRANCE_GATE = block("entrance_gate", ModBlocks.ENTRANCE_GATE);
    public static final RegistryEntry<Item> EXIT_GATE = block("exit_gate", ModBlocks.EXIT_GATE);
    public static final RegistryEntry<Item> QUEUE_FENCE = block("queue_fence", ModBlocks.QUEUE_FENCE);
    public static final RegistryEntry<Item> RIDE_SIGN = block("ride_sign", ModBlocks.RIDE_SIGN);
    public static final RegistryEntry<Item> TRACK_SENSOR = block("track_sensor", ModBlocks.TRACK_SENSOR);
    public static final RegistryEntry<Item> RIDE_CAMERA = block("ride_camera", ModBlocks.RIDE_CAMERA);
    public static final RegistryEntry<Item> PHOTO_BOOTH = block("photo_booth", ModBlocks.PHOTO_BOOTH);
    public static final RegistryEntry<Item> FOG_JET = block("fog_jet", ModBlocks.FOG_JET);
    public static final RegistryEntry<Item> FLAME_JET = block("flame_jet", ModBlocks.FLAME_JET);
    public static final RegistryEntry<Item> CONFETTI_CANNON = block("confetti_cannon", ModBlocks.CONFETTI_CANNON);
    public static final RegistryEntry<Item> SHOW_LIGHT = block("show_light", ModBlocks.SHOW_LIGHT);
    public static final RegistryEntry<Item> RIDE_SPEAKER = block("ride_speaker", ModBlocks.RIDE_SPEAKER);
    public static final RegistryEntry<Item> CAROUSEL = flat(FlatKind.CAROUSEL);
    public static final RegistryEntry<Item> SKY_WHEEL = flat(FlatKind.SKY_WHEEL);
    public static final RegistryEntry<Item> STAR_FLYER = flat(FlatKind.STAR_FLYER);
    public static final RegistryEntry<Item> DROP_TOWER = flat(FlatKind.DROP_TOWER);
    public static final RegistryEntry<Item> RIDE_BLUEPRINT = plain("ride_blueprint", BlueprintItem::new, 16, true);
    /** Only ever comes out of a Photo Booth. */
    public static final RegistryEntry<Item> RIDE_PHOTO = plain("ride_photo", PhotoItem::new, 1, false);

    private ModItems() {
    }

    private static RegistryEntry<Item> track(Material material) {
        return tool(material.id() + "_track", RideTool.Job.MEND, 64);
    }

    private static RegistryEntry<Item> flat(FlatKind kind) {
        return block(kind.id(), ModBlocks.flatBase(kind));
    }

    private static RegistryEntry<Item> car(Family family) {
        RegistryEntry<Item> entry = ITEMS.register(family.id() + "_car",
                key -> new CarItem(family, PropertiesCompat.item(key).stacksTo(16)));
        ModCreativeTab.add(entry::get);
        return entry;
    }

    /** What track of {@code material} is laid with. */
    public static Item trackOf(Material material) {
        RegistryEntry<Item> entry = switch (material) {
            case STEEL -> STEEL_TRACK;
            case TIMBER -> TIMBER_TRACK;
            case ALLOY -> ALLOY_TRACK;
            case STARSTEEL -> STARSTEEL_TRACK;
        };
        return entry.get();
    }

    /** What the supports of such track are built with. */
    public static Item supportOf(Material material) {
        return (material == Material.TIMBER ? TIMBER_SUPPORT : STEEL_SUPPORT).get();
    }

    /** What the trains of {@code family} are made of. */
    public static Item carOf(Family family) {
        RegistryEntry<Item> entry = switch (family) {
            case STEEL -> STEEL_CAR;
            case MINE_TRAIN -> MINE_TRAIN_CAR;
            case TIMBER -> TIMBER_CAR;
            case SPINNER -> SPINNER_CAR;
            case INVERTED -> INVERTED_CAR;
            case WING -> WING_CAR;
            case SINGLE_RAIL -> SINGLE_RAIL_CAR;
            case MAG -> MAG_CAR;
        };
        return entry.get();
    }

    private static RegistryEntry<Item> tool(String id, RideTool.Job job, int stack) {
        RegistryEntry<Item> entry = ITEMS.register(id, key -> new RideTool(job, PropertiesCompat.item(key).stacksTo(stack)));
        ModCreativeTab.add(entry::get);
        return entry;
    }

    private static RegistryEntry<Item> plain(String id, Function<Item.Properties, Item> make, int stack, boolean tab) {
        RegistryEntry<Item> entry = ITEMS.register(id, key -> make.apply(PropertiesCompat.item(key).stacksTo(stack)));
        if (tab) {
            ModCreativeTab.add(entry::get);
        }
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
