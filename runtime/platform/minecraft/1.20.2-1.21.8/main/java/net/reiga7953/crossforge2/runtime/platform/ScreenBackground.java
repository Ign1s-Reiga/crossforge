package net.reiga7953.crossforge2.runtime.platform;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;

/** クライアント専用。画面のうしろを暗くするのは、この範囲の版ではバニラの render がするので、何もしない。 */
final class ScreenBackground {
    private ScreenBackground() {
    }

    static void draw(Screen screen, GuiGraphics graphics) {
    }
}
