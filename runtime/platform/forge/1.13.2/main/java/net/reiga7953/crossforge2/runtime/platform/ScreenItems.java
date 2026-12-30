package net.reiga7953.crossforge2.runtime.platform;

import net.minecraft.client.renderer.ItemRenderer;
import net.minecraft.client.renderer.RenderHelper;
import net.minecraft.item.ItemStack;

/** クライアント専用。画面の背景にアイテムを描く。 */
final class ScreenItems {
    private ScreenItems() {
    }

    static void draw(ItemRenderer renderer, ItemStack stack, int x, int y) {
        // この版では、背景を描く間の照明は切れている。付けたままにすると、あとの文字と四角が暗くなる
        RenderHelper.enableGUIStandardItemLighting();
        renderer.renderItemAndEffectIntoGUI(stack, x, y);
        RenderHelper.disableStandardItemLighting();
    }
}
