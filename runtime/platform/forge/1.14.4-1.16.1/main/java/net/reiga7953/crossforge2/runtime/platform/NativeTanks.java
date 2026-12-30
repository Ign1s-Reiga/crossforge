package net.reiga7953.crossforge2.runtime.platform;

import net.minecraft.fluid.Fluid;
import net.minecraft.util.Direction;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import net.minecraftforge.common.capabilities.Capability;
import net.minecraftforge.event.RegistryEvent;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fluids.capability.CapabilityFluidHandler;
import net.reiga7953.crossforge2.spi.TankPort;

import java.util.Optional;

/** ほかの MOD との液体の口。Forge の液体の Capability を使う。 */
final class NativeTanks {
    private NativeTanks() {
    }

    /** ほかの MOD の管とタンクにつなぐための登録。CrossForge のタンクどうしは ID だけで運ぶ。 */
    static void listen(IEventBus modBus, Registration registration) {
        modBus.addGenericListener(Fluid.class, (RegistryEvent.Register<Fluid> event) -> registration.fluids.forEach(
                (id, def) -> Registration.register(event.getRegistry(), id, new StoredFluid(0xFF000000 | def.color()))));
    }

    static boolean matches(Capability<?> capability) {
        return capability == CapabilityFluidHandler.FLUID_HANDLER_CAPABILITY;
    }

    static Object expose(TankPort port) {
        return new PlatformFluidHandler(port);
    }

    static Optional<TankPort> find(World level, BlockPos pos, Direction side) {
        return NeighborFluidPort.find(level, pos, side);
    }
}
