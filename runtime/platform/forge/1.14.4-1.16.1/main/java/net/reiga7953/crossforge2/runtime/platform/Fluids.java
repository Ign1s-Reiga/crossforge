package net.reiga7953.crossforge2.runtime.platform;

import net.minecraft.fluid.Fluid;
import net.minecraft.util.ResourceLocation;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.registries.ForgeRegistries;
import net.reiga7953.crossforge2.api.Id;

import java.util.Optional;

/** API の液体の ID と、Forge の液体の対応。 */
final class Fluids {
    private Fluids() {
    }

    /** @return 空か、データが付いていれば空。CrossForge の側はデータを覚えないので、受け取ると失われる */
    static Optional<Id> id(FluidStack stack) {
        if (stack.isEmpty() || stack.hasTag()) {
            return Optional.empty();
        }
        ResourceLocation id = ForgeRegistries.FLUIDS.getKey(stack.getFluid());
        return Optional.of(Id.of(id.getNamespace(), id.getPath()));
    }

    /** @return 登録されていなければ空 */
    static FluidStack stack(Id id, int amount) {
        ResourceLocation location = Locations.of(id);
        Fluid fluid = ForgeRegistries.FLUIDS.containsKey(location) ? ForgeRegistries.FLUIDS.getValue(location) : null;
        return fluid == null || amount <= 0 ? FluidStack.EMPTY : new FluidStack(fluid, amount);
    }
}
