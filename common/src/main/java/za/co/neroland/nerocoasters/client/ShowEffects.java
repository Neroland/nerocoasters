package za.co.neroland.nerocoasters.client;

import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;

import org.jetbrains.annotations.Nullable;
import org.joml.Quaternionf;

import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.chunk.LevelChunkSection;
import net.minecraft.world.phys.Vec3;

import za.co.neroland.nerocoasters.block.EffectBlock;
import za.co.neroland.nerocoasters.block.RideCameraBlock;
import za.co.neroland.nerocoasters.block.RideGateBlock;
import za.co.neroland.nerocoasters.block.RideSpeakerBlock;
import za.co.neroland.nerocoasters.block.ShowLightBlock;
import za.co.neroland.nerocoasters.client.RideSettings.Option;
import za.co.neroland.nerocoasters.client.mesh.ShowMesh;
import za.co.neroland.nerocoasters.client.mesh.ViewCone;
import za.co.neroland.nerocoasters.music.Song;
import za.co.neroland.nerocoasters.registry.ModSounds;
import za.co.neroland.nerocoasters.track.Vec;

/**
 * What the show blocks, gates and ride cameras near the player look and sound like. The blocks only have their state;
 * this finds them in the chunks around the player, a few chunks a tick, and plays whatever their states say. Nothing
 * here touches the world.
 */
final class ShowEffects {

    /** Chunks around the player that are looked through, and how many of them in a tick. */
    private static final int CHUNKS = 6;
    private static final int A_TICK = 4;
    private static final int ROW = 2 * CHUNKS + 1;
    /** Blocks further away than this are forgotten. */
    private static final double FAR = (CHUNKS + 2) * 16.0;
    /** Particles further away than this are not made. */
    private static final double SEEN = 64;
    private static final int BREATH = 26;
    private static final int AIM = 10;

    private static final Map<BlockPos, Shown> FOUND = new HashMap<>();
    /** The songs of the Ride Speakers that were heard here. */
    private static final Map<BlockPos, Song> SONGS = new HashMap<>();
    private static final Confetti CONFETTI = new Confetti(5);
    private static @Nullable ClientLevel level;
    private static int next;
    private static int ticks;

    private ShowEffects() {
    }

    /** One block, and what is still going on at it. */
    private static final class Shown {
        private final Steady steady = new Steady();
        private BlockState state;
        /** For how many ticks it has been on. */
        private int on;
        /** The blocks a beam of light goes. */
        private int reach;
        /** The tune that plays, or -1, how far it is and where it stops. */
        private int tune = -1;
        private int beat;
        private int until;

        private Shown(BlockState state) {
            this.state = state;
        }

        private void play(int number, int ticks) {
            tune = number;
            beat = 0;
            until = ticks;
        }
    }

    static void song(BlockPos pos, Song song) {
        SONGS.put(pos.immutable(), song);
    }

    private static boolean shows(BlockState state) {
        return state.getBlock() instanceof EffectBlock || state.getBlock() instanceof RideCameraBlock
                || state.getBlock() instanceof RideGateBlock;
    }

    private static boolean lit(BlockState state) {
        return state.getValue(state.getBlock() instanceof RideGateBlock ? RideGateBlock.OPEN : BlockStateProperties.POWERED);
    }

    private static Direction facing(BlockState state) {
        return state.getValue(state.getBlock() instanceof EffectBlock ? BlockStateProperties.FACING
                : HorizontalDirectionalBlock.FACING);
    }

    /** At the end of a client tick. */
    static void tick(Minecraft minecraft) {
        if (minecraft.level != level) {
            level = minecraft.level;
            FOUND.clear();
            SONGS.clear();
            CONFETTI.clear();
        }
        if (level == null || minecraft.player == null) {
            return;
        }
        ticks++;
        Vec3 ears = minecraft.player.getEyePosition();
        for (int i = 0; i < A_TICK; i++) {
            next = (next + 1) % (ROW * ROW);
            search(level, minecraft.player.chunkPosition().getMinBlockX() / 16 + next % ROW - CHUNKS,
                    minecraft.player.chunkPosition().getMinBlockZ() / 16 + next / ROW - CHUNKS);
        }
        boolean reduced = RideSettings.on(Option.REDUCED_EFFECTS);
        Iterator<Map.Entry<BlockPos, Shown>> all = FOUND.entrySet().iterator();
        while (all.hasNext()) {
            Map.Entry<BlockPos, Shown> one = all.next();
            BlockPos pos = one.getKey();
            double away = Math.sqrt(pos.distToCenterSqr(ears.x, ears.y, ears.z));
            BlockState now = away > FAR || !level.hasChunkAt(pos) ? null : level.getBlockState(pos);
            if (now == null || !shows(now)) {
                all.remove();
                continue;
            }
            tick(level, pos, one.getValue(), now, away < SEEN, reduced);
        }
        CONFETTI.tick(ShowEffects::solid);
    }

    private static void search(ClientLevel level, int x, int z) {
        LevelChunk chunk = level.getChunkSource().getChunkNow(x, z);
        if (chunk == null) {
            return;
        }
        LevelChunkSection[] sections = chunk.getSections();
        for (int i = 0; i < sections.length; i++) {
            LevelChunkSection section = sections[i];
            if (section == null || section.hasOnlyAir() || !section.maybeHas(ShowEffects::shows)) {
                continue;
            }
            int bottom = level.getMinY() + i * 16;
            for (int cell = 0; cell < 4096; cell++) {
                BlockState state = section.getBlockState(cell & 15, cell >> 8, cell >> 4 & 15);
                if (shows(state)) {
                    FOUND.computeIfAbsent(new BlockPos(x * 16 + (cell & 15), bottom + (cell >> 8), z * 16 + (cell >> 4 & 15)),
                            at -> new Shown(state));
                }
            }
        }
    }

    private static void tick(ClientLevel level, BlockPos pos, Shown shown, BlockState now, boolean near, boolean reduced) {
        BlockState before = shown.state;
        shown.state = now;
        boolean same = before.getBlock() == now.getBlock();
        boolean lit = lit(now);
        boolean begins = same && lit && !lit(before);
        shown.on = lit ? shown.on + 1 : 0;
        shown.steady.tick(lit, reduced);
        if (now.getBlock() instanceof RideGateBlock) {
            if (same && lit != lit(before)) {
                sound(level, pos, ModSounds.GATE_OPEN.get(), lit ? 0.6F : 0.35F, lit ? 1 : 0.75F);
            }
        } else if (now.getBlock() instanceof RideCameraBlock) {
            if (begins) {
                sound(level, pos, ModSounds.CAMERA_FLASH.get(), 0.8F, 1);
            }
        } else {
            effect(level, pos, shown, before, now, begins, near, reduced);
        }
    }

    private static void effect(ClientLevel level, BlockPos pos, Shown shown, BlockState before, BlockState now, boolean begins,
            boolean near, boolean reduced) {
        Vec along = vec(facing(now));
        Vec mouth = middle(pos).plus(along.times(0.56));
        switch (((EffectBlock) now.getBlock()).kind()) {
            case FOG -> {
                if (shown.on > 0 && near) {
                    fog(level, mouth, along, reduced ? 1 : 3);
                    breathe(level, pos, shown, ModSounds.FOG.get(), 0.5F);
                }
            }
            case FLAME -> {
                if (shown.steady.on() && near) {
                    flame(level, mouth, along, reduced);
                }
                if (begins) {
                    sound(level, pos, ModSounds.FLAME.get(), 0.9F, 1);
                } else if (shown.on > 1 && near && shown.on % BREATH == 0) {
                    sound(level, pos, ModSounds.FLAME.get(), 0.35F, 0.8F);
                }
            }
            case CONFETTI -> {
                if (begins) {
                    CONFETTI.burst(mouth, along, reduced ? Confetti.BURST_REDUCED : Confetti.BURST);
                    sound(level, pos, ModSounds.CONFETTI.get(), 1, 1);
                }
            }
            case LIGHT -> {
                if (shown.reach == 0 || shown.on > 0 && ticks % AIM == Math.floorMod(pos.hashCode(), AIM)) {
                    shown.reach = reach(level, pos, facing(now));
                }
            }
            case SPEAKER -> speak(level, pos, shown, before, now, begins, near);
        }
    }

    private static void breathe(ClientLevel level, BlockPos pos, Shown shown, SoundEvent sound, float volume) {
        if (shown.on % BREATH == 1) {
            sound(level, pos, sound, shown.on == 1 ? volume : volume * 0.6F, 1);
        }
    }

    private static void fog(ClientLevel level, Vec mouth, Vec along, int puffs) {
        RandomSource random = level.getRandom();
        for (int i = 0; i < puffs; i++) {
            double speed = 0.18 + 0.22 * random.nextDouble();
            level.addParticle(ParticleTypes.CLOUD, mouth.x(), mouth.y(), mouth.z(), along.x() * speed + spread(random, 0.05),
                    along.y() * speed + spread(random, 0.05), along.z() * speed + spread(random, 0.05));
        }
    }

    private static void flame(ClientLevel level, Vec mouth, Vec along, boolean reduced) {
        RandomSource random = level.getRandom();
        for (int i = 0; i < (reduced ? 1 : 5); i++) {
            double speed = reduced ? 0.08 : 0.15 + 0.3 * random.nextDouble();
            level.addParticle(reduced ? ParticleTypes.SMALL_FLAME : ParticleTypes.FLAME, mouth.x() + spread(random, 0.08),
                    mouth.y() + spread(random, 0.08), mouth.z() + spread(random, 0.08),
                    along.x() * speed + spread(random, 0.02), along.y() * speed + spread(random, 0.02),
                    along.z() * speed + spread(random, 0.02));
        }
        if (!reduced && ticks % 3 == 0) {
            level.addParticle(ParticleTypes.SMOKE, mouth.x() + along.x() * 1.5, mouth.y() + along.y() * 1.5,
                    mouth.z() + along.z() * 1.5, along.x() * 0.1, along.y() * 0.1 + 0.03, along.z() * 0.1);
        }
    }

    private static double spread(RandomSource random, double much) {
        return (random.nextDouble() * 2 - 1) * much;
    }

    /** One tune, or the song it was given, at every signal; choosing another one plays a taste of it. */
    private static void speak(ClientLevel level, BlockPos pos, Shown shown, BlockState before, BlockState now, boolean begins,
            boolean near) {
        int tune = now.getValue(RideSpeakerBlock.TUNE);
        if (begins) {
            shown.play(tune, Integer.MAX_VALUE);
        } else if (before.getBlock() == now.getBlock() && before.getValue(RideSpeakerBlock.TUNE) != tune) {
            shown.play(tune, Tunes.TASTE);
        }
        if (shown.tune < 0) {
            return;
        }
        if (shown.tune == RideSpeakerBlock.SONG) {
            sing(level, pos, shown, now, near);
            return;
        }
        for (Tunes.Note note : Tunes.of(shown.tune)) {
            if (note.tick() != shown.beat) {
                continue;
            }
            sound(level, pos, ModSounds.tune(shown.tune), 2, note.pitch());
            if (near) {
                floats(level, pos, now, note.key());
            }
        }
        shown.beat++;
        if (shown.beat > Math.min(shown.until, Tunes.length(shown.tune))) {
            shown.tune = -1;
        }
    }

    /** One tick of the song a speaker was given. */
    private static void sing(ClientLevel level, BlockPos pos, Shown shown, BlockState now, boolean near) {
        Song song = SONGS.getOrDefault(pos, Song.NONE);
        for (int note : song.at(shown.beat, false)) {
            sound(level, pos, BoardMusic.sound(note), 2 * Song.loud(note), BoardMusic.pitch(note));
            if (near) {
                floats(level, pos, now, Song.key(note) % 25);
            }
        }
        shown.beat++;
        if (shown.beat > Math.min(shown.until, song.to())) {
            shown.tune = -1;
        }
    }

    /** A note out of a speaker. */
    private static void floats(ClientLevel level, BlockPos pos, BlockState now, int key) {
        Vec from = middle(pos).plus(vec(facing(now)).times(0.7));
        level.addParticle(ParticleTypes.NOTE, from.x(), from.y() + 0.2, from.z(), key / 24.0, 0, 0);
    }

    /** Whole blocks from a light to the first thing that stops it. */
    private static int reach(ClientLevel level, BlockPos pos, Direction facing) {
        BlockPos.MutableBlockPos at = pos.mutable();
        for (int i = 1; i <= ShowMesh.REACH; i++) {
            at.move(facing);
            if (level.getBlockState(at).canOcclude()) {
                return i - 1;
            }
        }
        return ShowMesh.REACH;
    }

    private static boolean solid(double x, double y, double z) {
        BlockPos pos = BlockPos.containing(x, y, z);
        BlockState state = level == null ? null : level.getBlockState(pos);
        return state != null && !state.isAir() && state.getCollisionShape(level, pos).toAabbs().stream()
                .anyMatch(box -> box.contains(x - pos.getX(), y - pos.getY(), z - pos.getZ()));
    }

    private static void sound(ClientLevel level, BlockPos pos, SoundEvent sound, float volume, float pitch) {
        level.playLocalSound(pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5, sound, SoundSource.BLOCKS, volume, pitch,
                false);
    }

    private static Vec middle(BlockPos pos) {
        return new Vec(pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5);
    }

    private static Vec vec(Direction way) {
        return new Vec(way.getStepX(), way.getStepY(), way.getStepZ());
    }

    /** Whether there is anything to draw. */
    static boolean drawn() {
        return !FOUND.isEmpty() || !CONFETTI.flakes().isEmpty();
    }

    /** Adds the flakes to {@code solid} and light to {@code glow}. */
    static void draw(ClientLevel level, Vec3 camera, ViewCone cone, float partial, List<RideRenderer.Draw> solid,
            List<RideRenderer.Draw> glow) {
        FOUND.forEach((pos, shown) -> {
            boolean lamp = shown.state.getBlock() instanceof ShowLightBlock;
            float bright = shown.steady.level(partial);
            if (bright <= 0 || !lamp && (!(shown.state.getBlock() instanceof RideCameraBlock)
                    || RideSettings.on(Option.REDUCED_EFFECTS))) {
                return;
            }
            Vec along = vec(facing(shown.state));
            Vec at = RideRenderer.from(middle(pos), camera).plus(along.times(0.5));
            double half = lamp ? shown.reach / 2.0 : 0;
            Vec middle = at.plus(along.times(half));
            if (lamp && shown.reach == 0 || !cone.sees(middle.x(), middle.y(), middle.z(), half + 3)) {
                return;
            }
            Vec up = along.y() == 0 ? Vec.UP : new Vec(0, 0, 1);
            glow.add(new RideRenderer.Draw(lamp ? ShowMesh.beam(shown.state.getValue(ShowLightBlock.COLOR).getId() + 1, shown.reach)
                    : ShowMesh.flash(), at, RideView.frame(along, up), RideRenderer.BRIGHT, bright));
        });
        for (Confetti.Flake flake : CONFETTI.flakes()) {
            Vec where = flake.at(partial);
            Vec at = RideRenderer.from(where, camera);
            if (at.length() > SEEN || !cone.sees(at.x(), at.y(), at.z(), 0.2)) {
                continue;
            }
            double turned = flake.turned(partial);
            Quaternionf turn = new Quaternionf().rotateY((float) (turned * flake.turnY));
            if (!flake.lies()) {
                turn.rotateX((float) (turned * flake.turnX));
            }
            solid.add(new RideRenderer.Draw(ShowMesh.flake(flake.colour), (float) at.x(), (float) at.y() + 0.01F, (float) at.z(),
                    turn, Math.max(0.01F, flake.size(partial)), new int[] {RideRenderer.light(level, where)}, 0));
        }
    }
}
