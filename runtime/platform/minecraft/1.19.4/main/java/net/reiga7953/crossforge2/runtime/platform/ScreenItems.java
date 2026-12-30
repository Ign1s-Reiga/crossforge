package net.reiga7953.crossforge2.runtime.platform;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.entity.ItemRenderer;
import net.minecraft.world.item.ItemStack;

/** クライアント専用。画面へのアイテムの描き方。 */
final class ScreenItems {
    private ScreenItems() {
    }

    static void draw(ItemRenderer renderer, PoseStack pose, ItemStack stack, int x, int y) {
        renderer.renderAndDecorateItem(pose, stack, x, y);
    }
}
