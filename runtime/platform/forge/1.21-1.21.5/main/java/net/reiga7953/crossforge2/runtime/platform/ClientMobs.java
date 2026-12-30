package net.reiga7953.crossforge2.runtime.platform;

import net.minecraftforge.client.event.EntityRenderersEvent;
import net.minecraftforge.eventbus.api.IEventBus;

/** クライアント専用。生き物の描画を登録する。 */
final class ClientMobs {
    private ClientMobs() {
    }

    static void listen(IEventBus modBus, PlatformMobs mobs) {
        modBus.addListener((EntityRenderersEvent.RegisterRenderers event) -> mobs.kinds.values()
                .forEach(kind -> event.registerEntityRenderer(kind.type, context -> new CrossForgeMobRenderer(context, kind.factory))));
    }
}
