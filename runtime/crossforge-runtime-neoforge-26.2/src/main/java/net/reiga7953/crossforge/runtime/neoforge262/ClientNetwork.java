package net.reiga7953.crossforge.runtime.neoforge262;

import net.minecraft.client.Minecraft;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.neoforged.neoforge.client.network.ClientPacketDistributor;

/** クライアント専用。サーバーではこのクラス自体が読み込まれない。 */
final class ClientNetwork {
    private ClientNetwork() {
    }

    static void send(CustomPacketPayload payload) {
        if (Minecraft.getInstance().getConnection() != null) {
            ClientPacketDistributor.sendToServer(payload);
        }
    }
}
