package za.co.neroland.nerocoasters.client;

import org.jetbrains.annotations.Nullable;

import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.phys.Vec3;

import za.co.neroland.nerocoasters.entity.CarEntity;
import za.co.neroland.nerocoasters.music.Beat;
import za.co.neroland.nerocoasters.music.Music;
import za.co.neroland.nerocoasters.music.Song;
import za.co.neroland.nerocoasters.music.Voice;
import za.co.neroland.nerocoasters.registry.ModSounds;
import za.co.neroland.nerocoasters.track.Vec;

/**
 * The music of a ride: all around whoever rides it, and from the nearest train or cabin for those beside it. Only one ride
 * is heard at a time. What is played hangs on the ride's own clock, so everybody in a train hears the same bar.
 */
final class BoardMusic {

    /** How far from a train its music is heard, in blocks. */
    private static final double HEARD = 24;
    private static final float ON_BOARD = 0.8F;
    /** A sound carries sixteen blocks for each whole of its volume. */
    private static final float BESIDE = 1.5F;
    /** Below this share of its speed a flat ride counts as standing. */
    private static final double STANDS = 0.05;
    private static final int TICKS = 20;

    private static final Beat BEAT = new Beat();
    private static @Nullable Source playing;

    /** What is heard: a train of a ride, 0 for a flat ride, and where; no place for those on board. */
    private record Source(ClientRide ride, int train, @Nullable Vec at) {

        boolean same(@Nullable Source other) {
            return other != null && ride == other.ride && train == other.train;
        }
    }

    private BoardMusic() {
    }

    /** At the end of a client tick. */
    static void tick(Minecraft minecraft, ClientLevel level, Vec3 ears) {
        Source now = RideSettings.music() == 0 ? null
                : minecraft.player.getVehicle() instanceof CarEntity car ? aboard(car, level) : beside(level, ears);
        if (now == null || !now.same(playing)) {
            BEAT.rest();
        }
        playing = now;
        if (now == null) {
            return;
        }
        long clock = clock(now.ride, now.train, level);
        Music music = now.ride.music();
        for (long tick = BEAT.first(clock); tick <= clock; tick++) {
            if (music.tune()) {
                int tune = music.choice() - Music.TUNE;
                for (Tunes.Note note : Tunes.at(tune, tick)) {
                    play(minecraft, level, now.at, ModSounds.tune(tune), 1, note.pitch());
                }
            } else {
                for (int note : music.song().at(tick, true)) {
                    play(minecraft, level, now.at, sound(note), Song.loud(note), pitch(note));
                }
            }
        }
    }

    private static @Nullable Source aboard(CarEntity car, ClientLevel level) {
        ClientRide ride = ClientRides.ride(car.ride());
        return ride != null && plays(ride) && clock(ride, car.train(), level) >= 0 ? new Source(ride, car.train(), null) : null;
    }

    private static @Nullable Source beside(ClientLevel level, Vec3 ears) {
        Source best = null;
        double nearest = HEARD;
        Vec from = new Vec(ears.x, ears.y, ears.z);
        for (ClientRide ride : ClientRides.rides()) {
            if (!plays(ride)) {
                continue;
            }
            ClientFlat flat = ride.flat();
            if (flat != null) {
                Vec at = FlatSounds.place(flat);
                double away = at.minus(from).length() - flat.flat().reach();
                if (away < nearest && clock(ride, 0, level) >= 0) {
                    nearest = away;
                    best = new Source(ride, 0, at);
                }
                continue;
            }
            for (ClientTrain train : ride.trains()) {
                Vec at = clock(ride, train.number(), level) < 0 ? null : RideSounds.nearest(train, ears);
                if (at != null && at.minus(from).length() < nearest) {
                    nearest = at.minus(from).length();
                    best = new Source(ride, train.number(), at);
                }
            }
        }
        return best;
    }

    private static boolean plays(ClientRide ride) {
        return ride.music().choice() > Music.OFF;
    }

    /** The tick its music is at, below zero while it is silent. */
    private static long clock(ClientRide ride, int number, ClientLevel level) {
        ClientFlat flat = ride.flat();
        if (flat != null) {
            // One that never stops has no beginning either: there the world's clock counts.
            return !ride.whole() || flat.rate() < STANDS ? -1
                    : flat.flat().kind().flows() ? level.getGameTime() : (long) (flat.now() * TICKS);
        }
        ClientTrain train = ride.train(number);
        return train == null || !train.under() ? -1 : train.clock();
    }

    private static void play(Minecraft minecraft, ClientLevel level, @Nullable Vec at, SoundEvent sound, float loud,
            float pitch) {
        float volume = loud * RideSettings.music() / 100F;
        if (at != null) {
            level.playLocalSound(at.x(), at.y(), at.z(), sound, SoundSource.RECORDS, BESIDE * volume, pitch, false);
            return;
        }
        minecraft.getSoundManager().play(new SimpleSoundInstance(BuiltInRegistries.SOUND_EVENT.getKey(sound),
                SoundSource.RECORDS, ON_BOARD * volume, pitch, SoundInstance.createUnseededRandom(), false, 0, SoundInstance.Attenuation.NONE, 0, 0, 0, true));
    }

    /** The sound for a note of a song: NeroNotes' own where it is installed, else one of ours. */
    static SoundEvent sound(int note) {
        Voice voice = Song.voice(note);
        SoundEvent own = own(voice);
        return own == null ? ModSounds.tune(voice.stand()) : own;
    }

    static float pitch(int note) {
        Voice voice = Song.voice(note);
        return own(voice) == null ? voice.standPitch(Song.key(note)) : voice.pitch(Song.key(note));
    }

    private static @Nullable SoundEvent own(Voice voice) {
        return BuiltInRegistries.SOUND_EVENT.getOptional(Identifier.parse(voice.sound())).orElse(null);
    }
}
