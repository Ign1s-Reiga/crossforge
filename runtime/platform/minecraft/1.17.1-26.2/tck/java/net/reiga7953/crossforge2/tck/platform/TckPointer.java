package net.reiga7953.crossforge2.tck.platform;

import com.mojang.blaze3d.platform.Window;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;

/** クライアント専用。画面の位置と、カーソルの移動。 */
final class TckPointer {
    private TckPointer() {
    }

    static int left(AbstractContainerScreen<?> screen) {
        return screen.getGuiLeft();
    }

    static int top(AbstractContainerScreen<?> screen) {
        return screen.getGuiTop();
    }

    static double x(Minecraft client) {
        Window window = client.getWindow();
        return client.mouseHandler.xpos() * window.getGuiScaledWidth() / window.getScreenWidth();
    }

    static double y(Minecraft client) {
        Window window = client.getWindow();
        return client.mouseHandler.ypos() * window.getGuiScaledHeight() / window.getScreenHeight();
    }

    /** 本物のカーソルは動かさず、ゲームが登録した関数に位置だけを渡す。 */
    static void move(Minecraft client, double x, double y) {
        Window window = client.getWindow();
        long handle = TckClientVersion.handle(window);
        if (window.getScreenWidth() == 0) {
            TckGlfw.size(handle, window.getWidth(), window.getHeight());
        }
        TckGlfw.cursor(handle, x * window.getScreenWidth() / window.getGuiScaledWidth(), y * window.getScreenHeight() / window.getGuiScaledHeight());
    }
}
