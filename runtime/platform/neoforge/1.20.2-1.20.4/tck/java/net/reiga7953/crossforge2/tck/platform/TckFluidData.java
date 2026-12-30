package net.reiga7953.crossforge2.tck.platform;

import net.neoforged.neoforge.fluids.FluidStack;

/** 1.20.5 からは、液体のデータは Data Component になる。 */
final class TckFluidData {
    private TckFluidData() {
    }

    static void add(FluidStack stack) {
        stack.getOrCreateTag().putInt("grade", 1);
    }
}
