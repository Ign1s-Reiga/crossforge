package net.reiga7953.crossforge2.tck.platform;

import net.minecraftforge.event.server.ServerStoppedEvent;
import net.minecraftforge.eventbus.api.listener.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.config.ConfigTracker;

/**
 * 設定ファイルの監視を、サーバーが止まるときに終える。Forge 1.21.9（59.0.5）は、この呼び出しが終了処理ではなく
 * showGui に入っているので、設定ファイルが 1 度でも変わると監視のスレッドが残り、プロセスが終わらない。
 */
@Mod.EventBusSubscriber(modid = "crossforge2_tck")
final class ConfigWatchers {
    private ConfigWatchers() {
    }

    @SubscribeEvent
    static void onStopped(ServerStoppedEvent event) {
        ConfigTracker.INSTANCE.forceUnload();
    }
}
