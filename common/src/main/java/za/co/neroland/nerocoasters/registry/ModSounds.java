package za.co.neroland.nerocoasters.registry;

import java.util.List;
import java.util.stream.IntStream;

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

    /** The motor of a flat ride, for as long as it turns. */
    public static final RegistryEntry<SoundEvent> FLAT_HUM = sound("flat_hum");
    /** One step of the lift of a Drop Tower. */
    public static final RegistryEntry<SoundEvent> FLAT_CLANK = sound("flat_clank");
    /** A carriage that is let go. */
    public static final RegistryEntry<SoundEvent> FLAT_DROP = sound("flat_drop");
    /** The magnets that catch it. */
    public static final RegistryEntry<SoundEvent> FLAT_CATCH = sound("flat_catch");
    /** The bars of the seats, on their way down or up. */
    public static final RegistryEntry<SoundEvent> FLAT_BARS = sound("flat_bars");
    /** One note of a Carousel's organ. */
    public static final RegistryEntry<SoundEvent> ORGAN = sound("organ");
    /** One low note of it. */
    public static final RegistryEntry<SoundEvent> ORGAN_BASS = sound("organ_bass");

    /** A turnstile that lets somebody through. */
    public static final RegistryEntry<SoundEvent> GATE_OPEN = sound("gate_open");
    /** The shutter of a ride camera. */
    public static final RegistryEntry<SoundEvent> CAMERA_FLASH = sound("camera_flash");
    /** A confetti cannon. */
    public static final RegistryEntry<SoundEvent> CONFETTI = sound("confetti");
    /** A fog machine that blows. */
    public static final RegistryEntry<SoundEvent> FOG = sound("fog");
    /** A flame jet. */
    public static final RegistryEntry<SoundEvent> FLAME = sound("flame");
    /** What the tunes of a speaker are played on: one short note each, at its own pitch. */
    private static final List<RegistryEntry<SoundEvent>> TUNES =
            IntStream.range(0, 8).mapToObj(i -> sound("tune_" + i)).toList();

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

    /** The instrument of tune {@code number}. */
    public static SoundEvent tune(int number) {
        return TUNES.get(Math.floorMod(number, TUNES.size())).get();
    }

    /** Forces registration (common init step 3). */
    public static void init() {
    }
}
