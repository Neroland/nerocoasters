package za.co.neroland.nerocoasters.client;

import java.util.HashMap;
import java.util.Map;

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
import za.co.neroland.nerocoasters.track.TrackPath;
import za.co.neroland.nerocoasters.track.Vec;

/** The sounds of the rides near the listener: rolling and wind as loops, the lift chain and the brakes one by one. */
final class RideSounds {

    private static final double HEARD = 56;
    /** Below this speed, in blocks a second, a train makes no sound of its own. */
    private static final double SLOWEST = 0.4;
    /** The speed at which rolling and wind are at their loudest. */
    private static final double FAST = 28;
    private static final int CHAIN_TICKS = 4;

    private static final Map<Integer, Rolling> ROLLING = new HashMap<>();
    private static final Map<Integer, Boolean> BRAKING = new HashMap<>();
    private static @Nullable Wind wind;
    private static int ticks;

    private RideSounds() {
    }

    /** At the end of a client tick. */
    static void tick(Minecraft minecraft) {
        ticks++;
        ClientLevel level = minecraft.level;
        ROLLING.values().removeIf(Rolling::isStopped);
        BRAKING.keySet().removeIf(id -> ClientRides.ride(id) == null);
        if (level == null || minecraft.player == null) {
            return;
        }
        Vec3 ears = minecraft.player.getEyePosition();
        for (ClientRide ride : ClientRides.rides()) {
            Vec train = nearest(ride, ears);
            boolean near = train != null && ears.distanceTo(new Vec3(train.x(), train.y(), train.z())) < HEARD;
            if (near && ride.speed() > SLOWEST && !ROLLING.containsKey(ride.id())) {
                Rolling rolling = new Rolling(ride);
                ROLLING.put(ride.id(), rolling);
                minecraft.getSoundManager().play(rolling);
            }
            if (near && ride.lifting() && ticks % CHAIN_TICKS == 0) {
                level.playLocalSound(train.x(), train.y(), train.z(), ModSounds.LIFT_CHAIN.get(), SoundSource.BLOCKS,
                        0.5F, 0.9F + 0.1F * (ticks / CHAIN_TICKS % 2), false);
            }
            boolean before = Boolean.TRUE.equals(BRAKING.put(ride.id(), ride.braking()));
            if (near && ride.braking() && !before) {
                level.playLocalSound(train.x(), train.y(), train.z(), ModSounds.BRAKE_HISS.get(), SoundSource.BLOCKS,
                        0.6F, 1, false);
            }
        }
        if (minecraft.player.getVehicle() instanceof CarEntity car && (wind == null || wind.isStopped())) {
            ClientRide ride = ClientRides.ride(car.ride());
            if (ride != null && ride.speed() > 4) {
                wind = new Wind(car);
                minecraft.getSoundManager().play(wind);
            }
        }
    }

    /** The middle of the car nearest to the listener. */
    private static @Nullable Vec nearest(ClientRide ride, Vec3 ears) {
        TrackPath path = ride.path();
        if (path == null) {
            return null;
        }
        Vec from = new Vec(ears.x, ears.y, ears.z);
        Vec best = null;
        for (int i = 0; i < ride.cars(); i++) {
            Vec at = path.position(ride.car(i));
            if (best == null || at.minus(from).length() < best.minus(from).length()) {
                best = at;
            }
        }
        return best;
    }

    /** A loop that follows something and fades in and out. */
    private abstract static class Loop extends AbstractTickableSoundInstance {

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

        Rolling(ClientRide ride) {
            super(ModSounds.rolling(ride.livery().family()));
            this.ride = ride;
            tick();
        }

        @Override
        public void tick() {
            Minecraft minecraft = Minecraft.getInstance();
            if (minecraft.player == null || ClientRides.ride(ride.id()) != ride) {
                stop();
                return;
            }
            Vec3 ears = minecraft.player.getEyePosition();
            Vec at = nearest(ride, ears);
            double speed = at == null ? 0 : ride.speed();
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
            ClientRide ride = ClientRides.ride(car.ride());
            if (minecraft.player == null || ride == null) {
                stop();
                return;
            }
            double share = minecraft.player.getVehicle() == car ? Math.min(1, Math.max(0, ride.speed() - 4) / FAST) : 0;
            pitch = (float) (0.8 + 0.4 * share);
            ease(share * share * 0.7);
        }
    }
}
