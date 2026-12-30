package net.reiga7953.crossforge2.runtime.platform;

import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;

final class OverlayMessage {
    private OverlayMessage() {
    }

    static void show(ServerPlayer player, Component text) {
        player.displayClientMessage(text, true);
    }
}
