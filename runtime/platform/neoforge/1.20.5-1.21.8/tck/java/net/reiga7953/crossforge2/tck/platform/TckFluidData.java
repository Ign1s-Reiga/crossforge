package net.reiga7953.crossforge2.tck.platform;

import net.minecraft.core.component.DataComponents;
import net.minecraft.world.item.Rarity;
import net.neoforged.neoforge.fluids.FluidStack;

final class TckFluidData {
    private TckFluidData() {
    }

    static void add(FluidStack stack) {
        stack.set(DataComponents.RARITY, Rarity.EPIC);
    }
}
