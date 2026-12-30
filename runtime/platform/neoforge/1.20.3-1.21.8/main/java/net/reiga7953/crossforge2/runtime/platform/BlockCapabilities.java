package net.reiga7953.crossforge2.runtime.platform;

import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.capabilities.RegisterCapabilitiesEvent;

/** CrossForge のブロックの口を、ほかの MOD から使えるようにする。 */
final class BlockCapabilities {
    private BlockCapabilities() {
    }

    static void register(RegisterCapabilitiesEvent event, BlockEntityKind kind) {
        event.registerBlockEntity(Capabilities.ItemHandler.BLOCK, kind.type,
                (be, side) -> be.core.itemPort(side == null ? null : NativeValues.direction(side)).map(PlatformItemHandler::new).orElse(null));
        event.registerBlockEntity(Capabilities.EnergyStorage.BLOCK, kind.type,
                (be, side) -> be.core.energyPort(side == null ? null : NativeValues.direction(side)).map(PlatformEnergyHandler::new).orElse(null));
        event.registerBlockEntity(Capabilities.FluidHandler.BLOCK, kind.type,
                (be, side) -> be.core.fluidPort(side == null ? null : NativeValues.direction(side)).map(PlatformFluidHandler::new).orElse(null));
    }
}
