package net.reiga7953.crossforge2.runtime.platform;

import net.minecraft.client.core.registries.ClientRegistries;
import net.minecraftforge.eventbus.api.bus.BusGroup;
import net.minecraftforge.registries.RegisterEvent;

/** クライアント専用。サーバーではこのクラス自体が読み込まれない。 */
final class ClientScreens {
    private ClientScreens() {
    }

    /** 画面のレジストリは、メニューの種類と同じ ID で引かれる。クライアントのレジストリは、共通のものがすべて済んだあとに来る。 */
    static void listen(BusGroup modBus, PlatformScreens screens) {
        RegisterEvent.getBus(modBus).addListener(event -> event.register(ClientRegistries.MENU_SCREEN, helper ->
                screens.kinds.keySet().forEach(id -> helper.register(Locations.of(id), new ScreenFactory()))));
    }
}
