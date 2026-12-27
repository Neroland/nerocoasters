package za.co.neroland.nerocoasters.block;

import za.co.neroland.nerolandcore.energy.NeroEnergyStorage;

/** A block entity whose energy each loader exposes on Neroland Core's shared energy capability, on every side. */
public interface PoweredMachine {

    NeroEnergyStorage energy();

    //? if >=1.21.5 <1.21.6 {
    /*static int number(net.minecraft.nbt.CompoundTag tag, String key) {
        return tag.getIntOr(key, 0);
    }
    *///?} else if <1.21.5 {
    /*static int number(net.minecraft.nbt.CompoundTag tag, String key) {
        return tag.getInt(key);
    }
    *///?}
}
