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
import za.co.neroland.nerocoasters.command.FamilyRow;
import za.co.neroland.nerocoasters.command.FlatRow;
import za.co.neroland.nerocoasters.command.MovingRow;
import za.co.neroland.nerocoasters.command.ParkCorner;
import za.co.neroland.nerocoasters.flat.Flat;
import za.co.neroland.nerocoasters.registry.ModBlocks;
import za.co.neroland.nerocoasters.registry.ModItems;
import za.co.neroland.nerocoasters.ride.Family;
import za.co.neroland.nerocoasters.ride.Livery;
import za.co.neroland.nerocoasters.ride.Ride;
import za.co.neroland.nerocoasters.server.TrackWork;
import za.co.neroland.nerocoasters.track.TrackNode;

// NeroCoasters' exhibit in a Neroland Core Nero Mods Demo world: a small ride of every family north of the path, and
// south of it a coaster with a loop, its station and machines, a small park, barrels of parts, a Sky Wheel, a Carousel, and
// three rides with moving track. They are show rides, so they have no owner and nothing about a visitor is stored.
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
        for (Family family : Family.values()) {
            TrackWork.buildShow(ctx.level(), DemoLayout.family(family, o.getX(), o.getY(), o.getZ()), FamilyRow.CARS,
                    Livery.of(family));
            BlockPos name = ctx.at(family.ordinal() * FamilyRow.LANE + 5, 2, FamilyRow.LONG + 3);
            ctx.guide(name, List.of(Component.translatable("demo.nerocoasters." + family.id() + ".title"),
                    Component.translatable("demo.nerocoasters." + family.id() + ".try")));
        }
        moving(ctx);
        flats(ctx);
        station(ctx);
        TrackWork.showDesigner(ctx.level(), ride, at(ctx, 23, 1, 28), Direction.NORTH);
        sign(ctx, "designer", 23, 5, 28);
        // A row further out than in the gallery: the machines here stand at the edge of the platform.
        park(ctx, Ride.at(ride.nodes().get(0)).north());
        workshop(ctx);
        sign(ctx, "loop", 52, 5, 14);
    }

    // The rides with moving track, and a desk to store a train with.
    private static void moving(DemoBuildContext ctx) {
        BlockPos o = ctx.origin();
        for (MovingRow row : MovingRow.values()) {
            List<TrackNode> nodes = DemoLayout.moving(row, o.getX(), o.getY(), o.getZ());
            TrackWork.buildShow(ctx.level(), nodes, row.cars(), Livery.of(row.family()), row.trains());
            ctx.guide(Ride.at(nodes.get(0)).offset(row == MovingRow.YARD ? -3 : 3, 3, row == MovingRow.YARD ? -4 : -2),
                    List.of(Component.translatable("demo.nerocoasters." + row.id() + ".title"),
                            Component.translatable("demo.nerocoasters." + row.id() + ".try")));
        }
        ctx.set(MovingRow.desk(o.getX(), o.getY() + 1, o.getZ() + DemoLayout.MOVING_Z),
                ModBlocks.CONTROL_DESK.get().defaultBlockState().setValue(MachineBlock.FACING, Direction.WEST));
    }

    // The rides without a track, each with a desk and a sign of its own.
    private static void flats(DemoBuildContext ctx) {
        BlockPos o = ctx.origin();
        for (Flat flat : DemoLayout.flats(o.getX(), o.getY(), o.getZ())) {
            FlatRow.build(ctx.level(), flat, ctx::set);
            ctx.guide(Ride.pos(flat.base()).offset(3, 2, -2), stop(flat.kind().id()));
        }
    }

    // The platform beside the station, and the machines that run a ride on it.
    private static void station(DemoBuildContext ctx) {
        for (int x = 14; x <= 32; x++) {
            for (int z = 27; z <= 30; z++) {
                boolean edge = z == 30;
                ctx.set(at(ctx, x, 0, z), edge ? Blocks.CONCRETE.yellow().defaultBlockState()
                        : Blocks.POLISHED_DEEPSLATE.defaultBlockState());
            }
        }
        machine(ctx, ModBlocks.CONTROL_DESK.get(), 20);
        machine(ctx, ModBlocks.POWER_INLET.get(), 26);
        machine(ctx, ModBlocks.RIDE_GENERATOR.get(), 27);
        fill(ctx, at(ctx, 27, 1, 28), new ItemStack(Items.COAL, 64));
        sign(ctx, "station", 16, 4, 29);
        sign(ctx, "desk", 20, 4, 28);
        sign(ctx, "power", 26, 4, 28);
    }

    // The queue and the gates along the platform, and the sensor with its show past the station.
    private static void park(DemoBuildContext ctx, BlockPos base) {
        ParkCorner.build(ctx.level(), base, ctx::set);
        ctx.guide(base.offset(4, 3, -8), stop("gates"));
        ctx.guide(base.offset(12, 3, -7), stop("photos"));
        ctx.guide(base.offset(24, 4, -6), stop("effects"));
        BlockPos barrel = at(ctx, 35, 1, 21);
        ctx.set(barrel, Blocks.BARREL.defaultBlockState());
        fill(ctx, barrel, new ItemStack(ModBlocks.ENTRANCE_GATE.get()), new ItemStack(ModBlocks.EXIT_GATE.get()),
                new ItemStack(ModBlocks.QUEUE_FENCE.get(), 64), new ItemStack(ModBlocks.RIDE_SIGN.get()),
                new ItemStack(ModBlocks.TRACK_SENSOR.get(), 4), new ItemStack(ModBlocks.RIDE_CAMERA.get(), 2),
                new ItemStack(ModBlocks.PHOTO_BOOTH.get()), new ItemStack(ModBlocks.FOG_JET.get(), 8),
                new ItemStack(ModBlocks.FLAME_JET.get(), 8), new ItemStack(ModBlocks.CONFETTI_CANNON.get(), 4),
                new ItemStack(ModBlocks.SHOW_LIGHT.get(), 8), new ItemStack(ModBlocks.RIDE_SPEAKER.get(), 2),
                new ItemStack(ModItems.RIDE_BLUEPRINT.get(), 4), new ItemStack(Items.REDSTONE, 64),
                new ItemStack(Items.DYE.cyan()), new ItemStack(Items.DYE.magenta()), new ItemStack(Items.LEAD, 4));
    }

    // What a visitor needs to build a ride of their own in the middle of the plot.
    private static void workshop(DemoBuildContext ctx) {
        BlockPos chest = at(ctx, 34, 1, 21);
        ctx.set(chest, Blocks.BARREL.defaultBlockState());
        fill(ctx, chest, new ItemStack(ModItems.TRACK_WRENCH.get()), new ItemStack(ModBlocks.TRACK_NODE.get(), 64),
                new ItemStack(ModItems.STEEL_TRACK.get(), 64), new ItemStack(ModItems.STEEL_TRACK.get(), 64),
                new ItemStack(ModItems.STEEL_TRACK.get(), 64), new ItemStack(ModItems.STEEL_CAR.get(), 8),
                new ItemStack(ModItems.STEEL_SUPPORT.get(), 64), new ItemStack(ModItems.TIMBER_TRACK.get(), 64),
                new ItemStack(ModItems.TIMBER_TRACK.get(), 64), new ItemStack(ModItems.TIMBER_SUPPORT.get(), 64),
                new ItemStack(ModItems.carOf(Family.MINE_TRAIN), 4), new ItemStack(ModItems.carOf(Family.TIMBER), 4),
                new ItemStack(ModItems.carOf(Family.SPINNER), 4), new ItemStack(ModItems.ALLOY_TRACK.get(), 64),
                new ItemStack(ModItems.carOf(Family.INVERTED), 4), new ItemStack(ModItems.carOf(Family.WING), 4),
                new ItemStack(ModItems.carOf(Family.SINGLE_RAIL), 4), new ItemStack(ModItems.STARSTEEL_TRACK.get(), 64),
                new ItemStack(ModItems.carOf(Family.MAG), 4),
                new ItemStack(ModItems.RIDE_DESIGNER.get()), new ItemStack(ModItems.BUILDER_CART.get()),
                new ItemStack(ModBlocks.CONTROL_DESK.get()), new ItemStack(ModBlocks.POWER_INLET.get()),
                new ItemStack(ModBlocks.RIDE_GENERATOR.get()), new ItemStack(Items.COAL, 64));
        sign(ctx, "workshop", 34, 4, 21);
    }

    private static void machine(DemoBuildContext ctx, Block block, int x) {
        ctx.set(at(ctx, x, 1, 28), block.defaultBlockState().setValue(MachineBlock.FACING, Direction.NORTH));
    }

    private static void fill(DemoBuildContext ctx, BlockPos pos, ItemStack... items) {
        if (ctx.level().getBlockEntity(pos) instanceof Container container) {
            for (int i = 0; i < items.length; i++) {
                container.setItem(i, items[i]);
            }
        }
    }

    /** A place in the big ride's part of the plot. */
    private static BlockPos at(DemoBuildContext ctx, int x, int y, int z) {
        return ctx.at(x, y, z + DemoLayout.RIDE_Z);
    }

    private static void sign(DemoBuildContext ctx, String stop, int x, int y, int z) {
        ctx.guide(at(ctx, x, y, z), stop(stop));
    }

    private static List<Component> stop(String stop) {
        return List.of(Component.translatable("demo.nerocoasters." + stop + ".title"),
                Component.translatable("demo.nerocoasters." + stop + ".try"));
    }
}
//?}
