package za.co.neroland.nerocoasters.block;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySelector;
import net.minecraft.world.entity.InsideBlockEffectApplier;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

import za.co.neroland.nerocoasters.config.NeroCoastersConfig;
import za.co.neroland.nerocoasters.ride.Ride;
import za.co.neroland.nerocoasters.server.MobRiders;
import za.co.neroland.nerocoasters.server.RidePower;
import za.co.neroland.nerocoasters.server.Tickets;
import za.co.neroland.nerocoasters.server.TrackWork;

/**
 * A turnstile of the ride nearest to it. Its front looks to the guests: the entrance lets them in when they click it and
 * have what the ride asks for, the exit lets everybody out who comes from behind it.
 */
public class RideGateBlock extends MachineBlock {

    public static final BooleanProperty OPEN = BlockStateProperties.OPEN;

    /** How long it stays open, and how soon it tries again while somebody stands in it. */
    private static final int STAYS_OPEN = 60;
    private static final int CLOSE_AGAIN = 10;
    private static final int LOOK_EVERY = 4;
    private static final VoxelShape ACROSS_X = Block.box(0, 0, 4, 16, 16, 12);
    private static final VoxelShape ACROSS_Z = Block.box(4, 0, 0, 12, 16, 16);
    /** The bars stop everybody like a fence does. */
    private static final VoxelShape BARS_X = Block.box(0, 0, 6, 16, 24, 10);
    private static final VoxelShape BARS_Z = Block.box(6, 0, 0, 10, 24, 16);

    private final boolean entrance;

    public RideGateBlock(BlockBehaviour.Properties properties, boolean entrance) {
        super(properties, OPEN);
        this.entrance = entrance;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        super.createBlockStateDefinition(builder);
        builder.add(OPEN);
    }

    /** Whether guests go in here; else they only come out. */
    public boolean entrance() {
        return entrance;
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return state.getValue(FACING).getAxis() == Direction.Axis.Z ? ACROSS_X : ACROSS_Z;
    }

    @Override
    protected VoxelShape getCollisionShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return state.getValue(OPEN) ? Shapes.empty()
                : state.getValue(FACING).getAxis() == Direction.Axis.Z ? BARS_X : BARS_Z;
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player,
            BlockHitResult hit) {
        if (level instanceof ServerLevel server && player instanceof ServerPlayer guest && !state.getValue(OPEN)
                && admits(state, server, pos, guest)) {
            open(state, server, pos);
        }
        return InteractionResult.SUCCESS;
    }

    /** Whether the gate opens for {@code guest}, who is told why not. Whoever is inside always gets out. */
    private boolean admits(BlockState state, ServerLevel level, BlockPos pos, ServerPlayer guest) {
        if (behind(state, pos, guest)) {
            return true;
        }
        Ride ride = RidePower.rideNear(level, pos, RidePower.PARK_REACH);
        if (ride == null || TrackWork.mayRun(guest, ride)) {
            return true;
        }
        if (!entrance || !ride.open()) {
            Tickets.say(guest, entrance ? "closed" : "exit_only");
            return false;
        }
        return Tickets.admit(guest, ride);
    }

    private static void open(BlockState state, ServerLevel level, BlockPos pos) {
        level.setBlock(pos, state.setValue(OPEN, true), Block.UPDATE_ALL);
        level.scheduleTick(pos, state.getBlock(), STAYS_OPEN);
    }

    /** Whether {@code entity} is on the ride's side of the bars. */
    private static boolean behind(BlockState state, BlockPos pos, Entity entity) {
        Direction out = state.getValue(FACING);
        return (entity.getX() - pos.getX() - 0.5) * out.getStepX()
                + (entity.getZ() - pos.getZ() - 0.5) * out.getStepZ() < 0;
    }

    /** The exit opens by itself for whoever comes from the ride, and the entrance for mobs that want to ride. */
    @Override
    protected void entityInside(BlockState state, Level level, BlockPos pos, Entity entity,
            InsideBlockEffectApplier effects, boolean isPrecise) {
        if (!(level instanceof ServerLevel server) || state.getValue(OPEN) || server.getGameTime() % LOOK_EVERY != 0) {
            return;
        }
        boolean mob = entity instanceof Mob;
        if (behind(state, pos, entity) ? !entrance && (mob || entity instanceof Player)
                : entrance && mob && MobRiders.is(entity, MobRiders.GUESTS) && welcome(server, pos)) {
            open(state, server, pos);
        }
    }

    private static boolean welcome(ServerLevel level, BlockPos pos) {
        Ride ride = RidePower.rideNear(level, pos, RidePower.PARK_REACH);
        return ride != null && ride.open() && ride.park().mobs() && NeroCoastersConfig.mobRiders();
    }

    @Override
    protected void tick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        if (!state.getValue(OPEN)) {
            return;
        }
        if (level.getEntities((Entity) null, new AABB(pos), EntitySelector.NO_SPECTATORS).isEmpty()) {
            level.setBlock(pos, state.setValue(OPEN, false), Block.UPDATE_ALL);
        } else {
            level.scheduleTick(pos, this, CLOSE_AGAIN);
        }
    }
}
