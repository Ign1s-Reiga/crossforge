package net.reiga7953.crossforge2.runtime.platform;

import net.minecraft.fluid.EmptyFluid;
import net.minecraft.fluid.IFluidState;
import net.minecraft.util.ResourceLocation;
import net.minecraftforge.fluids.FluidAttributes;

/** タンクの中だけにある液体。ワールドに置くブロックも、バケツも、流れる側の液体も無い。 */
final class StoredFluid extends EmptyFluid {
    private static final ResourceLocation TEXTURE = new ResourceLocation("block/water_still");

    private final int argb;

    StoredFluid(int argb) {
        this.argb = argb;
    }

    /** ほかの MOD の画面での見た目で、灰色の水に色を掛ける。翻訳キーは、登録名から fluid.(MOD ID).(名前) になる。 */
    @Override
    protected FluidAttributes createAttributes() {
        return FluidAttributes.builder(TEXTURE, TEXTURE).color(argb).build(this);
    }

    @Override
    protected boolean isEmpty() {
        return false;
    }

    /** 流れる側だと、ほかの MOD が、取り出せない液体とみなすことがある。 */
    @Override
    public boolean isSource(IFluidState state) {
        return true;
    }

    @Override
    public int getLevel(IFluidState state) {
        return 8;
    }
}
