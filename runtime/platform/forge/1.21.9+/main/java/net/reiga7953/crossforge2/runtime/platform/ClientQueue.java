package net.reiga7953.crossforge2.runtime.platform;

import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.network.PacketListener;

/** クライアント専用。サーバーではこのクラス自体が読み込まれない。 */
final class ClientQueue {
    private ClientQueue() {
    }

    static void add(PacketListener listener, Runnable task) {
        if (listener instanceof ClientPacketListener game) {
            Minecraft.getInstance().packetProcessor().scheduleIfPossible(game, new MainQueue.Task<>(task));
        }
    }
}
