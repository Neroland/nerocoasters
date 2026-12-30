package za.co.neroland.nerocoasters.registry;

import java.util.Arrays;
import java.util.Set;

import net.minecraft.core.registries.Registries;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntityType;

import za.co.neroland.nerolandcore.registry.RegistrationProvider;
import za.co.neroland.nerolandcore.registry.RegistrationProvider.RegistryEntry;

import za.co.neroland.nerocoasters.NeroCoastersCommon;
import za.co.neroland.nerocoasters.block.FlatBaseBlockEntity;
import za.co.neroland.nerocoasters.block.PowerInletBlockEntity;
import za.co.neroland.nerocoasters.block.RideDesignerBlockEntity;
import za.co.neroland.nerocoasters.block.RideGeneratorBlockEntity;
import za.co.neroland.nerocoasters.block.RideSignBlockEntity;
import za.co.neroland.nerocoasters.block.RideSpeakerBlockEntity;
import za.co.neroland.nerocoasters.block.TrackEyeBlockEntity;
import za.co.neroland.nerocoasters.flat.FlatKind;
import za.co.neroland.nerocoasters.platform.Services;

/** NeroCoasters' block entity types. */
public final class ModBlockEntities {

    public static final RegistrationProvider<BlockEntityType<?>> BLOCK_ENTITIES =
            RegistrationProvider.get(Registries.BLOCK_ENTITY_TYPE, NeroCoastersCommon.MOD_ID);

    public static final RegistryEntry<BlockEntityType<PowerInletBlockEntity>> POWER_INLET =
            BLOCK_ENTITIES.register("power_inlet",
            //? if >=1.21.2 {
            key -> new BlockEntityType<>(PowerInletBlockEntity::new, Set.of(ModBlocks.POWER_INLET.get())));
            //?} else {
            /*// Before 1.21.2 a block entity type is built through its builder.
            key -> BlockEntityType.Builder.of(PowerInletBlockEntity::new, ModBlocks.POWER_INLET.get()).build(null));
            *///?}

    public static final RegistryEntry<BlockEntityType<RideGeneratorBlockEntity>> RIDE_GENERATOR =
            BLOCK_ENTITIES.register("ride_generator",
            //? if >=1.21.2 {
            key -> new BlockEntityType<>(Services.PLATFORM::rideGenerator, Set.of(ModBlocks.RIDE_GENERATOR.get())));
            //?} else {
            /*key -> BlockEntityType.Builder.of(Services.PLATFORM::rideGenerator, ModBlocks.RIDE_GENERATOR.get()).build(null));
            *///?}

    public static final RegistryEntry<BlockEntityType<RideDesignerBlockEntity>> RIDE_DESIGNER =
            BLOCK_ENTITIES.register("ride_designer",
            //? if >=1.21.2 {
            key -> new BlockEntityType<>(RideDesignerBlockEntity::new, Set.of(ModBlocks.RIDE_DESIGNER.get())));
            //?} else {
            /*key -> BlockEntityType.Builder.of(RideDesignerBlockEntity::new, ModBlocks.RIDE_DESIGNER.get()).build(null));
            *///?}

    /** Shared by the bases of all four flat rides. */
    public static final RegistryEntry<BlockEntityType<FlatBaseBlockEntity>> FLAT_BASE =
            BLOCK_ENTITIES.register("flat_base",
            //? if >=1.21.2 {
            key -> new BlockEntityType<>(FlatBaseBlockEntity::new, Set.of(flatBases())));
            //?} else {
            /*key -> BlockEntityType.Builder.of(FlatBaseBlockEntity::new, flatBases()).build(null));
            *///?}

    private static Block[] flatBases() {
        return Arrays.stream(FlatKind.values()).map(kind -> ModBlocks.flatBase(kind).get()).toArray(Block[]::new);
    }

    /** Shared by the Track Sensor and the Ride Camera: both look for trains. */
    public static final RegistryEntry<BlockEntityType<TrackEyeBlockEntity>> TRACK_EYE =
            BLOCK_ENTITIES.register("track_eye",
            //? if >=1.21.2 {
            key -> new BlockEntityType<>(TrackEyeBlockEntity::new, Set.of(ModBlocks.TRACK_SENSOR.get(), ModBlocks.RIDE_CAMERA.get())));
            //?} else {
            /*key -> BlockEntityType.Builder.of(TrackEyeBlockEntity::new, ModBlocks.TRACK_SENSOR.get(), ModBlocks.RIDE_CAMERA.get()).build(null));
            *///?}

    public static final RegistryEntry<BlockEntityType<RideSignBlockEntity>> RIDE_SIGN =
            BLOCK_ENTITIES.register("ride_sign",
            //? if >=1.21.2 {
            key -> new BlockEntityType<>(RideSignBlockEntity::new, Set.of(ModBlocks.RIDE_SIGN.get())));
            //?} else {
            /*key -> BlockEntityType.Builder.of(RideSignBlockEntity::new, ModBlocks.RIDE_SIGN.get()).build(null));
            *///?}

    public static final RegistryEntry<BlockEntityType<RideSpeakerBlockEntity>> RIDE_SPEAKER =
            BLOCK_ENTITIES.register("ride_speaker",
            //? if >=1.21.2 {
            key -> new BlockEntityType<>(RideSpeakerBlockEntity::new, Set.of(ModBlocks.RIDE_SPEAKER.get())));
            //?} else {
            /*key -> BlockEntityType.Builder.of(RideSpeakerBlockEntity::new, ModBlocks.RIDE_SPEAKER.get()).build(null));
            *///?}

    private ModBlockEntities() {
    }

    /** Forces registration (common init step 3, after the blocks). */
    public static void init() {
    }
}
