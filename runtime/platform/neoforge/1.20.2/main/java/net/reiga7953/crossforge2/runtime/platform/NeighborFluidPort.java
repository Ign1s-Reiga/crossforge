package net.reiga7953.crossforge2.runtime.platform;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.neoforged.neoforge.common.capabilities.Capabilities;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler.FluidAction;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;
import net.reiga7953.crossforge2.api.Id;
import net.reiga7953.crossforge2.spi.TankPort;

import java.util.Optional;

/** 隣にある、ほかのブロックの液体の口。この版の口は、入れるタンクも出すタンクも選べない。 */
record NeighborFluidPort(IFluidHandler handler) implements TankPort {
    static Optional<TankPort> find(Level level, BlockPos pos, Direction side) {
        BlockEntity be = level.getBlockEntity(pos);
        return be == null ? Optional.empty() : be.getCapability(Capabilities.FLUID_HANDLER, side).resolve().map(NeighborFluidPort::new);
    }

    private FluidStack stack(int tank) {
        return tank < 0 || tank >= handler.getTanks() ? FluidStack.EMPTY : handler.getFluidInTank(tank);
    }

    private static FluidAction action(boolean simulate) {
        return simulate ? FluidAction.SIMULATE : FluidAction.EXECUTE;
    }

    @Override
    public int size() {
        return handler.getTanks();
    }

    @Override
    public Optional<Id> fluid(int tank) {
        return Fluids.id(stack(tank));
    }

    @Override
    public int amount(int tank) {
        return stack(tank).getAmount();
    }

    @Override
    public int capacity(int tank) {
        return tank < 0 || tank >= handler.getTanks() ? 0 : handler.getTankCapacity(tank);
    }

    @Override
    public boolean accepts(int tank, Id fluid) {
        return tank >= 0 && tank < handler.getTanks() && handler.isFluidValid(tank, Fluids.stack(fluid, 1));
    }

    @Override
    public int insert(int tank, Id fluid, int amount, boolean simulate) {
        FluidStack stack = Fluids.stack(fluid, amount);
        return tank != ANY || stack.isEmpty() ? 0 : handler.fill(stack, action(simulate));
    }

    @Override
    public int extract(int tank, Id fluid, int amount, boolean simulate) {
        FluidStack stack = Fluids.stack(fluid, amount);
        if (tank != ANY || stack.isEmpty()) {
            return 0;
        }
        FluidStack drained = handler.drain(stack, action(simulate));
        return Fluids.id(drained).filter(fluid::equals).isPresent() ? drained.getAmount() : 0;
    }

    @Override
    public void committed() {
    }
}
