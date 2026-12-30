package net.reiga7953.crossforge2.tck.platform;

import com.mojang.blaze3d.platform.Window;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;

import java.lang.reflect.Field;

/** クライアント専用。画面の位置と、カーソルの移動。26.3 から GLFW が SDL に替わり、ローダーは画面の位置を見せなくなった。 */
final class TckPointer {
    private TckPointer() {
    }

    static int left(AbstractContainerScreen<?> screen) {
        return field(screen, "leftPos");
    }

    static int top(AbstractContainerScreen<?> screen) {
        return field(screen, "topPos");
    }

    static double x(Minecraft client) {
        return client.mouseHandler.getScaledXPos(client.getWindow());
    }

    static double y(Minecraft client) {
        return client.mouseHandler.getScaledYPos(client.getWindow());
    }

    /** 本物のカーソルは動かさず、ゲームに位置だけを渡す。 */
    static void move(Minecraft client, double x, double y) {
        Window window = client.getWindow();
        client.mouseHandler.onMove(TckClientVersion.handle(window), x * window.getScreenWidth() / window.getGuiScaledWidth(),
                y * window.getScreenHeight() / window.getGuiScaledHeight(), 0, 0);
    }

    private static int field(AbstractContainerScreen<?> screen, String name) {
        try {
            Field field = AbstractContainerScreen.class.getDeclaredField(name);
            field.setAccessible(true);
            return field.getInt(screen);
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException(e);
        }
    }
}
