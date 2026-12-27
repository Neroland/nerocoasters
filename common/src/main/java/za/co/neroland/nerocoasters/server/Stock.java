package za.co.neroland.nerocoasters.server;

import java.util.ArrayList;
import java.util.Collections;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Set;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.Container;
import net.minecraft.world.WorldlyContainer;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.HopperBlockEntity;

import org.jetbrains.annotations.Nullable;

import za.co.neroland.nerocoasters.block.RideDesignerBlockEntity;
import za.co.neroland.nerocoasters.ride.Material;

/** The parts a Builder Cart can use: what is in its ride's designer and in the containers that touch it. */
final class Stock {

    /** A container and the side the designer touches it on; no side for the designer itself. */
    private record Shelf(Container container, @Nullable Direction side) {

        int[] slots() {
            if (side != null && container instanceof WorldlyContainer sided) {
                return sided.getSlotsForFace(side);
            }
            return java.util.stream.IntStream.range(0, container.getContainerSize()).toArray();
        }

        boolean gives(int slot, ItemStack stack) {
            return side == null || !(container instanceof WorldlyContainer sided)
                    || sided.canTakeItemThroughFace(slot, stack, side);
        }
    }

    private Stock() {
    }

    private static List<Shelf> shelves(ServerLevel level, @Nullable BlockPos designer) {
        List<Shelf> out = new ArrayList<>();
        if (designer == null || !level.isLoaded(designer)
                || !(level.getBlockEntity(designer) instanceof RideDesignerBlockEntity own)) {
            return out;
        }
        out.add(new Shelf(own, null));
        for (Direction side : Direction.values()) {
            BlockPos beside = designer.relative(side);
            Container container = level.isLoaded(beside) && level.getBlockState(beside).hasBlockEntity()
                    ? HopperBlockEntity.getContainerAt(level, beside) : null;
            if (container != null && !(container instanceof RideDesignerBlockEntity)) {
                out.add(new Shelf(container, side.getOpposite()));
            }
        }
        return out;
    }

    /** How many of each {@link RideBlock} of a ride of {@code material} there are. */
    static int[] count(ServerLevel level, @Nullable BlockPos designer, Material material) {
        int[] out = new int[RideBlock.values().length];
        // Both halves of a double chest are the same chest.
        Set<ItemStack> seen = Collections.newSetFromMap(new IdentityHashMap<>());
        for (Shelf shelf : shelves(level, designer)) {
            for (int slot : shelf.slots()) {
                ItemStack stack = shelf.container.getItem(slot);
                RideBlock kind = stack.isEmpty() ? null : RideBlock.of(stack, material);
                if (kind != null && shelf.gives(slot, stack) && seen.add(stack)) {
                    out[kind.ordinal()] += stack.getCount();
                }
            }
        }
        return out;
    }

    /** Takes one part. False when there is none. */
    static boolean take(ServerLevel level, @Nullable BlockPos designer, RideBlock kind, Material material) {
        for (Shelf shelf : shelves(level, designer)) {
            for (int slot : shelf.slots()) {
                ItemStack stack = shelf.container.getItem(slot);
                if (stack.is(kind.item(material)) && shelf.gives(slot, stack)) {
                    shelf.container.removeItem(slot, 1);
                    shelf.container.setChanged();
                    return true;
                }
            }
        }
        return false;
    }

    /** Puts parts back into the designer; what does not fit drops on top of it. */
    static void give(ServerLevel level, BlockPos designer, Item part, int count) {
        int left = count;
        int most = new ItemStack(part).getMaxStackSize();
        if (level.isLoaded(designer) && level.getBlockEntity(designer) instanceof RideDesignerBlockEntity own) {
            for (int pass = 0; pass < 2; pass++) {
                for (int slot = 0; slot < own.getContainerSize() && left > 0; slot++) {
                    ItemStack stack = own.getItem(slot);
                    if (pass == 0 ? stack.is(part) : stack.isEmpty()) {
                        int put = Math.min(left, (stack.isEmpty() ? most : stack.getMaxStackSize()) - stack.getCount());
                        if (put > 0) {
                            if (stack.isEmpty()) {
                                own.setItem(slot, new ItemStack(part, put));
                            } else {
                                // The stack stays what it is, its name included.
                                stack.grow(put);
                                own.setChanged();
                            }
                            left -= put;
                        }
                    }
                }
            }
        }
        for (; left > 0; left -= most) {
            Block.popResource(level, designer.above(), new ItemStack(part, Math.min(most, left)));
        }
    }
}
