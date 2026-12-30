package net.reiga7953.crossforge2.runtime.platform;

import net.minecraft.server.packs.resources.PreparableReloadListener;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.AddServerReloadListenersEvent;

/** データパックを読む処理の足し方。 */
final class ReloadListeners {
    private ReloadListeners() {
    }

    static void add(PreparableReloadListener listener) {
        NeoForge.EVENT_BUS.addListener(AddServerReloadListenersEvent.class, event -> event.addListener(Locations.of("crossforge2", "recipes"), listener));
    }
}
