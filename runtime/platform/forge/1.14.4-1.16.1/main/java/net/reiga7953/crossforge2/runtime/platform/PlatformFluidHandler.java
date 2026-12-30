package net.reiga7953.crossforge2.runtime.platform;

import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fluids.capability.IFluidHandler;
import net.reiga7953.crossforge2.api.Id;
import net.reiga7953.crossforge2.spi.TankPort;

import java.util.Optional;

/** ほかの MOD から見た、CrossForge のブロックの液体の口。データの付いた液体は受け取らない。 */
final class PlatformFluidHandler implements IFluidHandler {
    private final TankPort port;

    PlatformFluidHandler(TankPort port) {
        this.port = port;
    }

    @Override
    public int getTanks() {
        return port.size();
    }

    @Override
    public FluidStack getFluidInTank(int tank) {
        return port.fluid(tank).map(fluid -> Fluids.stack(fluid, port.amount(tank))).orElse(FluidStack.EMPTY);
    }

    @Override
    public int getTankCapacity(int tank) {
        return port.capacity(tank);
    }

    @Override
    public boolean isFluidValid(int tank, FluidStack stack) {
        return Fluids.id(stack).filter(fluid -> port.accepts(tank, fluid)).isPresent();
    }

    @Override
    public int fill(FluidStack stack, FluidAction action) {
        Optional<Id> fluid = Fluids.id(stack);
        int filled = fluid.isPresent() ? port.insert(TankPort.ANY, fluid.get(), stack.getAmount(), action.simulate()) : 0;
        commit(filled, action);
        return filled;
    }

    @Override
    public FluidStack drain(FluidStack stack, FluidAction action) {
        Optional<Id> fluid = Fluids.id(stack);
        return fluid.isPresent() ? drain(fluid.get(), stack.getAmount(), action) : FluidStack.EMPTY;
    }

    /** 種類を選ばない取り出し。取り出せる最初のタンクの液体にする。 */
    @Override
    public FluidStack drain(int amount, FluidAction action) {
        for (int tank = 0; tank < port.size(); tank++) {
            Optional<Id> fluid = port.fluid(tank);
            if (fluid.isPresent() && port.extract(tank, fluid.get(), amount, true) > 0) {
                return drain(fluid.get(), amount, action);
            }
        }
        return FluidStack.EMPTY;
    }

    private FluidStack drain(Id fluid, int amount, FluidAction action) {
        int drained = port.extract(TankPort.ANY, fluid, amount, action.simulate());
        commit(drained, action);
        return Fluids.stack(fluid, drained);
    }

    private void commit(int moved, FluidAction action) {
        if (moved > 0 && action.execute()) {
            port.committed();
        }
    }
}
