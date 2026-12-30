package net.reiga7953.crossforge2.runtime.platform;

import net.minecraftforge.common.capabilities.Capability;
import net.minecraftforge.energy.CapabilityEnergy;
import net.minecraftforge.energy.IEnergyStorage;
import net.minecraftforge.fluids.capability.CapabilityFluidHandler;
import net.minecraftforge.fluids.capability.IFluidHandler;
import net.minecraftforge.items.CapabilityItemHandler;
import net.minecraftforge.items.IItemHandler;

/** Forge が用意した、出し入れの口の種類。 */
final class Ports {
    static final Capability<IItemHandler> ITEMS = CapabilityItemHandler.ITEM_HANDLER_CAPABILITY;
    static final Capability<IEnergyStorage> ENERGY = CapabilityEnergy.ENERGY;
    static final Capability<IFluidHandler> FLUIDS = CapabilityFluidHandler.FLUID_HANDLER_CAPABILITY;

    private Ports() {
    }
}
