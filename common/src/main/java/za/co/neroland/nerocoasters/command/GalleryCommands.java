package za.co.neroland.nerocoasters.command;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;

import com.mojang.brigadier.context.CommandContext;

import net.minecraft.commands.CommandSourceStack;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;

import za.co.neroland.nerocoasters.block.MachineBlock;
import za.co.neroland.nerocoasters.flat.Flat;
import za.co.neroland.nerocoasters.flat.FlatKind;
import za.co.neroland.nerocoasters.registry.ModBlocks;
import za.co.neroland.nerocoasters.ride.Family;
import za.co.neroland.nerocoasters.ride.Livery;
import za.co.neroland.nerocoasters.ride.Ride;
import za.co.neroland.nerocoasters.ride.RideStore;
import za.co.neroland.nerocoasters.server.RideServer;
import za.co.neroland.nerocoasters.server.TrackWork;
import za.co.neroland.nerocoasters.track.TrackNode;

/**
 * {@code /nerocoasters gallery}, {@code gallery build} and {@code gallery clear}: a finished ride to try, a small ride of
 * every family, three with moving track, the four rides without a track and a planned one with a Builder Cart to watch,
 * for operators in creative mode. The first one has a small park beside its station. They belong to nobody, need no
 * power, and are built through free space only. There is one gallery at a time in each dimension.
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
        Map<Family, List<TrackNode>> families = new EnumMap<>(Family.class);
        for (Family family : Family.values()) {
            families.put(family, GalleryLayout.family(family, at.getX(), at.getY(), at.getZ()));
        }
        BlockPos row = GalleryLayout.moving(at.getX(), at.getY(), at.getZ());
        BlockPos flats = GalleryLayout.flats(at.getX(), at.getY(), at.getZ());
        if (!freeBeside(level, Ride.at(nodes.get(0))) || !free(level, nodes)
                || !families.values().stream().allMatch(small -> free(level, small))
                || !freeRow(level, row) || !freeFlats(level, flats)) {
            c.getSource().sendFailure(Component.translatable("nerocoasters.gallery.no_room"));
            return 0;
        }
        Ride ride = TrackWork.buildShow(level, nodes, GalleryLayout.CARS);
        BlockPos first = Ride.at(nodes.get(0));
        TrackWork.showDesigner(level, ride, GalleryLayout.designer(first), Direction.NORTH);
        families.forEach((family, small) -> TrackWork.buildShow(level, small, FamilyRow.CARS, Livery.of(family)));
        for (MovingRow moving : MovingRow.values()) {
            TrackWork.buildShow(level, moving.ride(row.getX(), row.getY(), row.getZ()), moving.cars(),
                    Livery.of(moving.family()), moving.trains());
        }
        level.setBlock(MovingRow.desk(row.getX(), row.getY(), row.getZ()), ModBlocks.CONTROL_DESK.get().defaultBlockState()
                .setValue(MachineBlock.FACING, Direction.WEST), Block.UPDATE_ALL);
        for (FlatKind kind : FlatKind.values()) {
            FlatRow.build(level, FlatRow.ride(kind, flats.getX(), flats.getY(), flats.getZ()),
                    (pos, state) -> level.setBlock(pos, state, Block.UPDATE_ALL));
        }
        for (BlockPos pos : GalleryLayout.posts(first)) {
            level.setBlock(pos, ModBlocks.STEEL_SUPPORT.get().defaultBlockState(), Block.UPDATE_ALL);
        }
        for (BlockPos pos : GalleryLayout.trestles(first)) {
            level.setBlock(pos, ModBlocks.TIMBER_SUPPORT.get().defaultBlockState(), Block.UPDATE_ALL);
        }
        List<BlockPos> spots = GalleryLayout.machines(first);
        for (int i = 0; i < spots.size(); i++) {
            // They face the player, who stands north of the station.
            level.setBlock(spots.get(i), machine(i).defaultBlockState().setValue(MachineBlock.FACING, Direction.NORTH),
                    Block.UPDATE_ALL);
        }
        ParkCorner.build(level, first.below(), (pos, state) -> level.setBlock(pos, state, Block.UPDATE_ALL));
        BlockPos table = GalleryLayout.siteDesigner(at.getX(), at.getY(), at.getZ());
        if (free(level, table)) {
            TrackWork.planShow(level, GalleryLayout.site(at.getX(), at.getY(), at.getZ()), table, Direction.SOUTH);
        }
        c.getSource().sendSuccess(() -> Component.translatable("nerocoasters.gallery.built"), false);
        return 1;
    }

    /** Sends the Builder Cart off to build the ride that is only planned. */
    static int start(CommandContext<CommandSourceStack> c) {
        ServerPlayer player = creativePlayer(c.getSource());
        if (player == null) {
            return 0;
        }
        ServerLevel level = c.getSource().getLevel();
        for (Ride ride : RideStore.get(level).rides()) {
            if (ride.show() && ride.works().plan() != null && ride.works().cart()) {
                return RideServer.runNow(level, ride).build().start(player, false) ? 1 : 0;
            }
        }
        c.getSource().sendFailure(Component.translatable("nerocoasters.gallery.nothing_to_build"));
        return 0;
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
        for (Ride ride : shows) {
            if (ride.flat() != null) {
                FlatRow.clear(level, ride.flat());
            }
            if (ride.nodes().isEmpty() || FamilyRow.holds(ride.livery().family(), ride.nodes())) {
                TrackWork.removeShow(level, ride);
                continue;
            }
            MovingRow moving = MovingRow.of(ride.nodes());
            if (moving != null) {
                if (moving == MovingRow.YARD) {
                    BlockPos row = moving.corner(ride.nodes());
                    takeAway(level, MovingRow.desk(row.getX(), row.getY(), row.getZ()), ModBlocks.CONTROL_DESK.get());
                }
                TrackWork.removeShow(level, ride);
                continue;
            }
            BlockPos first = Ride.at(ride.nodes().get(0));
            List<BlockPos> spots = GalleryLayout.machines(first);
            for (int i = 0; i < spots.size(); i++) {
                takeAway(level, spots.get(i), machine(i));
            }
            ParkCorner.clear(level, first.below());
            takeAway(level, GalleryLayout.posts(first), ModBlocks.STEEL_SUPPORT.get());
            takeAway(level, GalleryLayout.trestles(first), ModBlocks.TIMBER_SUPPORT.get());
            TrackWork.removeShow(level, ride);
        }
        return shows.size();
    }

    private static void takeAway(ServerLevel level, BlockPos pos, Block machine) {
        if (level.getBlockState(pos).is(machine)) {
            level.setBlock(pos, Blocks.AIR.defaultBlockState(), Block.UPDATE_ALL);
        }
    }

    private static void takeAway(ServerLevel level, List<BlockPos> posts, Block block) {
        for (BlockPos pos : posts) {
            if (level.getBlockState(pos).equals(block.defaultBlockState())) {
                level.setBlock(pos, Blocks.AIR.defaultBlockState(), Block.UPDATE_ALL);
            }
        }
    }

    /** The machine for each of {@link GalleryLayout#machines}. */
    private static Block machine(int index) {
        return switch (index) {
            case 0 -> ModBlocks.CONTROL_DESK.get();
            case 1 -> ModBlocks.POWER_INLET.get();
            default -> ModBlocks.RIDE_GENERATOR.get();
        };
    }

    private static boolean freeBeside(ServerLevel level, BlockPos first) {
        List<BlockPos> beside = new ArrayList<>(GalleryLayout.machines(first));
        beside.addAll(GalleryLayout.posts(first));
        beside.addAll(GalleryLayout.trestles(first));
        beside.add(GalleryLayout.designer(first));
        ParkCorner.SPOTS.forEach(spot -> beside.add(spot.at(first.below())));
        for (BlockPos pos : beside) {
            if (!free(level, pos)) {
                return false;
            }
        }
        return true;
    }

    private static boolean freeRow(ServerLevel level, BlockPos row) {
        for (MovingRow moving : MovingRow.values()) {
            if (!free(level, moving.ride(row.getX(), row.getY(), row.getZ()))) {
                return false;
            }
        }
        return free(level, MovingRow.desk(row.getX(), row.getY(), row.getZ()));
    }

    private static boolean freeFlats(ServerLevel level, BlockPos row) {
        for (FlatKind kind : FlatKind.values()) {
            Flat flat = FlatRow.ride(kind, row.getX(), row.getY(), row.getZ());
            if (!free(level, Ride.pos(flat.base())) || !free(level, FlatRow.desk(flat)) || !free(level, FlatRow.sign(flat))
                    || !flat.frame().stream().allMatch(cell -> free(level, Ride.pos(cell)))
                    || !flat.swept().stream().allMatch(cell -> free(level, Ride.pos(cell)))) {
                return false;
            }
        }
        return true;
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
