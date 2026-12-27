package za.co.neroland.nerocoasters.server;

import java.util.LinkedHashMap;
import java.util.Map;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.Fluids;

import org.jetbrains.annotations.Nullable;

import za.co.neroland.nerocoasters.block.SupportBlock;
import za.co.neroland.nerocoasters.block.TrackNodeBlock;
import za.co.neroland.nerocoasters.block.TrackPieceBlock;
import za.co.neroland.nerocoasters.registry.ModBlocks;
import za.co.neroland.nerocoasters.registry.ModItems;
import za.co.neroland.nerocoasters.ride.Material;
import za.co.neroland.nerocoasters.ride.Ride;
import za.co.neroland.nerocoasters.ride.RideStore;
import za.co.neroland.nerocoasters.track.TrackNode;

/** The three kinds of block a ride is built of. One item makes one block. */
public enum RideBlock {

    NODE, TRACK, SUPPORT;

    /** Set while this class changes blocks itself, so what goes then does not count as broken. */
    private static boolean own;

    /** Whether the block that is going now is taken up or replaced on purpose. */
    static boolean own() {
        return own;
    }

    private static void set(ServerLevel level, BlockPos pos, BlockState state) {
        boolean before = own;
        own = true;
        try {
            level.setBlock(pos, state, Block.UPDATE_ALL);
        } finally {
            own = before;
        }
    }

    /** What the ride has at {@code pos}, standing or not; null when the block is not the ride's. */
    static @Nullable RideBlock of(RideStore store, Ride ride, BlockPos pos) {
        if (!store.belongs(ride, pos)) {
            return null;
        }
        return store.supports(ride).contains(pos) ? SUPPORT : store.pieces(ride).contains(pos) ? TRACK : NODE;
    }

    /** What of a ride of {@code material} is made of {@code stack}; null for any other item. */
    static @Nullable RideBlock of(ItemStack stack, Material material) {
        for (RideBlock kind : values()) {
            if (stack.is(kind.item(material))) {
                return kind;
            }
        }
        return null;
    }

    /** Whether any ride is built of {@code stack}. */
    public static boolean isPart(ItemStack stack) {
        for (Material material : Material.values()) {
            if (of(stack, material) != null) {
                return true;
            }
        }
        return false;
    }

    Item item(Material material) {
        return switch (this) {
            case NODE -> ModItems.TRACK_NODE.get();
            case TRACK -> ModItems.trackOf(material);
            case SUPPORT -> ModItems.supportOf(material);
        };
    }

    boolean is(BlockState state, Material material) {
        return state.is(switch (this) {
            case NODE -> ModBlocks.TRACK_NODE.get();
            case TRACK -> ModBlocks.TRACK_PIECE.get();
            case SUPPORT -> ModBlocks.support(material).get();
        });
    }

    /** Whether the block can go to {@code pos}, or is there already. The area must be loaded. */
    boolean fits(ServerLevel level, BlockPos pos, Material material) {
        BlockState state = level.getBlockState(pos);
        return is(state, material) || state.canBeReplaced() && !state.hasBlockEntity();
    }

    /** Puts the block down as part of a ride. Water that was there stays in it. */
    void put(ServerLevel level, BlockPos pos, Material material) {
        BlockState state = switch (this) {
            case NODE -> ModBlocks.TRACK_NODE.get().defaultBlockState().setValue(TrackNodeBlock.LINKED, true)
                    .setValue(TrackNodeBlock.WATERLOGGED, level.getFluidState(pos).isSourceOfType(Fluids.WATER));
            case TRACK -> TrackPieceBlock.at(level, pos);
            case SUPPORT -> ((SupportBlock) ModBlocks.support(material).get()).at(level, pos);
        };
        set(level, pos, state);
    }

    /** Takes the block up without a drop, and leaves its water. Whether it stood there. */
    boolean takeUp(ServerLevel level, BlockPos pos, Material material) {
        if (!is(level.getBlockState(pos), material)) {
            return false;
        }
        set(level, pos, level.getFluidState(pos).createLegacyBlock());
        return true;
    }

    /** Every block {@code ride} is made of. */
    static Map<BlockPos, RideBlock> all(RideStore store, Ride ride) {
        Map<BlockPos, RideBlock> out = new LinkedHashMap<>();
        for (TrackNode node : ride.nodes()) {
            out.put(Ride.at(node), NODE);
        }
        store.pieces(ride).forEach(pos -> out.putIfAbsent(pos, TRACK));
        store.supports(ride).forEach(pos -> out.putIfAbsent(pos, SUPPORT));
        return out;
    }
}
