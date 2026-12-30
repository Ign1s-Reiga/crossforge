package net.reiga7953.crossforge2.runtime.platform;

import net.minecraft.core.component.DataComponents;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomModelData;

import java.util.Arrays;
import java.util.List;

/** アイテムの色を、部品に書く。生成器が {@code items/*.json} の {@code tints} に書いた番号で、ゲームが読む。 */
final class ColorComponents {
    private ColorComponents() {
    }

    static void write(ItemStack stack) {
        int[] colors = ItemColors.of(stack);
        if (colors.length > 0) {
            stack.set(DataComponents.CUSTOM_MODEL_DATA, new CustomModelData(List.of(), List.of(), List.of(), Arrays.stream(colors).boxed().toList()));
        } else if (stack.getItem() instanceof DescribedItem item && item.def.colors() != null) {
            stack.remove(DataComponents.CUSTOM_MODEL_DATA);
        }
    }
}
