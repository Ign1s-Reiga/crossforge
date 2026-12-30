package net.reiga7953.crossforge2.tck.platform;

import com.mojang.blaze3d.platform.Window;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.input.MouseButtonInfo;
import net.minecraft.world.inventory.ContainerInput;

/** クライアント専用。{@link PlatformTckGame} のうち、Minecraft の版で書き方が変わるところ。 */
final class TckClientVersion {
    private TckClientVersion() {
    }

    static Screen screen(Minecraft client) {
        return client.screen;
    }

    static long handle(Window window) {
        return window.handle();
    }

    static void shiftClick(Minecraft client, int slot) {
        client.gameMode.handleContainerInput(client.player.containerMenu.containerId, slot, 0, ContainerInput.QUICK_MOVE, client.player);
    }

    static void click(Screen screen, double x, double y) {
        MouseButtonEvent event = new MouseButtonEvent(x, y, new MouseButtonInfo(0, 0));
        screen.mouseClicked(event, false);
        screen.mouseReleased(event);
    }

    static void screenshot(Minecraft client, String name) {
        Screenshot.grab(client.gameDirectory, name, client.getMainRenderTarget(), 1, message -> {
        });
    }
}
