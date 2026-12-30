package net.reiga7953.crossforge2.runtime.platform;

import net.minecraftforge.common.capabilities.Capability;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.energy.IEnergyStorage;
import net.minecraftforge.fluids.capability.IFluidHandler;
import net.minecraftforge.items.IItemHandler;

/** Forge が用意した、出し入れの口の種類。 */
final class Ports {
    static final Capability<IItemHandler> ITEMS = ForgeCapabilities.ITEM_HANDLER;
    static final Capability<IEnergyStorage> ENERGY = ForgeCapabilities.ENERGY;
    static final Capability<IFluidHandler> FLUIDS = ForgeCapabilities.FLUID_HANDLER;

    private Ports() {
    }
}
