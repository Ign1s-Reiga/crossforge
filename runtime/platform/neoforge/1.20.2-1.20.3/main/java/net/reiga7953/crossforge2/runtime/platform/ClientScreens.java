package net.reiga7953.crossforge2.runtime.platform;

import net.minecraft.client.gui.screens.MenuScreens;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.event.lifecycle.FMLClientSetupEvent;

/** クライアント専用。サーバーではこのクラス自体が読み込まれない。 */
final class ClientScreens {
    private ClientScreens() {
    }

    static void listen(IEventBus modBus, PlatformScreens screens) {
        // このイベントは MOD ごとに並列に呼ばれるので、メインスレッドに移す
        modBus.addListener(FMLClientSetupEvent.class, event -> event.enqueueWork(
                () -> screens.kinds.values().forEach(kind -> MenuScreens.register(kind.type, CrossForgeScreen::new))));
    }
}
