package za.co.neroland.nerocoasters.registry;

import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.sounds.SoundEvent;

import za.co.neroland.nerolandcore.registry.RegistrationProvider;
import za.co.neroland.nerolandcore.registry.RegistrationProvider.RegistryEntry;

import za.co.neroland.nerocoasters.NeroCoastersCommon;

/** What a ride sounds like. {@code sounds.json} points each one at a sound of vanilla's own. */
public final class ModSounds {

    public static final RegistrationProvider<SoundEvent> SOUNDS =
            RegistrationProvider.get(Registries.SOUND_EVENT, NeroCoastersCommon.MOD_ID);

    /** Wheels on steel, for as long as a train rolls. */
    public static final RegistryEntry<SoundEvent> TRAIN_ROLL = sound("train_roll");
    /** One link of the lift chain. */
    public static final RegistryEntry<SoundEvent> LIFT_CHAIN = sound("lift_chain");
    /** A brake that catches a train. */
    public static final RegistryEntry<SoundEvent> BRAKE_HISS = sound("brake_hiss");
    /** The air past a rider's ears. */
    public static final RegistryEntry<SoundEvent> RIDE_WIND = sound("ride_wind");

    private ModSounds() {
    }

    private static RegistryEntry<SoundEvent> sound(String name) {
        return SOUNDS.register(name, key -> SoundEvent.createVariableRangeEvent(
                Identifier.fromNamespaceAndPath(NeroCoastersCommon.MOD_ID, name)));
    }

    /** Forces registration (common init step 3). */
    public static void init() {
    }
}
