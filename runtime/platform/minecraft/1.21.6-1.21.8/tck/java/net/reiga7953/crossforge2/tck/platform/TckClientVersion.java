package net.reiga7953.crossforge2.tck.platform;

import com.mojang.blaze3d.platform.Window;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.world.inventory.ClickType;

/** クライアント専用。{@link PlatformTckGame} のうち、Minecraft の版で書き方が変わるところ。 */
final class TckClientVersion {
    private TckClientVersion() {
    }

    static Screen screen(Minecraft client) {
        return client.screen;
    }

    static long handle(Window window) {
        return window.getWindow();
    }

    static void shiftClick(Minecraft client, int slot) {
        client.gameMode.handleInventoryMouseClick(client.player.containerMenu.containerId, slot, 0, ClickType.QUICK_MOVE, client.player);
    }

    static void click(Screen screen, double x, double y) {
        screen.mouseClicked(x, y, 0);
        screen.mouseReleased(x, y, 0);
    }

    static void screenshot(Minecraft client, String name) {
        Screenshot.grab(client.gameDirectory, name, client.getMainRenderTarget(), 1, message -> {
        });
    }
}
