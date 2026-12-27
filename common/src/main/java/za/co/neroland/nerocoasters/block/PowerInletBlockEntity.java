package za.co.neroland.nerocoasters.block;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

import za.co.neroland.nerolandcore.energy.EnergyBuffer;
import za.co.neroland.nerolandcore.energy.NeroEnergyStorage;

import za.co.neroland.nerocoasters.registry.ModBlockEntities;
import za.co.neroland.nerocoasters.server.RidePower;

/**
 * A Power Inlet's energy. Any energy source fills it through Core's energy lookup; only the ride it feeds takes energy
 * out. {@link RidePower} knows it while its chunk is loaded, and telling it so touches nothing in the world.
 */
public class PowerInletBlockEntity extends BlockEntity implements PoweredMachine, RidePower.Inlet {

    public static final int CAPACITY = 40_000;
    private static final int MOST_IN = 1_000;
    private static final int LAMP_EVERY = 10;

    private final EnergyBuffer energy = new EnergyBuffer(CAPACITY, MOST_IN, 0, this::energyChanged);

    public PowerInletBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.POWER_INLET.get(), pos, state);
    }

    @Override
    public NeroEnergyStorage energy() {
        return energy;
    }

    @Override
    public BlockPos inletPos() {
        return worldPosition;
    }

    @Override
    public int stored() {
        return energy.getRaw();
    }

    @Override
    public int take(int amount) {
        int taken = Math.max(0, Math.min(amount, stored()));
        energy.consume(taken);
        return taken;
    }

    private void energyChanged() {
        if (level != null) {
            level.blockEntityChanged(worldPosition);
        }
    }

    /** Lights the block while there is energy in it. */
    void lamp() {
        if (level == null || (level.getGameTime() + worldPosition.asLong()) % LAMP_EVERY != 0) {
            return;
        }
        BlockState state = getBlockState();
        boolean lit = stored() > 0;
        if (state.getValue(PowerInletBlock.LIT) != lit) {
            level.setBlock(worldPosition, state.setValue(PowerInletBlock.LIT, lit), Block.UPDATE_ALL);
        }
    }

    @Override
    public void setLevel(Level level) {
        super.setLevel(level);
        if (level instanceof ServerLevel server) {
            RidePower.add(server, this);
        }
    }

    @Override
    public void setRemoved() {
        super.setRemoved();
        if (level instanceof ServerLevel server) {
            RidePower.remove(server, this);
        }
    }

    @Override
    public void clearRemoved() {
        super.clearRemoved();
        if (level instanceof ServerLevel server) {
            RidePower.add(server, this);
        }
    }

    //? if >=1.21.6 {
    @Override
    protected void loadAdditional(ValueInput input) {
        super.loadAdditional(input);
        energy.setRaw(input.getIntOr("energy", 0));
    }

    @Override
    protected void saveAdditional(ValueOutput output) {
        super.saveAdditional(output);
        output.putInt("energy", stored());
    }
    //?} else {
    /*// Before 1.21.6 a block entity saves to a tag with the registries.
    @Override
    protected void loadAdditional(net.minecraft.nbt.CompoundTag tag, net.minecraft.core.HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        energy.setRaw(PoweredMachine.number(tag, "energy"));
    }

    @Override
    protected void saveAdditional(net.minecraft.nbt.CompoundTag tag, net.minecraft.core.HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        tag.putInt("energy", stored());
    }
    *///?}
}
