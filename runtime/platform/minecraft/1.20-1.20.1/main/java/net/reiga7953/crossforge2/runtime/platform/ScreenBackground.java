package net.reiga7953.crossforge2.runtime.platform;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;

/** クライアント専用。画面のうしろを暗くする。1.20.2 からは、バニラの render が描く。 */
final class ScreenBackground {
    private ScreenBackground() {
    }

    static void draw(Screen screen, GuiGraphics graphics) {
        screen.renderBackground(graphics);
    }
}
