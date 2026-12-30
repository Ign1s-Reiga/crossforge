package net.reiga7953.crossforge2.runtime.platform;

import net.minecraft.client.Minecraft;
import net.minecraftforge.fml.network.simple.SimpleChannel;
import net.reiga7953.crossforge2.runtime.CrossForgeRuntime;

/** クライアント専用。サーバーではこのクラス自体が読み込まれない。 */
final class ClientNetwork {
    private ClientNetwork() {
    }

    /** @return クライアントのメインスレッド以外から呼ばれたら false */
    static boolean send(SimpleChannel channel, PlatformNetwork.Data data) {
        Minecraft client = Minecraft.getInstance();
        if (!client.isCallingFromMinecraftThread()) {
            return false;
        }
        if (client.getConnection() != null) {
            channel.sendToServer(data);
        }
        return true;
    }

    static void receive(byte[] data) {
        Minecraft client = Minecraft.getInstance();
        // 順番を待つ間に切断されていることがある
        if (client.player != null) {
            CrossForgeRuntime.get().receiveFromServer(data, new PlatformPlayer(client.player), new PlatformWorld(client.world));
        }
    }
}
