package za.co.neroland.nerocoasters.forge;

import net.minecraft.core.Direction;
import net.minecraft.resources.Identifier;
import net.minecraftforge.common.capabilities.Capability;
import net.minecraftforge.common.capabilities.ICapabilityProvider;
import net.minecraftforge.common.util.LazyOptional;
import net.minecraftforge.event.AttachCapabilitiesEvent;
//? if <1.21.6 {
/*import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraftforge.common.MinecraftForge;
*///?}

import org.jetbrains.annotations.Nullable;

import za.co.neroland.nerolandcore.energy.NeroEnergyStorage;
import za.co.neroland.nerolandcore.platform.ForgeEnergyLookup;
import za.co.neroland.nerocoasters.NeroCoastersCommon;
import za.co.neroland.nerocoasters.block.PoweredMachine;

/**
 * The Power Inlet's and the Ride Generator's energy on Core's shared energy capability, so any Nero machine, and
 * through Core any Forge Energy source, works with them.
 */
public final class ForgeCoasterCapabilities {

    private static final Identifier ENERGY = Identifier.fromNamespaceAndPath(NeroCoastersCommon.MOD_ID, "energy");

    private ForgeCoasterCapabilities() {
    }

    public static void register() {
        //? if >=1.21.6 {
        AttachCapabilitiesEvent.BlockEntities.BUS.addListener(ForgeCoasterCapabilities::onAttachBlockEntity);
        //?} else {
        /*MinecraftForge.EVENT_BUS.addGenericListener(BlockEntity.class, ForgeCoasterCapabilities::onAttachBlockEntity);
        *///?}
    }

    //? if >=1.21.6 {
    private static void onAttachBlockEntity(AttachCapabilitiesEvent.BlockEntities event) {
    //?} else {
    /*private static void onAttachBlockEntity(AttachCapabilitiesEvent<BlockEntity> event) {
    *///?}
        if (!(event.getObject() instanceof PoweredMachine machine)) {
            return;
        }
        EnergyProvider provider = new EnergyProvider(machine);
        event.addCapability(ENERGY, provider);
        event.addListener(provider::invalidate);
    }

    private static final class EnergyProvider implements ICapabilityProvider {

        private final LazyOptional<NeroEnergyStorage> energy;

        EnergyProvider(PoweredMachine machine) {
            this.energy = LazyOptional.of(machine::energy);
        }

        @Override
        public <T> LazyOptional<T> getCapability(Capability<T> cap, @Nullable Direction side) {
            return cap == ForgeEnergyLookup.ENERGY ? energy.cast() : LazyOptional.empty();
        }

        void invalidate() {
            energy.invalidate();
        }
    }
}
