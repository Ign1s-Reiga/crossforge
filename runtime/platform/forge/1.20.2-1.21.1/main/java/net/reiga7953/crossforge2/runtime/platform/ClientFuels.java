package net.reiga7953.crossforge2.runtime.platform;

import net.minecraft.client.Minecraft;
import net.minecraftforge.client.event.ClientPlayerNetworkEvent;
import net.minecraftforge.common.ForgeHooks;
import net.minecraftforge.common.MinecraftForge;

/** クライアント専用。サーバーではこのクラス自体が読み込まれない。 */
final class ClientFuels {
    private ClientFuels() {
    }

    /**
     * Forge は燃料の一覧を TagsUpdatedEvent で作る。1.20.6 からは、接続するときに届いたタグでは、このイベントが出ず、/reload まで一覧が空のままになる。
     * 1.20.4 までは出るので、作り直しても変わらない。
     * 1 人用のワールドでは、サーバーが作った一覧を使うので、作り直さない。
     */
    static void listen() {
        MinecraftForge.EVENT_BUS.addListener((ClientPlayerNetworkEvent.LoggingIn event) -> {
            if (!Minecraft.getInstance().hasSingleplayerServer()) {
                ForgeHooks.updateBurns();
            }
        });
    }
}
