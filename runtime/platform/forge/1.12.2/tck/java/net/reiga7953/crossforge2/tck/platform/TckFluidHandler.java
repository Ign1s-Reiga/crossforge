package net.reiga7953.crossforge2.tck.platform;

import net.minecraft.nbt.NBTTagCompound;
import net.minecraftforge.fluids.Fluid;
import net.minecraftforge.fluids.FluidRegistry;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fluids.capability.IFluidHandler;
import net.minecraftforge.fluids.capability.IFluidTankProperties;
import net.reiga7953.crossforge2.tck.TckFluidPort;

import java.util.ArrayList;
import java.util.List;

/** この版の空は null で、液体の名前には名前空間が無い。 */
final class TckFluidHandler implements TckFluidPort {
    private final IFluidHandler handler;

    TckFluidHandler(IFluidHandler handler) {
        this.handler = handler;
    }

    private static Fluid fluid(String id) {
        return FluidRegistry.getFluid(id.replace("minecraft:", "").replace(':', '.'));
    }

    private static String id(String name) {
        return name.contains(".") ? name.replaceFirst("\\.", ":") : "minecraft:" + name;
    }

    @Override
    public String contents() {
        List<String> tanks = new ArrayList<>();
        for (IFluidTankProperties tank : handler.getTankProperties()) {
            FluidStack stack = tank.getContents();
            tanks.add((stack == null ? "empty 0" : id(stack.getFluid().getName()) + " " + stack.amount)
                    + "/" + tank.getCapacity());
        }
        return String.join(", ", tanks);
    }

    /** 入れられるかをタンクに聞く MOD にも、実際と同じ答えになる。 */
    @Override
    public int insert(String fluid, int amount, boolean commit) {
        FluidStack stack = new FluidStack(fluid(fluid), amount);
        boolean allowed = false;
        for (IFluidTankProperties tank : handler.getTankProperties()) {
            allowed |= tank.canFill() && tank.canFillFluidType(stack);
        }
        int filled = handler.fill(stack, commit);
        if (filled > 0 && !allowed) {
            throw new IllegalStateException("入らないと答えたのに入りました: " + fluid + " " + filled);
        }
        return filled;
    }

    /** 種類を選ばない取り出しも、取り出せるかの問い合わせも、同じ液体なら同じ答えになる。 */
    @Override
    public int extract(String fluid, int amount, boolean commit) {
        FluidStack wanted = new FluidStack(fluid(fluid), amount);
        boolean allowed = false;
        for (IFluidTankProperties tank : handler.getTankProperties()) {
            allowed |= tank.canDrain() && tank.canDrainFluidType(wanted);
        }
        FluidStack any = handler.drain(amount, false);
        FluidStack drained = handler.drain(wanted, commit);
        if (drained != null && drained.getFluid() != fluid(fluid) || amount(drained) > 0 && !allowed
                || any != null && any.getFluid() == fluid(fluid) && any.amount != amount(drained)) {
            throw new IllegalStateException("取り出した液体が違います: " + allowed + ", " + describe(any) + ", " + describe(drained));
        }
        return amount(drained);
    }

    private static int amount(FluidStack stack) {
        return stack == null ? 0 : stack.amount;
    }

    private static String describe(FluidStack stack) {
        return stack == null ? "empty" : stack.getFluid().getName() + " " + stack.amount;
    }

    @Override
    public int insertWithData(String fluid, int amount) {
        NBTTagCompound data = new NBTTagCompound();
        data.setInteger("tck", 1);
        return handler.fill(new FluidStack(fluid(fluid), amount, data), true);
    }
}
