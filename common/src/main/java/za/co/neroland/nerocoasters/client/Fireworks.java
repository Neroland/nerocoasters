package za.co.neroland.nerocoasters.client;

import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;

import it.unimi.dsi.fastutil.ints.IntArrayList;

import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.phys.Vec3;

import za.co.neroland.nerocoasters.track.TrackPath;
import za.co.neroland.nerocoasters.track.Vec;

/** About five seconds of fireworks along the track of a ride that was finished. Only seen and heard, only here. */
final class Fireworks {

    private static final int TICKS = 100;
    private static final int FEWEST = 10;
    private static final int MOST = 60;
    /** Further away than this nothing is lit. */
    private static final double FAR = 192;
    private static final int[] COLOURS = {0xC8F02E, 0xFFFFFF, 0x4FE3F0, 0xFFA62B};

    /** Ticks since each show began, by ride. */
    private static final Map<Integer, Integer> SHOWS = new HashMap<>();

    private Fireworks() {
    }

    static void start(int ride) {
        SHOWS.put(ride, 0);
    }

    static void clear() {
        SHOWS.clear();
    }

    /** How many bursts a track of this length gets. */
    static int bursts(double length) {
        return (int) Math.max(FEWEST, Math.min(MOST, length / 12));
    }

    /** How many of {@code all} bursts were lit once {@code tick} ticks are over. */
    static int lit(int all, int tick) {
        return all * Math.min(tick, TICKS) / TICKS;
    }

    static void tick(Minecraft minecraft) {
        ClientLevel level = minecraft.level;
        if (level == null || SHOWS.isEmpty()) {
            return;
        }
        for (Iterator<Map.Entry<Integer, Integer>> all = SHOWS.entrySet().iterator(); all.hasNext();) {
            Map.Entry<Integer, Integer> show = all.next();
            int tick = show.getValue();
            ClientRide ride = ClientRides.ride(show.getKey());
            if (tick >= TICKS || ride == null) {
                all.remove();
                continue;
            }
            show.setValue(tick + 1);
            TrackPath path = ride.path();
            if (path == null) {
                continue;
            }
            int bursts = bursts(path.length());
            for (int i = lit(bursts, tick); i < lit(bursts, tick + 1); i++) {
                burst(minecraft, level, path, i, bursts);
            }
        }
    }

    private static void burst(Minecraft minecraft, ClientLevel level, TrackPath path, int number, int bursts) {
        RandomSource random = level.getRandom();
        // Seven steps on each time, so the whole ride is lit at once and not from one end to the other.
        int place = bursts % 7 == 0 ? number : number * 7 % bursts;
        Vec at = path.position(path.length() * (place + random.nextDouble()) / bursts);
        double x = at.x() + random.nextDouble() * 6 - 3;
        double y = at.y() + 4 + random.nextDouble() * 7;
        double z = at.z() + random.nextDouble() * 6 - 3;
        Vec3 eye = minecraft.player == null ? Vec3.ZERO
                : minecraft.player.position();
        if (eye.distanceToSqr(x, y, z) > FAR * FAR) {
            return;
        }
        if (number % 4 == 0) {
            level.playLocalSound(x, y, z, SoundEvents.FIREWORK_ROCKET_LAUNCH, SoundSource.AMBIENT, 2,
                    0.9F + random.nextFloat() * 0.2F, false);
        }
        int keep = keep(minecraft);
        if (number % keep != 0) {
            return;
        }
        int first = COLOURS[random.nextInt(COLOURS.length)];
        int second = COLOURS[random.nextInt(COLOURS.length)];
        light(level, x, y, z, random.nextInt(3), new int[] {first, second}, random.nextInt(3) == 0);
    }

    /** One in this many bursts is lit, by the player's particle setting. */
    private static int keep(Minecraft minecraft) {
        return switch (minecraft.options.particles().get()) {
            case ALL -> 1;
            case DECREASED -> 2;
            case MINIMAL -> 6;
        };
    }

    /** @param shape 0 a small ball, 1 a large one, 2 a star */
    private static void light(ClientLevel level, double x, double y, double z, int shape, int[] colours,
            boolean twinkle) {
        //? if >=1.20.5 {
        net.minecraft.world.item.component.FireworkExplosion explosion =
                new net.minecraft.world.item.component.FireworkExplosion(
                        shape == 0 ? net.minecraft.world.item.component.FireworkExplosion.Shape.SMALL_BALL
                                : shape == 1 ? net.minecraft.world.item.component.FireworkExplosion.Shape.LARGE_BALL
                                : net.minecraft.world.item.component.FireworkExplosion.Shape.STAR,
                        new IntArrayList(colours), new IntArrayList(), shape == 2, twinkle);
        //?}
        //? if >=26.3 {
        level.createFireworks(x, y, z, 0, 0, 0, List.of(explosion), true);
        //?}
        //? if >=1.20.5 <26.3 {
        /*level.createFireworks(x, y, z, 0, 0, 0, List.of(explosion));
        *///?}
        //? if <1.20.5 {
        /*net.minecraft.nbt.CompoundTag explosion = new net.minecraft.nbt.CompoundTag();
        explosion.putByte("Type", (byte) shape);
        explosion.putIntArray("Colors", colours);
        explosion.putBoolean("Trail", shape == 2);
        explosion.putBoolean("Flicker", twinkle);
        net.minecraft.nbt.ListTag explosions = new net.minecraft.nbt.ListTag();
        explosions.add(explosion);
        net.minecraft.nbt.CompoundTag rocket = new net.minecraft.nbt.CompoundTag();
        rocket.put("Explosions", explosions);
        level.createFireworks(x, y, z, 0, 0, 0, rocket);
        *///?}
    }
}
