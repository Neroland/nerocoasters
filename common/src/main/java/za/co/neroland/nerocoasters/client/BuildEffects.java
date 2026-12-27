package za.co.neroland.nerocoasters.client;

import java.util.HashSet;
import java.util.Set;

import org.jetbrains.annotations.Nullable;

import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.resources.Identifier;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;

import za.co.neroland.nerocoasters.network.RidePayloads.RideSync;

/** A few sparks and a soft clank where the Builder Cart lays a block. */
final class BuildEffects {

    /** The most blocks that spark at once. */
    private static final int MOST = 6;
    private static final int SPARKS = 7;
    private static final double FAR = 48;
    // By its name: vanilla keeps block sounds in another place on nearly every version.
    private static final SoundEvent CLANK = SoundEvent.createVariableRangeEvent(
            Identifier.fromNamespaceAndPath("minecraft", "block.metal.place"));

    private BuildEffects() {
    }

    /** The server sent a ride again: whatever it no longer lists as missing was just laid. */
    static void laid(RideSync before, RideSync now, @Nullable ClientCart cart) {
        ClientLevel level = Minecraft.getInstance().level;
        if (level == null || Minecraft.getInstance().player == null || before.broken().size() <= now.broken().size()
                || !(before.building() || cart != null && cart.working()) || !ClientRide.sameTrack(before, now)) {
            return;
        }
        Set<BlockPos> missing = new HashSet<>(now.broken());
        RandomSource random = level.getRandom();
        int left = MOST;
        for (BlockPos pos : before.broken()) {
            if (missing.contains(pos) || Minecraft.getInstance().player.distanceToSqr(pos.getX() + 0.5,
                    pos.getY() + 0.5, pos.getZ() + 0.5) > FAR * FAR) {
                continue;
            }
            for (int i = 0; i < SPARKS; i++) {
                level.addParticle(ParticleTypes.ELECTRIC_SPARK, pos.getX() + random.nextDouble(),
                        pos.getY() + random.nextDouble(), pos.getZ() + random.nextDouble(),
                        random.nextDouble() - 0.5, random.nextDouble() * 0.6, random.nextDouble() - 0.5);
            }
            level.playLocalSound(pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5, CLANK, SoundSource.BLOCKS,
                    0.35F, 1.3F + random.nextFloat() * 0.3F, false);
            if (--left == 0) {
                return;
            }
        }
    }
}
