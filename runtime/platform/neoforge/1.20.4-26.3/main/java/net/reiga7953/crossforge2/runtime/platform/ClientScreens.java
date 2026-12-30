package net.reiga7953.crossforge2.runtime.platform;

import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.client.event.RegisterMenuScreensEvent;

/** クライアント専用。サーバーではこのクラス自体が読み込まれない。 */
final class ClientScreens {
    private ClientScreens() {
    }

    static void listen(IEventBus modBus, PlatformScreens screens) {
        modBus.addListener((RegisterMenuScreensEvent event) ->
                screens.kinds.values().forEach(kind -> event.register(kind.type, CrossForgeScreen::new)));
    }
}
