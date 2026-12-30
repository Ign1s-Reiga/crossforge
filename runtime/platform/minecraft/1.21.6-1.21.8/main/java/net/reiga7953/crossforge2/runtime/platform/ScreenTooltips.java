package net.reiga7953.crossforge2.runtime.platform;

import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;

/** クライアント専用。説明の出し方。1.21.6 で、その場で描く代わりに、ほかのものをすべて描いたあとに出すように頼む形になった。 */
final class ScreenTooltips {
    private ScreenTooltips() {
    }

    static void draw(GuiGraphics graphics, Font font, Component text, int x, int y) {
        graphics.setTooltipForNextFrame(font, text, x, y);
    }

    static void draw(GuiGraphics graphics, Font font, ItemStack stack, int x, int y) {
        graphics.setTooltipForNextFrame(font, stack, x, y);
    }
}
