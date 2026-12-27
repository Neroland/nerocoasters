package za.co.neroland.nerocoasters.demo;

//? if >=26.3 {
import java.util.List;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.Container;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;

import za.co.neroland.nerolandcore.demo.DemoBuildContext;
import za.co.neroland.nerolandcore.demo.DemoFootprint;
import za.co.neroland.nerolandcore.demo.DemoModule;
import za.co.neroland.nerolandcore.demo.DemoRegistry;

import za.co.neroland.nerocoasters.NeroCoastersCommon;
import za.co.neroland.nerocoasters.block.MachineBlock;
import za.co.neroland.nerocoasters.registry.ModBlocks;
import za.co.neroland.nerocoasters.registry.ModItems;
import za.co.neroland.nerocoasters.ride.Ride;
import za.co.neroland.nerocoasters.server.TrackWork;

// NeroCoasters' exhibit in a Neroland Core Nero Mods Demo world: a coaster with a loop that runs round the plot and
// over the path, its station and machines, and a chest of parts. It is a show ride, so it has no owner and nothing about
// a visitor is stored.
public final class NeroCoastersDemoModule implements DemoModule {

    private static final DemoFootprint FOOTPRINT = DemoFootprint.of(DemoLayout.SIZE_X, DemoLayout.SIZE_Z);

    public static void register() {
        try {
            DemoRegistry.register(new NeroCoastersDemoModule());
        } catch (RuntimeException | LinkageError e) {
            NeroCoastersCommon.LOGGER.warn("[NeroCoasters] demo module not registered: {}", e.getClass().getSimpleName());
        }
    }

    @Override
    public String modId() {
        return NeroCoastersCommon.MOD_ID;
    }

    @Override
    public Component displayName() {
        return Component.translatable("demo.nerocoasters.name");
    }

    @Override
    public Identifier icon() {
        return Identifier.fromNamespaceAndPath(NeroCoastersCommon.MOD_ID, "textures/item/steel_car.png");
    }

    @Override
    public DemoFootprint footprint() {
        return FOOTPRINT;
    }

    @Override
    public List<Component> guide() {
        return List.of(Component.translatable("demo.nerocoasters.guide.1"),
                Component.translatable("demo.nerocoasters.guide.2"),
                Component.translatable("demo.nerocoasters.guide.3"));
    }

    @Override
    public void build(DemoBuildContext ctx) {
        BlockPos o = ctx.origin();
        Ride ride = TrackWork.buildShow(ctx.level(), DemoLayout.ride(o.getX(), o.getY(), o.getZ()), DemoLayout.CARS);
        station(ctx);
        TrackWork.showDesigner(ctx.level(), ride, ctx.at(23, 1, 28), Direction.NORTH);
        sign(ctx, "designer", 23, 4, 28);
        workshop(ctx);
        sign(ctx, "loop", 52, 5, 14);
    }

    // The platform beside the station, and the machines that run a ride on it.
    private static void station(DemoBuildContext ctx) {
        for (int x = 14; x <= 32; x++) {
            for (int z = 27; z <= 30; z++) {
                boolean edge = z == 30;
                ctx.set(ctx.at(x, 0, z), edge ? Blocks.CONCRETE.yellow().defaultBlockState()
                        : Blocks.POLISHED_DEEPSLATE.defaultBlockState());
            }
        }
        machine(ctx, ModBlocks.CONTROL_DESK.get(), 20);
        machine(ctx, ModBlocks.POWER_INLET.get(), 26);
        machine(ctx, ModBlocks.RIDE_GENERATOR.get(), 27);
        fill(ctx, ctx.at(27, 1, 28), new ItemStack(Items.COAL, 64));
        sign(ctx, "station", 16, 4, 29);
        sign(ctx, "desk", 20, 4, 28);
        sign(ctx, "power", 26, 4, 28);
    }

    // What a visitor needs to build a ride of their own in the middle of the plot.
    private static void workshop(DemoBuildContext ctx) {
        BlockPos chest = ctx.at(34, 1, 21);
        ctx.set(chest, Blocks.BARREL.defaultBlockState());
        fill(ctx, chest, new ItemStack(ModItems.TRACK_WRENCH.get()), new ItemStack(ModBlocks.TRACK_NODE.get(), 64),
                new ItemStack(ModItems.STEEL_TRACK.get(), 64), new ItemStack(ModItems.STEEL_TRACK.get(), 64),
                new ItemStack(ModItems.STEEL_TRACK.get(), 64), new ItemStack(ModItems.STEEL_CAR.get(), 8),
                new ItemStack(ModItems.STEEL_SUPPORT.get(), 64), new ItemStack(ModItems.RIDE_DESIGNER.get()),
                new ItemStack(ModItems.BUILDER_CART.get()), new ItemStack(ModBlocks.CONTROL_DESK.get()), new ItemStack(ModBlocks.POWER_INLET.get()),
                new ItemStack(ModBlocks.RIDE_GENERATOR.get()), new ItemStack(Items.COAL, 64));
        sign(ctx, "workshop", 34, 4, 21);
    }

    private static void machine(DemoBuildContext ctx, Block block, int x) {
        ctx.set(ctx.at(x, 1, 28), block.defaultBlockState().setValue(MachineBlock.FACING, Direction.NORTH));
    }

    private static void fill(DemoBuildContext ctx, BlockPos pos, ItemStack... items) {
        if (ctx.level().getBlockEntity(pos) instanceof Container container) {
            for (int i = 0; i < items.length; i++) {
                container.setItem(i, items[i]);
            }
        }
    }

    private static void sign(DemoBuildContext ctx, String stop, int x, int y, int z) {
        ctx.guide(ctx.at(x, y, z), List.of(Component.translatable("demo.nerocoasters." + stop + ".title"),
                Component.translatable("demo.nerocoasters." + stop + ".try")));
    }
}
//?}
