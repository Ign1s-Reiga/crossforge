package net.reiga7953.crossforge2.tck.platform;

import net.minecraft.client.gui.screen.Screen;

/** 画面の操作のうち、1.16 で名前が変わったもの。 */
final class TckScreen {
    private TckScreen() {
    }

    static String title(Screen screen) {
        return screen.getTitle().getString();
    }

    static void click(Screen screen, double x, double y) {
        screen.mouseClicked(x, y, 0);
        screen.mouseReleased(x, y, 0);
    }
}
