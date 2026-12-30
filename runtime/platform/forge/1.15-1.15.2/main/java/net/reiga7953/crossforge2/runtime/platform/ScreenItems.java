package net.reiga7953.crossforge2.runtime.platform;

import net.minecraft.client.renderer.ItemRenderer;
import net.minecraft.item.ItemStack;

/** クライアント専用。画面の背景にアイテムを描く。 */
final class ScreenItems {
    private ScreenItems() {
    }

    static void draw(ItemRenderer renderer, ItemStack stack, int x, int y) {
        renderer.renderItemAndEffectIntoGUI(stack, x, y);
    }
}
