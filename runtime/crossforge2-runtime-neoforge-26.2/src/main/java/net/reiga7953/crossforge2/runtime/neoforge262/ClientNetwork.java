package net.reiga7953.crossforge2.runtime.neoforge262;

import net.minecraft.client.Minecraft;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.neoforged.neoforge.client.network.ClientPacketDistributor;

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
            ClientPacketDistributor.sendToServer(payload);
        }
        return true;
    }
}
