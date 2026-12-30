package net.reiga7953.crossforge2.runtime.platform;

import net.minecraft.item.ItemStack;
import net.minecraft.tileentity.TileEntityFurnace;
import net.minecraftforge.event.ForgeEventFactory;

/** ローダーの版で形の違う呼び出し。 */
final class LoaderHooks {
    private LoaderHooks() {
    }

    /** ForgeHooks.getBurnTime は 1.14.4 から。バニラのかまどと同じ計算をする。 */
    static int burnTime(ItemStack stack) {
        int time = stack.getBurnTime();
        return ForgeEventFactory.getItemBurnTime(stack, time == -1 ? TileEntityFurnace.getBurnTimes().getOrDefault(stack.getItem(), 0) : time);
    }
}
