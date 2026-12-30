package net.reiga7953.crossforge2.tck.platform;

import net.minecraft.client.MainWindow;
import net.minecraft.client.Minecraft;

/** クライアント専用。 */
final class TckWindow {
    private TckWindow() {
    }

    static MainWindow of(Minecraft client) {
        return client.getMainWindow();
    }
}
