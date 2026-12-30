package net.reiga7953.crossforge2.tck.platform;

import com.mojang.blaze3d.platform.InputConstants;
import com.mojang.blaze3d.platform.Window;
import net.minecraft.client.InputType;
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
        return client.gui.screen();
    }

    static long handle(Window window) {
        return window.handle();
    }

    static void shiftClick(Minecraft client, int slot) {
        client.gameMode.handleContainerInput(client.player.containerMenu.containerId, slot, 0, ContainerInput.QUICK_MOVE, client.player);
    }

    static void click(Screen screen, double x, double y) {
        // 26.4 からは、クリックの位置ではなく、カーソルの位置にある枠を使う。最後に使ったのがマウスでなければ、枠を選ばない
        TckPointer.move(Minecraft.getInstance(), x, y);
        Minecraft.getInstance().setLastInputType(InputType.MOUSE);
        MouseButtonEvent event = new MouseButtonEvent(x, y, new MouseButtonInfo(InputConstants.MOUSE_BUTTON_LEFT, 0));
        screen.mouseClicked(event, false);
        screen.mouseReleased(event);
    }

    static void screenshot(Minecraft client, String name) {
        Screenshot.grab(client.gameDirectory, name, client.gameRenderer.mainRenderTarget(), 1, message -> {
        });
    }
}
