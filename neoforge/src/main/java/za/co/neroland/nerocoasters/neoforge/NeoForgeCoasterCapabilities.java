package za.co.neroland.nerocoasters.neoforge;

//? if >=1.20.3 {
import net.minecraft.core.Direction;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.capabilities.RegisterCapabilitiesEvent;

import za.co.neroland.nerolandcore.platform.NeoForgeEnergyLookup;
import za.co.neroland.nerocoasters.registry.ModBlockEntities;

/**
 * The Power Inlet's and the Ride Generator's energy on Core's shared energy capability, so any Nero machine, and
 * through Core any Forge Energy source, works with them; and the Ride Designer's slots, which only take parts in.
 */
public final class NeoForgeCoasterCapabilities {

    private NeoForgeCoasterCapabilities() {
    }

    public static void register(IEventBus modEventBus) {
        modEventBus.addListener(NeoForgeCoasterCapabilities::onRegisterCapabilities);
    }

    private static void onRegisterCapabilities(RegisterCapabilitiesEvent event) {
        event.registerBlockEntity(
                NeoForgeEnergyLookup.ENERGY,
                ModBlockEntities.POWER_INLET.get(),
                (machine, side) -> machine.energy());
        event.registerBlockEntity(
                NeoForgeEnergyLookup.ENERGY,
                ModBlockEntities.RIDE_GENERATOR.get(),
                (machine, side) -> machine.energy());
        //? if >=1.21.9 {
        event.registerBlockEntity(
                Capabilities.Item.BLOCK,
                ModBlockEntities.RIDE_DESIGNER.get(),
                (designer, side) -> new net.neoforged.neoforge.transfer.item.WorldlyContainerWrapper(
                        designer, side == null ? Direction.UP : side));
        //?} else {
        /*event.registerBlockEntity(
                Capabilities.ItemHandler.BLOCK,
                ModBlockEntities.RIDE_DESIGNER.get(),
                (designer, side) -> new net.neoforged.neoforge.items.wrapper.SidedInvWrapper(
                        designer, side == null ? Direction.UP : side));
        *///?}
    }
}
//?} else {
/*import net.minecraft.core.Direction;
import net.minecraft.resources.Identifier;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.common.capabilities.Capability;
import net.neoforged.neoforge.common.capabilities.ICapabilityProvider;
import net.neoforged.neoforge.common.util.LazyOptional;
import net.neoforged.neoforge.event.AttachCapabilitiesEvent;

import org.jetbrains.annotations.Nullable;

import za.co.neroland.nerolandcore.platform.NeoForgeEnergyLookup;
import za.co.neroland.nerocoasters.NeroCoastersCommon;
import za.co.neroland.nerocoasters.block.PoweredMachine;
import za.co.neroland.nerocoasters.block.RideDesignerBlockEntity;

// NeoForge 20.2: the Forge-style attach system (before the 20.3 capability rework). The machines answer
// Core's energy capability.
public final class NeoForgeCoasterCapabilities {

    private static final Identifier ID = Identifier.fromNamespaceAndPath(NeroCoastersCommon.MOD_ID, "energy");

    private NeoForgeCoasterCapabilities() {
    }

    public static void register(IEventBus modEventBus) {
        NeoForge.EVENT_BUS.addGenericListener(BlockEntity.class, NeoForgeCoasterCapabilities::attach);
    }

    private static void attach(AttachCapabilitiesEvent<BlockEntity> event) {
        if (event.getObject() instanceof PoweredMachine machine) {
            LazyOptional<?> energy = LazyOptional.of(machine::energy);
            event.addCapability(ID, new ICapabilityProvider() {
                @Override
                public <C> LazyOptional<C> getCapability(Capability<C> cap, @Nullable Direction side) {
                    return cap == NeoForgeEnergyLookup.ENERGY ? energy.cast() : LazyOptional.empty();
                }
            });
            event.addListener(energy::invalidate);
        } else if (event.getObject() instanceof RideDesignerBlockEntity designer) {
            LazyOptional<?> items = LazyOptional.of(() ->
                    new net.neoforged.neoforge.items.wrapper.SidedInvWrapper(designer, Direction.UP));
            event.addCapability(ID, new ICapabilityProvider() {
                @Override
                public <C> LazyOptional<C> getCapability(Capability<C> cap, @Nullable Direction side) {
                    return cap == net.neoforged.neoforge.common.capabilities.Capabilities.ITEM_HANDLER
                            ? items.cast() : LazyOptional.empty();
                }
            });
            event.addListener(items::invalidate);
        }
    }
}
*///?}
