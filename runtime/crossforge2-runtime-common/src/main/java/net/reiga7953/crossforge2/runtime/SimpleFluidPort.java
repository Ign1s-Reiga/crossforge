package net.reiga7953.crossforge2.runtime;

import net.reiga7953.crossforge2.api.Id;
import net.reiga7953.crossforge2.api.blockentity.FluidPort;
import net.reiga7953.crossforge2.spi.TankPort;

import java.util.function.Predicate;

/** 液体の口。隣のブロックのものは、{@code port} を backend が作る。 */
class SimpleFluidPort implements FluidPort {
    final TankPort port;

    SimpleFluidPort(TankPort port) {
        this.port = port;
    }

    @Override
    public int moveTo(FluidPort target, int max, Predicate<Id> fluids) {
        TankPort to = ((SimpleFluidPort) EventScope.unwrap(target)).port;
        for (int tank = 0; tank < port.size(); tank++) {
            Id fluid = port.fluid(tank).orElse(null);
            int moved = fluid == null || !fluids.test(fluid) ? 0 : move(to, fluid, max);
            if (moved > 0) {
                return moved;
            }
        }
        return 0;
    }

    /** 順番と、相手を信用しないことは、{@link SimpleEnergyPort#moveTo} と同じ。 */
    private int move(TankPort to, Id fluid, int max) {
        int available = clamp(port.extract(TankPort.ANY, fluid, max, true), max);
        int fits = available == 0 ? 0 : clamp(to.insert(TankPort.ANY, fluid, available, true), available);
        int taken = fits == 0 ? 0 : clamp(port.extract(TankPort.ANY, fluid, fits, false), fits);
        if (taken == 0) {
            return 0;
        }
        int accepted = 0;
        try {
            accepted = clamp(to.insert(TankPort.ANY, fluid, taken, false), taken);
        } finally {
            if (accepted < taken) {
                port.insert(TankPort.ANY, fluid, taken - accepted, false);
            }
            port.committed();
            to.committed();
        }
        return accepted;
    }

    private static int clamp(int amount, int max) {
        return Math.max(0, Math.min(amount, max));
    }
}
