package net.reiga7953.crossforge2.runtime.platform;

import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.capabilities.RegisterCapabilitiesEvent;

/** CrossForge のブロックの口を、ほかの MOD から使えるようにする。 */
final class BlockCapabilities {
    private BlockCapabilities() {
    }

    static void register(RegisterCapabilitiesEvent event, BlockEntityKind kind) {
        event.registerBlockEntity(Capabilities.Item.BLOCK, kind.type, (be, side) -> be.core.itemPort(side == null ? null : NativeValues.direction(side))
                .map(port -> new PlatformItemHandler(port, be.journal)).orElse(null));
        event.registerBlockEntity(Capabilities.Energy.BLOCK, kind.type, (be, side) -> be.core.energyPort(side == null ? null : NativeValues.direction(side))
                .map(port -> new PlatformEnergyHandler(port, be.journal)).orElse(null));
        event.registerBlockEntity(Capabilities.Fluid.BLOCK, kind.type, (be, side) -> be.core.fluidPort(side == null ? null : NativeValues.direction(side))
                .map(port -> new PlatformFluidHandler(port, be.journal)).orElse(null));
    }
}
