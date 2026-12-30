package net.reiga7953.crossforge2.runtime.platform;

import net.minecraft.world.item.ItemStack;
import net.reiga7953.crossforge2.runtime.CrossForgeRuntime;

/** {@link net.reiga7953.crossforge2.api.registry.ItemDef#colors} の色。 */
final class ItemColors {
    private ItemColors() {
    }

    static int[] of(ItemStack stack) {
        return stack.getItem() instanceof DescribedItem item ? CrossForgeRuntime.get().colors(item.def, new PlatformStack(stack)) : new int[0];
    }

    /** 1.21.3 までの、層ごとの色。1.20.5 からは、不透明度も要る。 */
    static int of(ItemStack stack, int layer) {
        int[] colors = of(stack);
        return layer < colors.length ? 0xFF000000 | colors[layer] : -1;
    }
}
