package net.reiga7953.crossforge2.tck.platform;

import net.minecraftforge.common.capabilities.Capability;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.energy.IEnergyStorage;
import net.minecraftforge.fluids.capability.IFluidHandler;
import net.minecraftforge.items.IItemHandler;

/** ほかの MOD と同じく、Forge が用意した口の種類を使う。 */
final class TckCapabilities {
    static final Capability<IItemHandler> ITEMS = ForgeCapabilities.ITEM_HANDLER;
    static final Capability<IEnergyStorage> ENERGY = ForgeCapabilities.ENERGY;
    static final Capability<IFluidHandler> FLUIDS = ForgeCapabilities.FLUID_HANDLER;

    private TckCapabilities() {
    }
}
