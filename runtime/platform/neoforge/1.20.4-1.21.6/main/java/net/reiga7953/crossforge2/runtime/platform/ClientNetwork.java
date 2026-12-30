package net.reiga7953.crossforge2.runtime.platform;

import net.minecraft.client.Minecraft;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

/** クライアント専用。サーバーではこのクラス自体が読み込まれない。 */
final class ClientNetwork {
    private ClientNetwork() {
    }

    /** @return クライアントのメインスレッド以外から呼ばれたら false */
    static boolean send(CustomPacketPayload payload) {
        Minecraft client = Minecraft.getInstance();
        if (!client.isSameThread()) {
            return false;
        }
        if (client.getConnection() != null) {
            client.getConnection().send(payload);
        }
        return true;
    }
}
