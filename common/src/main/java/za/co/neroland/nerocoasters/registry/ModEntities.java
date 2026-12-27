package za.co.neroland.nerocoasters.registry;

import net.minecraft.core.registries.Registries;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;

import za.co.neroland.nerolandcore.registry.RegistrationProvider;
import za.co.neroland.nerolandcore.registry.RegistrationProvider.RegistryEntry;

import za.co.neroland.nerocoasters.NeroCoastersCommon;
import za.co.neroland.nerocoasters.entity.CarEntity;

/** NeroCoasters' entity types: one car of a train. */
public final class ModEntities {

    public static final RegistrationProvider<EntityType<?>> ENTITIES =
            RegistrationProvider.get(Registries.ENTITY_TYPE, NeroCoastersCommon.MOD_ID);

    /** Not marked as never saved: Minecraft lets nobody ride such a type. A car refuses to be saved by itself. */
    public static final RegistryEntry<EntityType<CarEntity>> CAR = ENTITIES.register("car",
            key -> EntityType.Builder.<CarEntity>of(CarEntity::new, MobCategory.MISC)
                    .sized(1.7F, 1.4F)
                    .noSummon()
                    .clientTrackingRange(10)
                    .updateInterval(10)
                    .build(key));

    private ModEntities() {
    }

    /** Forces registration (common init step 3). */
    public static void init() {
    }
}
