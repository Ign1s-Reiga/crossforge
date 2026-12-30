package net.reiga7953.crossforge2.runtime.platform;

import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fluids.capability.CapabilityFluidHandler;
import net.minecraftforge.fluids.capability.IFluidHandler;
import net.minecraftforge.fluids.capability.IFluidTankProperties;
import net.reiga7953.crossforge2.api.Id;
import net.reiga7953.crossforge2.spi.TankPort;

import java.util.Optional;

/** 隣にある、ほかのブロックの液体の口。この版の口は、入れるタンクも出すタンクも選べない。 */
final class NeighborFluidPort implements TankPort {
    private final IFluidHandler handler;

    private NeighborFluidPort(IFluidHandler handler) {
        this.handler = handler;
    }

    static Optional<TankPort> find(World world, BlockPos pos, EnumFacing side) {
        TileEntity entity = world.getTileEntity(pos);
        return entity != null && entity.hasCapability(CapabilityFluidHandler.FLUID_HANDLER_CAPABILITY, side)
                ? Optional.ofNullable(entity.getCapability(CapabilityFluidHandler.FLUID_HANDLER_CAPABILITY, side)).map(NeighborFluidPort::new) : Optional.empty();
    }

    private Optional<IFluidTankProperties> tank(int tank) {
        IFluidTankProperties[] tanks = handler.getTankProperties();
        return tank < 0 || tank >= tanks.length ? Optional.empty() : Optional.of(tanks[tank]);
    }

    @Override
    public int size() {
        return handler.getTankProperties().length;
    }

    @Override
    public Optional<Id> fluid(int tank) {
        return tank(tank).flatMap(found -> Fluids.id(found.getContents()));
    }

    @Override
    public int amount(int tank) {
        return tank(tank).map(IFluidTankProperties::getContents).map(stack -> stack.amount).orElse(0);
    }

    @Override
    public int capacity(int tank) {
        return tank(tank).map(IFluidTankProperties::getCapacity).orElse(0);
    }

    @Override
    public boolean accepts(int tank, Id fluid) {
        FluidStack stack = Fluids.stack(fluid, 1);
        return stack != null && tank(tank).filter(found -> found.canFillFluidType(stack)).isPresent();
    }

    @Override
    public int insert(int tank, Id fluid, int amount, boolean simulate) {
        FluidStack stack = Fluids.stack(fluid, amount);
        return tank != ANY || stack == null ? 0 : handler.fill(stack, !simulate);
    }

    @Override
    public int extract(int tank, Id fluid, int amount, boolean simulate) {
        FluidStack stack = Fluids.stack(fluid, amount);
        if (tank != ANY || stack == null) {
            return 0;
        }
        FluidStack drained = handler.drain(stack, !simulate);
        return Fluids.id(drained).filter(fluid::equals).isPresent() ? drained.amount : 0;
    }

    @Override
    public void committed() {
    }
}
