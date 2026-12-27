package za.co.neroland.nerocoasters.command;

import java.util.List;

import com.mojang.brigadier.context.CommandContext;

import net.minecraft.commands.CommandSourceStack;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;

import za.co.neroland.nerocoasters.ride.Ride;
import za.co.neroland.nerocoasters.ride.RideStore;
import za.co.neroland.nerocoasters.server.TrackWork;
import za.co.neroland.nerocoasters.track.TrackNode;

/**
 * {@code /nerocoasters gallery} and {@code gallery clear}: a finished ride to try, for operators in creative mode. It
 * belongs to nobody, needs no power, and is built through free space only. There is one at a time in each dimension.
 */
final class GalleryCommands {

    private GalleryCommands() {
    }

    static int build(CommandContext<CommandSourceStack> c) {
        ServerPlayer player = creativePlayer(c.getSource());
        if (player == null) {
            return 0;
        }
        ServerLevel level = c.getSource().getLevel();
        BlockPos at = player.blockPosition();
        List<TrackNode> nodes = GalleryLayout.ride(at.getX(), at.getY(), at.getZ());
        clear(level);
        if (!free(level, nodes)) {
            c.getSource().sendFailure(Component.translatable("nerocoasters.gallery.no_room"));
            return 0;
        }
        TrackWork.buildShow(level, nodes, GalleryLayout.CARS);
        c.getSource().sendSuccess(() -> Component.translatable("nerocoasters.gallery.built"), false);
        return 1;
    }

    static int clear(CommandContext<CommandSourceStack> c) {
        if (creativePlayer(c.getSource()) == null) {
            return 0;
        }
        if (clear(c.getSource().getLevel()) == 0) {
            c.getSource().sendFailure(Component.translatable("nerocoasters.gallery.none"));
            return 0;
        }
        c.getSource().sendSuccess(() -> Component.translatable("nerocoasters.gallery.cleared"), false);
        return 1;
    }

    private static int clear(ServerLevel level) {
        List<Ride> shows = RideStore.get(level).rides().stream().filter(Ride::show).toList();
        shows.forEach(ride -> TrackWork.removeShow(level, ride));
        return shows.size();
    }

    private static boolean free(ServerLevel level, List<TrackNode> nodes) {
        for (TrackNode node : nodes) {
            if (!free(level, Ride.at(node))) {
                return false;
            }
        }
        for (BlockPos pos : RideStore.piecesOf(nodes, true)) {
            if (!free(level, pos)) {
                return false;
            }
        }
        return true;
    }

    private static boolean free(ServerLevel level, BlockPos pos) {
        return level.isInWorldBounds(pos) && level.getBlockState(pos).canBeReplaced();
    }

    /** The player running the command when they are in creative mode, else null after telling them why. */
    private static ServerPlayer creativePlayer(CommandSourceStack source) {
        ServerPlayer player = source.getPlayer();
        if (player == null || !player.isCreative()) {
            source.sendFailure(Component.translatable("nerocoasters.gallery.creative_only"));
            return null;
        }
        return player;
    }
}
