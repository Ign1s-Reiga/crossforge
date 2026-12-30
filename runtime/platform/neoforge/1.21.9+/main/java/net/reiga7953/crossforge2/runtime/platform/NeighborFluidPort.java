package net.reiga7953.crossforge2.runtime.platform;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.Level;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.transfer.ResourceHandler;
import net.neoforged.neoforge.transfer.fluid.FluidResource;
import net.reiga7953.crossforge2.api.Id;
import net.reiga7953.crossforge2.spi.TankPort;

import java.util.Optional;

/** 隣にある、ほかのブロックの液体の口。操作ごとに確定する。int に入らない量は、上限の値に見せる。 */
record NeighborFluidPort(ResourceHandler<FluidResource> handler) implements TankPort {
    static Optional<TankPort> find(Level level, BlockPos pos, Direction side) {
        return Optional.ofNullable(level.getCapability(Capabilities.Fluid.BLOCK, pos, side)).map(NeighborFluidPort::new);
    }

    private boolean isOutside(int tank) {
        return tank < 0 || tank >= handler.size();
    }

    @Override
    public int size() {
        return handler.size();
    }

    @Override
    public Optional<Id> fluid(int tank) {
        return isOutside(tank) || handler.getAmountAsLong(tank) <= 0 ? Optional.empty() : Fluids.id(handler.getResource(tank));
    }

    @Override
    public int amount(int tank) {
        return isOutside(tank) ? 0 : handler.getAmountAsInt(tank);
    }

    @Override
    public int capacity(int tank) {
        return isOutside(tank) ? 0 : handler.getCapacityAsInt(tank, handler.getResource(tank));
    }

    @Override
    public boolean accepts(int tank, Id fluid) {
        FluidResource resource = Fluids.resource(fluid);
        return !isOutside(tank) && !resource.isEmpty() && handler.isValid(tank, resource);
    }

    @Override
    public int insert(int tank, Id fluid, int amount, boolean simulate) {
        FluidResource resource = Fluids.resource(fluid);
        if (amount <= 0 || resource.isEmpty() || tank != ANY && isOutside(tank)) {
            return 0;
        }
        return NeighborPort.run(simulate, transaction ->
                tank == ANY ? handler.insert(resource, amount, transaction) : handler.insert(tank, resource, amount, transaction));
    }

    @Override
    public int extract(int tank, Id fluid, int amount, boolean simulate) {
        FluidResource resource = Fluids.resource(fluid);
        if (amount <= 0 || resource.isEmpty() || tank != ANY && isOutside(tank)) {
            return 0;
        }
        return NeighborPort.run(simulate, transaction ->
                tank == ANY ? handler.extract(resource, amount, transaction) : handler.extract(tank, resource, amount, transaction));
    }

    @Override
    public void committed() {
    }
}
