package net.reiga7953.crossforge.runtime.forge1122;

import net.minecraft.client.Minecraft;
import net.reiga7953.crossforge.runtime.CrossForgeRuntime;

/** クライアント専用。サーバーではこのクラス自体が読み込まれない。 */
final class ClientNetwork {
    private ClientNetwork() {
    }

    static boolean isMainThread() {
        return Minecraft.getMinecraft().isCallingFromMinecraftThread();
    }

    static void receive(byte[] data) {
        Minecraft client = Minecraft.getMinecraft();
        client.addScheduledTask(() -> {
            // 順番を待つ間に切断されていることがある
            if (client.player != null) {
                CrossForgeRuntime.get().receiveFromServer(data, new ForgePlayer(client.player), new ForgeWorld(client.world));
            }
        });
    }
}
