package net.reiga7953.crossforge2.runtime.platform;

import net.minecraft.client.gui.screens.MenuScreens;
import net.minecraftforge.eventbus.api.bus.BusGroup;
import net.minecraftforge.fml.event.lifecycle.FMLClientSetupEvent;

/** クライアント専用。サーバーではこのクラス自体が読み込まれない。 */
final class ClientScreens {
    private ClientScreens() {
    }

    static void listen(BusGroup modBus, PlatformScreens screens) {
        // このイベントは MOD ごとに並列に呼ばれるので、メインスレッドに移す
        FMLClientSetupEvent.getBus(modBus).addListener(event -> event.enqueueWork(
                () -> screens.kinds.values().forEach(kind -> MenuScreens.register(kind.type, CrossForgeScreen::new))));
    }
}
