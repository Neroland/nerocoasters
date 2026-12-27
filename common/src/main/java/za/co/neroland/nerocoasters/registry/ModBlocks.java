package za.co.neroland.nerocoasters.registry;

import java.util.EnumMap;
import java.util.Map;

import net.minecraft.core.registries.Registries;
import net.minecraft.world.level.block.Block;
//? if >=26.4 {
import net.minecraft.world.level.block.sounds.BlockSoundSets;
//?} else {
/*import net.minecraft.world.level.block.SoundType;
*///?}
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.level.material.PushReaction;

import za.co.neroland.nerolandcore.registry.PropertiesCompat;
import za.co.neroland.nerolandcore.registry.RegistrationProvider;
import za.co.neroland.nerolandcore.registry.RegistrationProvider.RegistryEntry;

import za.co.neroland.nerocoasters.NeroCoastersCommon;
import za.co.neroland.nerocoasters.block.ControlDeskBlock;
import za.co.neroland.nerocoasters.block.EffectBlock;
import za.co.neroland.nerocoasters.block.FlatBaseBlock;
import za.co.neroland.nerocoasters.block.PhotoBoothBlock;
import za.co.neroland.nerocoasters.block.PowerInletBlock;
import za.co.neroland.nerocoasters.block.QueueFenceBlock;
import za.co.neroland.nerocoasters.block.RideCameraBlock;
import za.co.neroland.nerocoasters.block.RideDesignerBlock;
import za.co.neroland.nerocoasters.block.RideGateBlock;
import za.co.neroland.nerocoasters.block.RideGeneratorBlock;
import za.co.neroland.nerocoasters.block.RideSignBlock;
import za.co.neroland.nerocoasters.block.RideSpeakerBlock;
import za.co.neroland.nerocoasters.block.ShowLightBlock;
import za.co.neroland.nerocoasters.block.SupportBlock;
import za.co.neroland.nerocoasters.block.TrackNodeBlock;
import za.co.neroland.nerocoasters.block.TrackPieceBlock;
import za.co.neroland.nerocoasters.block.TrackSensorBlock;
import za.co.neroland.nerocoasters.flat.FlatKind;
import za.co.neroland.nerocoasters.ride.Material;

/** NeroCoasters' blocks, registered cross-loader through Neroland Core's {@link RegistrationProvider}. */
public final class ModBlocks {

    public static final RegistrationProvider<Block> BLOCKS =
            RegistrationProvider.get(Registries.BLOCK, NeroCoastersCommon.MOD_ID);

    public static final RegistryEntry<Block> TRACK_NODE = BLOCKS.register("track_node",
            key -> new TrackNodeBlock(track(PropertiesCompat.block(key))));

    /** Has no item: Steel Track is what it is made of. */
    public static final RegistryEntry<Block> TRACK_PIECE = BLOCKS.register("track_piece",
            key -> new TrackPieceBlock(track(PropertiesCompat.block(key))));

    public static final RegistryEntry<Block> STEEL_SUPPORT = BLOCKS.register("steel_support",
            key -> new SupportBlock(track(PropertiesCompat.block(key)), SupportBlock.POST));

    public static final RegistryEntry<Block> TIMBER_SUPPORT = BLOCKS.register("timber_support",
            key -> new SupportBlock(wood(track(PropertiesCompat.block(key))), SupportBlock.TRESTLE));

    public static final RegistryEntry<Block> RIDE_DESIGNER = BLOCKS.register("ride_designer",
            key -> new RideDesignerBlock(machine(PropertiesCompat.block(key)).noOcclusion()));

    public static final RegistryEntry<Block> CONTROL_DESK = BLOCKS.register("control_desk",
            key -> new ControlDeskBlock(machine(PropertiesCompat.block(key)).noOcclusion()));

    public static final RegistryEntry<Block> POWER_INLET = BLOCKS.register("power_inlet",
            key -> new PowerInletBlock(machine(PropertiesCompat.block(key))
                    .lightLevel(s -> s.getValue(PowerInletBlock.LIT) ? 6 : 0)));

    public static final RegistryEntry<Block> RIDE_GENERATOR = BLOCKS.register("ride_generator",
            key -> new RideGeneratorBlock(machine(PropertiesCompat.block(key))
                    .lightLevel(s -> s.getValue(RideGeneratorBlock.LIT) ? 13 : 0)));

    /** Lets guests in, and takes their fare. */
    public static final RegistryEntry<Block> ENTRANCE_GATE = BLOCKS.register("entrance_gate",
            key -> new RideGateBlock(machine(PropertiesCompat.block(key)).noOcclusion(), true));

    /** Lets everybody out and nobody in. */
    public static final RegistryEntry<Block> EXIT_GATE = BLOCKS.register("exit_gate",
            key -> new RideGateBlock(machine(PropertiesCompat.block(key)).noOcclusion(), false));

    public static final RegistryEntry<Block> QUEUE_FENCE = BLOCKS.register("queue_fence",
            key -> new QueueFenceBlock(metal(PropertiesCompat.block(key)).strength(1.5F, 6).noOcclusion()));

    public static final RegistryEntry<Block> RIDE_SIGN = BLOCKS.register("ride_sign",
            key -> new RideSignBlock(machine(PropertiesCompat.block(key)).noOcclusion().lightLevel(s -> 5)));

    public static final RegistryEntry<Block> TRACK_SENSOR = BLOCKS.register("track_sensor",
            key -> new TrackSensorBlock(machine(PropertiesCompat.block(key)).noOcclusion()));

    public static final RegistryEntry<Block> RIDE_CAMERA = BLOCKS.register("ride_camera",
            key -> new RideCameraBlock(machine(PropertiesCompat.block(key)).noOcclusion()));

    public static final RegistryEntry<Block> PHOTO_BOOTH = BLOCKS.register("photo_booth",
            key -> new PhotoBoothBlock(machine(PropertiesCompat.block(key)).noOcclusion().lightLevel(s -> 7)));

    public static final RegistryEntry<Block> FOG_JET = effect("fog_jet", EffectBlock.Kind.FOG);
    public static final RegistryEntry<Block> FLAME_JET = effect("flame_jet", EffectBlock.Kind.FLAME);
    public static final RegistryEntry<Block> CONFETTI_CANNON = effect("confetti_cannon", EffectBlock.Kind.CONFETTI);

    public static final RegistryEntry<Block> SHOW_LIGHT = BLOCKS.register("show_light",
            key -> new ShowLightBlock(machine(PropertiesCompat.block(key)).noOcclusion()
                    .lightLevel(s -> s.getValue(EffectBlock.POWERED) ? 12 : 0)));

    public static final RegistryEntry<Block> RIDE_SPEAKER = BLOCKS.register("ride_speaker",
            key -> new RideSpeakerBlock(machine(PropertiesCompat.block(key)).noOcclusion()));

    /** The bases of the flat rides, by kind. */
    private static final Map<FlatKind, RegistryEntry<Block>> FLAT_BASES = flatBases();

    private static Map<FlatKind, RegistryEntry<Block>> flatBases() {
        Map<FlatKind, RegistryEntry<Block>> out = new EnumMap<>(FlatKind.class);
        for (FlatKind kind : FlatKind.values()) {
            out.put(kind, BLOCKS.register(kind.id(),
                    key -> new FlatBaseBlock(machine(PropertiesCompat.block(key)).noOcclusion(), kind)));
        }
        return out;
    }

    /** The block a flat ride of {@code kind} is built from. */
    public static RegistryEntry<Block> flatBase(FlatKind kind) {
        return FLAT_BASES.get(kind);
    }

    private ModBlocks() {
    }

    /** The post that holds up track of {@code material}. */
    public static RegistryEntry<Block> support(Material material) {
        return material == Material.TIMBER ? TIMBER_SUPPORT : STEEL_SUPPORT;
    }

    /** Whether {@code state} is a post of any kind. */
    public static boolean isSupport(BlockState state) {
        return state.is(STEEL_SUPPORT.get()) || state.is(TIMBER_SUPPORT.get());
    }

    private static RegistryEntry<Block> effect(String id, EffectBlock.Kind kind) {
        return BLOCKS.register(id, key -> new EffectBlock(machine(PropertiesCompat.block(key)).noOcclusion()
                .lightLevel(s -> kind == EffectBlock.Kind.FLAME && s.getValue(EffectBlock.POWERED) ? 14 : 0), kind));
    }

    private static BlockBehaviour.Properties wood(BlockBehaviour.Properties properties) {
        //? if >=26.4 {
        return properties.mapColor(MapColor.WOOD).sound(BlockSoundSets.WOOD);
        //?} else {
        /*return properties.mapColor(MapColor.WOOD).sound(SoundType.WOOD);
        *///?}
    }

    private static BlockBehaviour.Properties metal(BlockBehaviour.Properties properties) {
        // 26.4 made block sounds a registry; before it they are SoundType constants.
        //? if >=26.4 {
        return properties.mapColor(MapColor.METAL).sound(BlockSoundSets.METAL);
        //?} else {
        /*return properties.mapColor(MapColor.METAL).sound(SoundType.METAL);
        *///?}
    }

    /** Whether {@code state} is part of a ride itself: a piece of its track, a node or a support. */
    public static boolean isTrack(BlockState state) {
        return state.is(TRACK_PIECE.get()) || state.is(TRACK_NODE.get()) || state.is(STEEL_SUPPORT.get())
                || state.is(TIMBER_SUPPORT.get());
    }

    private static BlockBehaviour.Properties track(BlockBehaviour.Properties properties) {
        return metal(properties).strength(1.5F, 6).noOcclusion()
                .pushReaction(PushReaction.IMMOVEABLE);
    }

    /** The properties of a machine: solid metal. */
    static BlockBehaviour.Properties machine(BlockBehaviour.Properties properties) {
        return metal(properties).strength(3, 6).requiresCorrectToolForDrops();
    }

    /** Forces registration (common init step 3). */
    public static void init() {
    }
}
