package za.co.neroland.nerocoasters.registry;

import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.sounds.SoundEvent;

import za.co.neroland.nerolandcore.registry.RegistrationProvider;
import za.co.neroland.nerolandcore.registry.RegistrationProvider.RegistryEntry;

import za.co.neroland.nerocoasters.NeroCoastersCommon;
import za.co.neroland.nerocoasters.ride.Family;

/** What a ride sounds like. {@code sounds.json} points each one at a sound of vanilla's own. */
public final class ModSounds {

    public static final RegistrationProvider<SoundEvent> SOUNDS =
            RegistrationProvider.get(Registries.SOUND_EVENT, NeroCoastersCommon.MOD_ID);

    /** Wheels on steel, for as long as a train rolls. */
    private static final RegistryEntry<SoundEvent> ROLLING_STEEL = sound("rolling_steel");
    /** Wheels clattering over wooden track. */
    private static final RegistryEntry<SoundEvent> ROLLING_WOOD = sound("rolling_wood");
    /** A train that floats: a soft hum. */
    private static final RegistryEntry<SoundEvent> ROLLING_MAG = sound("rolling_mag");
    /** One link of the lift chain. */
    public static final RegistryEntry<SoundEvent> LIFT_CHAIN = sound("lift_chain");
    /** A brake that catches a train. */
    public static final RegistryEntry<SoundEvent> BRAKE_HISS = sound("brake_hiss");
    /** A train shot out of a launch. */
    public static final RegistryEntry<SoundEvent> LAUNCH_WHOOSH = sound("launch_whoosh");
    /** The winch of a cable lift. */
    public static final RegistryEntry<SoundEvent> CABLE_HUM = sound("cable_hum");
    /** The wheels of a booster on a train. */
    public static final RegistryEntry<SoundEvent> BOOSTER_WHEELS = sound("booster_wheels");
    /** A block brake that closes on a train. */
    public static final RegistryEntry<SoundEvent> BLOCK_CLUNK = sound("block_clunk");
    /** A piece of track that falls with a train on it. */
    public static final RegistryEntry<SoundEvent> TRACK_DROPS = sound("track_drops");
    /** The motor of a piece of track that turns, slides or is lifted back up. */
    public static final RegistryEntry<SoundEvent> TRACK_MOTOR = sound("track_motor");
    /** The air past a rider's ears. */
    public static final RegistryEntry<SoundEvent> RIDE_WIND = sound("ride_wind");

    private ModSounds() {
    }

    private static RegistryEntry<SoundEvent> sound(String name) {
        return SOUNDS.register(name, key -> SoundEvent.createVariableRangeEvent(
                Identifier.fromNamespaceAndPath(NeroCoastersCommon.MOD_ID, name)));
    }

    /** What a train of {@code family} sounds like while it rolls. */
    public static SoundEvent rolling(Family family) {
        return (switch (family.material()) {
            case TIMBER -> ROLLING_WOOD;
            case STEEL, ALLOY -> ROLLING_STEEL;
            case STARSTEEL -> ROLLING_MAG;
        }).get();
    }

    /** Forces registration (common init step 3). */
    public static void init() {
    }
}
