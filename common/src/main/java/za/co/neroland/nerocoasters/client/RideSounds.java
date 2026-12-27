package za.co.neroland.nerocoasters.client;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;

import org.jetbrains.annotations.Nullable;

import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.resources.sounds.AbstractTickableSoundInstance;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.phys.Vec3;

import za.co.neroland.nerocoasters.entity.CarEntity;
import za.co.neroland.nerocoasters.registry.ModSounds;
import za.co.neroland.nerocoasters.ride.CarPlaces;
import za.co.neroland.nerocoasters.track.Mover;
import za.co.neroland.nerocoasters.track.Section;
import za.co.neroland.nerocoasters.track.TrackPath;
import za.co.neroland.nerocoasters.track.Vec;

/** The sounds of the rides near the listener: rolling and wind as loops, everything else one by one. */
final class RideSounds {

    static final double HEARD = 56;
    /** Below this speed, in blocks a second, a train makes no sound of its own. */
    private static final double SLOWEST = 0.4;
    /** The speed at which rolling and wind are at their loudest. */
    private static final double FAST = 28;
    /** From this speed on a rider hears the wind. */
    private static final double WINDY = 4;
    private static final int CHAIN_TICKS = 4;
    private static final int CABLE_TICKS = 14;
    private static final int MOTOR_TICKS = 12;

    private static final Map<ClientTrain, Rolling> ROLLING = new HashMap<>();
    private static final Map<ClientTrain, Set<SoundEvent>> SOUNDING = new HashMap<>();
    /** The rides with a piece of track that is falling. */
    private static final Set<ClientRide> DROPPING = new HashSet<>();
    private static @Nullable Wind wind;
    private static int ticks;

    private RideSounds() {
    }

    /** At the end of a client tick. */
    static void tick(Minecraft minecraft) {
        ticks++;
        ClientLevel level = minecraft.level;
        ROLLING.values().removeIf(Rolling::isStopped);
        DROPPING.retainAll(ClientRides.rides());
        SOUNDING.keySet().removeIf(train -> ClientRides.rides().stream().noneMatch(ride -> ride.trains().contains(train)));
        if (level == null || minecraft.player == null) {
            return;
        }
        Vec3 ears = minecraft.player.getEyePosition();
        for (ClientRide ride : ClientRides.rides()) {
            for (ClientTrain train : ride.trains()) {
                hear(minecraft, level, ears, ride, train);
            }
            hearTrack(level, ears, ride);
        }
        FlatSounds.tick(minecraft, level, ears, ticks);
        BoardMusic.tick(minecraft, level, ears);
        if (minecraft.player.getVehicle() instanceof CarEntity car && (wind == null || wind.isStopped())
                && speed(car) > WINDY) {
            wind = new Wind(car);
            minecraft.getSoundManager().play(wind);
        }
    }

    /** How fast a car or a cabin goes, in blocks a second; less than nothing when there is none. */
    private static double speed(CarEntity car) {
        ClientRide ride = ClientRides.ride(car.ride());
        if (ride != null && ride.flat() != null) {
            return FlatSounds.speed(ride.flat());
        }
        ClientTrain train = ride == null ? null : ride.train(car.train());
        return train == null ? -1 : train.speed();
    }

    private static void hear(Minecraft minecraft, ClientLevel level, Vec3 ears, ClientRide ride, ClientTrain train) {
        Vec at = nearest(train, ears);
        boolean near = at != null && ears.distanceTo(new Vec3(at.x(), at.y(), at.z())) < HEARD;
        if (near && train.speed() > SLOWEST && !ROLLING.containsKey(train)) {
            Rolling rolling = new Rolling(ride, train);
            ROLLING.put(train, rolling);
            minecraft.getSoundManager().play(rolling);
        }
        if (near && train.cabled() && ticks % CABLE_TICKS == 0) {
            play(level, at, ModSounds.CABLE_HUM.get(), 0.6F, 1);
        } else if (near && train.lifting() && !train.cabled() && ticks % CHAIN_TICKS == 0) {
            play(level, at, ModSounds.LIFT_CHAIN.get(), 0.5F, 0.9F + 0.1F * (ticks / CHAIN_TICKS % 2));
        }
        Set<SoundEvent> sounding = SOUNDING.computeIfAbsent(train, any -> new HashSet<>());
        begin(level, near ? at : null, sounding, train.braking() && !train.blocked(), ModSounds.BRAKE_HISS.get());
        begin(level, near ? at : null, sounding, train.blocked(), ModSounds.BLOCK_CLUNK.get());
        begin(level, near ? at : null, sounding, train.launching(), ModSounds.LAUNCH_WHOOSH.get());
        begin(level, near ? at : null, sounding, train.boosted(), ModSounds.BOOSTER_WHEELS.get());
    }

    /** The pieces of track that move: a drop whooshes as it falls, a motor moves everything else. */
    private static void hearTrack(ClientLevel level, Vec3 ears, ClientRide ride) {
        TrackPath path = ride.path();
        boolean drops = false;
        for (int i = 0; path != null && i < path.movers().size(); i++) {
            Mover mover = path.movers().get(i);
            int way = ride.moves(i);
            Vec at = path.origin().plus(mover.middle());
            if (way == 0) {
                continue;
            }
            boolean near = ears.distanceTo(new Vec3(at.x(), at.y(), at.z())) < HEARD;
            if (mover.kind() == Section.DROP && way > 0) {
                drops = true;
                if (near && !DROPPING.contains(ride)) {
                    play(level, at, ModSounds.TRACK_DROPS.get(), 0.9F, 1);
                }
            } else if (near && ticks % MOTOR_TICKS == 0) {
                play(level, at, ModSounds.TRACK_MOTOR.get(), 0.6F, 1);
            }
        }
        if (drops) {
            DROPPING.add(ride);
        } else {
            DROPPING.remove(ride);
        }
    }

    /** Plays a sound at {@code at} when what makes it has just begun; a train nobody hears has no place. */
    private static void begin(ClientLevel level, @Nullable Vec at, Set<SoundEvent> sounding, boolean now, SoundEvent sound) {
        if (!now) {
            sounding.remove(sound);
        } else if (sounding.add(sound) && at != null) {
            play(level, at, sound, 0.6F, 1);
        }
    }

    static void play(ClientLevel level, Vec at, SoundEvent sound, float volume, float pitch) {
        level.playLocalSound(at.x(), at.y(), at.z(), sound, SoundSource.BLOCKS, volume, pitch, false);
    }

    /** The middle of the car nearest to the listener. */
    static @Nullable Vec nearest(ClientTrain train, Vec3 ears) {
        CarPlaces places = train.places();
        if (places == null) {
            return null;
        }
        Vec from = new Vec(ears.x, ears.y, ears.z);
        Vec best = null;
        for (int i = 0; i < train.cars(); i++) {
            Vec at = places.position(train.car(i));
            if (best == null || at.minus(from).length() < best.minus(from).length()) {
                best = at;
            }
        }
        return best;
    }

    /** A loop that follows something and fades in and out. */
    abstract static class Loop extends AbstractTickableSoundInstance {

        Loop(SoundEvent sound) {
            super(sound, SoundSource.BLOCKS, SoundInstance.createUnseededRandom());
            looping = true;
            delay = 0;
            volume = 0.01F;
        }

        /** Eases to {@code loud}, and ends once that is nothing and it has faded. */
        void ease(double loud) {
            volume += (float) (loud - volume) * 0.25F;
            if (loud <= 0 && volume < 0.01F) {
                stop();
            }
        }

        @Override
        public boolean canStartSilent() {
            return true;
        }
    }

    private static final class Rolling extends Loop {

        private final ClientRide ride;
        private final ClientTrain train;

        Rolling(ClientRide ride, ClientTrain train) {
            super(ModSounds.rolling(ride.livery().family()));
            this.ride = ride;
            this.train = train;
            tick();
        }

        @Override
        public void tick() {
            Minecraft minecraft = Minecraft.getInstance();
            if (minecraft.player == null || ClientRides.ride(ride.id()) != ride
                    || ride.train(train.number()) != train) {
                stop();
                return;
            }
            Vec3 ears = minecraft.player.getEyePosition();
            Vec at = nearest(train, ears);
            double speed = at == null ? 0 : train.speed();
            if (at != null) {
                x = at.x();
                y = at.y();
                z = at.z();
                if (ears.distanceTo(new Vec3(x, y, z)) > HEARD + 8) {
                    speed = 0;
                }
            }
            double share = Math.min(1, speed / FAST);
            pitch = (float) (0.6 + 0.8 * share);
            ease(speed > SLOWEST ? 0.15 + 0.85 * share : 0);
        }
    }

    private static final class Wind extends Loop {

        private final CarEntity car;

        Wind(CarEntity car) {
            super(ModSounds.RIDE_WIND.get());
            this.car = car;
            relative = true;
            attenuation = SoundInstance.Attenuation.NONE;
        }

        @Override
        public void tick() {
            Minecraft minecraft = Minecraft.getInstance();
            double speed = speed(car);
            if (minecraft.player == null || speed < 0) {
                stop();
                return;
            }
            double share = minecraft.player.getVehicle() == car ? Math.min(1, Math.max(0, speed - WINDY) / FAST) : 0;
            pitch = (float) (0.8 + 0.4 * share);
            ease(share * share * 0.7);
        }
    }
}
