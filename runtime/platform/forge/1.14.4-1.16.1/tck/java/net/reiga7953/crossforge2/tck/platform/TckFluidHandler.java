package net.reiga7953.crossforge2.tck.platform;

import net.minecraft.fluid.Fluid;
import net.minecraft.util.ResourceLocation;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fluids.capability.IFluidHandler;
import net.minecraftforge.fluids.capability.IFluidHandler.FluidAction;
import net.minecraftforge.registries.ForgeRegistries;
import net.reiga7953.crossforge2.tck.TckFluidPort;

import java.util.ArrayList;
import java.util.List;

final class TckFluidHandler implements TckFluidPort {
    private final IFluidHandler handler;

    TckFluidHandler(IFluidHandler handler) {
        this.handler = handler;
    }

    private static Fluid fluid(String id) {
        return ForgeRegistries.FLUIDS.getValue(ResourceLocation.tryCreate(id));
    }

    @Override
    public String contents() {
        List<String> tanks = new ArrayList<>();
        for (int tank = 0; tank < handler.getTanks(); tank++) {
            FluidStack stack = handler.getFluidInTank(tank);
            tanks.add((stack.isEmpty() ? "empty" : ForgeRegistries.FLUIDS.getKey(stack.getFluid()))
                    + " " + stack.getAmount() + "/" + handler.getTankCapacity(tank));
        }
        return String.join(", ", tanks);
    }

    @Override
    public int insert(String fluid, int amount, boolean commit) {
        return amount == 0 ? 0 : handler.fill(new FluidStack(fluid(fluid), amount), commit ? FluidAction.EXECUTE : FluidAction.SIMULATE);
    }

    /** 種類を選ばない取り出しも、同じ液体なら同じ答えになる。 */
    @Override
    public int extract(String fluid, int amount, boolean commit) {
        if (amount == 0) {
            return 0;
        }
        FluidStack any = handler.drain(amount, FluidAction.SIMULATE);
        FluidStack drained = handler.drain(new FluidStack(fluid(fluid), amount), commit ? FluidAction.EXECUTE : FluidAction.SIMULATE);
        if (!drained.isEmpty() && drained.getFluid() != fluid(fluid) || any.getFluid() == fluid(fluid) && any.getAmount() != drained.getAmount()) {
            throw new IllegalStateException("取り出した液体が違います: " + any.getFluid() + " " + any.getAmount() + ", " + drained.getFluid() + " " + drained.getAmount());
        }
        return drained.getAmount();
    }

    @Override
    public int insertWithData(String fluid, int amount) {
        FluidStack stack = new FluidStack(fluid(fluid), amount);
        stack.getOrCreateTag().putInt("tck", 1);
        return handler.fill(stack, FluidAction.EXECUTE);
    }
}
