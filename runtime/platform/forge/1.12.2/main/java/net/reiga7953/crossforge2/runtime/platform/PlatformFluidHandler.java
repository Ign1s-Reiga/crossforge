package net.reiga7953.crossforge2.runtime.platform;

import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fluids.capability.IFluidHandler;
import net.minecraftforge.fluids.capability.IFluidTankProperties;
import net.reiga7953.crossforge2.api.Id;
import net.reiga7953.crossforge2.spi.TankPort;

import java.util.Optional;
import java.util.stream.IntStream;

/** ほかの MOD から見た、CrossForge のブロックの液体の口。データの付いた液体は受け取らない。 */
final class PlatformFluidHandler implements IFluidHandler {
    private final TankPort port;

    PlatformFluidHandler(TankPort port) {
        this.port = port;
    }

    @Override
    public IFluidTankProperties[] getTankProperties() {
        return IntStream.range(0, port.size()).mapToObj(tank -> new Tank(port, tank)).toArray(IFluidTankProperties[]::new);
    }

    @Override
    public int fill(FluidStack stack, boolean execute) {
        Optional<Id> fluid = Fluids.id(stack);
        int filled = fluid.isPresent() ? port.insert(TankPort.ANY, fluid.get(), stack.amount, !execute) : 0;
        commit(filled, execute);
        return filled;
    }

    @Override
    public FluidStack drain(FluidStack stack, boolean execute) {
        Optional<Id> fluid = Fluids.id(stack);
        return fluid.isPresent() ? drain(fluid.get(), stack.amount, execute) : null;
    }

    /** 種類を選ばない取り出し。取り出せる最初のタンクの液体にする。 */
    @Override
    public FluidStack drain(int amount, boolean execute) {
        for (int tank = 0; tank < port.size(); tank++) {
            Optional<Id> fluid = port.fluid(tank);
            if (fluid.isPresent() && port.extract(tank, fluid.get(), amount, true) > 0) {
                return drain(fluid.get(), amount, execute);
            }
        }
        return null;
    }

    private FluidStack drain(Id fluid, int amount, boolean execute) {
        int drained = port.extract(TankPort.ANY, fluid, amount, !execute);
        commit(drained, execute);
        return Fluids.stack(fluid, drained);
    }

    private void commit(int moved, boolean execute) {
        if (moved > 0 && execute) {
            port.committed();
        }
    }

    private static final class Tank implements IFluidTankProperties {
        private final TankPort port;
        private final int tank;

        Tank(TankPort port, int tank) {
            this.port = port;
            this.tank = tank;
        }

        @Override
        public FluidStack getContents() {
            return port.fluid(tank).map(fluid -> Fluids.stack(fluid, port.amount(tank))).orElse(null);
        }

        @Override
        public int getCapacity() {
            return port.capacity(tank);
        }

        @Override
        public boolean canFill() {
            return Fluids.all().stream().anyMatch(fluid -> port.accepts(tank, fluid));
        }

        /** 空の間は、取り出せる面かを調べられないので、取り出せることにする。実際の出し入れは、どちらでも口が決める。 */
        @Override
        public boolean canDrain() {
            return port.fluid(tank).map(fluid -> port.extract(tank, fluid, 1, true) > 0).orElse(true);
        }

        @Override
        public boolean canFillFluidType(FluidStack stack) {
            return Fluids.id(stack).filter(fluid -> port.accepts(tank, fluid)).isPresent();
        }

        @Override
        public boolean canDrainFluidType(FluidStack stack) {
            Optional<Id> fluid = Fluids.id(stack);
            return fluid.isPresent() && canDrain() && port.fluid(tank).map(fluid.get()::equals).orElse(true);
        }
    }
}
