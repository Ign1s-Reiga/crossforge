package net.reiga7953.crossforge2.tck.platform;

import net.minecraftforge.common.capabilities.Capability;
import net.minecraftforge.energy.CapabilityEnergy;
import net.minecraftforge.energy.IEnergyStorage;
import net.minecraftforge.fluids.capability.CapabilityFluidHandler;
import net.minecraftforge.fluids.capability.IFluidHandler;
import net.minecraftforge.items.CapabilityItemHandler;
import net.minecraftforge.items.IItemHandler;

/** ほかの MOD と同じく、Forge が用意した口の種類を使う。 */
final class TckCapabilities {
    static final Capability<IItemHandler> ITEMS = CapabilityItemHandler.ITEM_HANDLER_CAPABILITY;
    static final Capability<IEnergyStorage> ENERGY = CapabilityEnergy.ENERGY;
    static final Capability<IFluidHandler> FLUIDS = CapabilityFluidHandler.FLUID_HANDLER_CAPABILITY;

    private TckCapabilities() {
    }
}
