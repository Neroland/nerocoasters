package za.co.neroland.nerocoasters.client;

import java.util.HashMap;
import java.util.Map;

import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.world.phys.Vec3;

import za.co.neroland.nerocoasters.flat.Flat;
import za.co.neroland.nerocoasters.flat.FlatKind;
import za.co.neroland.nerocoasters.flat.FlatProgram;
import za.co.neroland.nerocoasters.music.Music;
import za.co.neroland.nerocoasters.registry.ModSounds;
import za.co.neroland.nerocoasters.track.Vec;

/** The sounds of the rides without a track: a motor that hums as fast as they move, and what each does besides. */
final class FlatSounds {

    /** The speed at which a motor is at its loudest, in blocks a second. */
    private static final double FAST = 14;
    private static final double SLOWEST = 0.1;
    private static final int CLANK_TICKS = 5;
    private static final int CLANK_SLOW_TICKS = 9;
    /** A tune is heard this much further than other sounds. */
    private static final float ORGAN = 3;

    private static final Map<ClientRide, Heard> RIDES = new HashMap<>();

    /** What was heard of one ride. */
    private static final class Heard {
        private Hum hum;
        private boolean falling;
        private boolean caught;
        private boolean locked;
        private double sank;
    }

    private FlatSounds() {
    }

    /** At the end of a client tick. */
    static void tick(Minecraft minecraft, ClientLevel level, Vec3 ears, int ticks) {
        RIDES.keySet().retainAll(ClientRides.rides());
        for (ClientRide ride : ClientRides.rides()) {
            ClientFlat flat = ride.flat();
            if (flat == null || !ride.whole()) {
                continue;
            }
            Heard heard = RIDES.get(ride);
            if (heard == null) {
                heard = new Heard();
                heard.locked = flat.state().locked();
                RIDES.put(ride, heard);
            }
            Vec at = place(flat);
            boolean near = ears.distanceTo(new Vec3(at.x(), at.y(), at.z())) < RideSounds.HEARD + flat.flat().reach();
            if (near && speed(flat) > SLOWEST && (heard.hum == null || heard.hum.isStopped())) {
                heard.hum = new Hum(ride);
                minecraft.getSoundManager().play(heard.hum);
            }
            bars(level, flat, heard, at, near);
            rising(level, flat, heard, at, near, ticks);
            if (near && flat.flat().kind() == FlatKind.CAROUSEL && ride.music().choice() == Music.OWN) {
                organ(level, flat);
            }
        }
    }

    /** Where the motor of a ride is heard: on what moves. */
    static Vec place(ClientFlat flat) {
        Flat ride = flat.flat();
        double up = switch (ride.kind()) {
            case SKY_WHEEL -> 2;
            case STAR_FLYER -> flat.places(0).hub(flat.now());
            default -> 2 + flat.program().height(flat.now());
        };
        return ride.middle().plus(Vec.UP.times(up));
    }

    /** How fast its guests go now, in blocks a second. */
    static double speed(ClientFlat flat) {
        return flat.rate() <= 0 ? 0 : flat.places(0).speed(flat.now(), 0) * flat.rate();
    }

    private static void bars(ClientLevel level, ClientFlat flat, Heard heard, Vec at, boolean near) {
        boolean locked = flat.state().locked();
        if (locked != heard.locked && near && !flat.flat().kind().flows()) {
            RideSounds.play(level, at, ModSounds.FLAT_BARS.get(), 1, locked ? 1 : 1.25F);
        }
        heard.locked = locked;
    }

    /** The clank on the way up, the rush of a fall, and the magnets that end it. */
    private static void rising(ClientLevel level, ClientFlat flat, Heard heard, Vec at, boolean near, int ticks) {
        FlatProgram program = flat.program();
        double sinks = program.height(flat.before()) - program.height(flat.now());
        boolean falling = program.falling(flat.now()) && flat.rate() > 0;
        if (falling && !heard.falling) {
            heard.caught = false;
            if (near) {
                RideSounds.play(level, at, ModSounds.FLAT_DROP.get(), 2, 1);
            }
        }
        if (falling && !heard.caught && sinks < heard.sank - 0.02) {
            heard.caught = true;
            if (near) {
                RideSounds.play(level, at, ModSounds.FLAT_CATCH.get(), 2, 1);
            }
        }
        boolean tower = flat.flat().kind() == FlatKind.DROP_TOWER;
        if (near && sinks < -0.01 && ticks % (tower ? CLANK_TICKS : CLANK_SLOW_TICKS) == 0) {
            RideSounds.play(level, at, ModSounds.FLAT_CLANK.get(), tower ? 1.2F : 0.8F, 0.95F + 0.05F * (ticks % 3));
        }
        heard.falling = falling;
        heard.sank = sinks;
    }

    private static void organ(ClientLevel level, ClientFlat flat) {
        int before = Organ.step(flat.before());
        int now = Organ.step(flat.now());
        float loud = ORGAN * RideSettings.music() / 100;
        if (now <= before || loud == 0) {
            return;
        }
        Vec at = flat.flat().middle().plus(Vec.UP.times(3));
        for (Organ.Pipe pipe : Organ.at(now)) {
            RideSounds.play(level, at, (pipe.bass() ? ModSounds.ORGAN_BASS : ModSounds.ORGAN).get(), loud * pipe.volume(),
                    pipe.pitch());
        }
    }

    private static final class Hum extends RideSounds.Loop {

        private final ClientRide ride;

        Hum(ClientRide ride) {
            super(ModSounds.FLAT_HUM.get());
            this.ride = ride;
            tick();
        }

        @Override
        public void tick() {
            Minecraft minecraft = Minecraft.getInstance();
            ClientFlat flat = ride.flat();
            if (minecraft.player == null || flat == null || ClientRides.ride(ride.id()) != ride) {
                stop();
                return;
            }
            Vec at = place(flat);
            x = at.x();
            y = at.y();
            z = at.z();
            // Nothing drives a fall.
            double speed = !ride.whole() || flat.program().falling(flat.now()) ? 0 : speed(flat);
            double share = Math.min(1, speed / FAST);
            pitch = (float) (0.7 + 0.7 * share);
            ease(speed > SLOWEST ? 0.35 + 0.65 * share : 0);
        }
    }
}
