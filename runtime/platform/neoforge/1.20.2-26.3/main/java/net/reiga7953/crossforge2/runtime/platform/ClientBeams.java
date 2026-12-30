package net.reiga7953.crossforge2.runtime.platform;

import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;

/** クライアント専用。光線を出す種類にだけ、描画を登録する。 */
final class ClientBeams {
    private ClientBeams() {
    }

    static void listen(IEventBus modBus, PlatformBlockEntities blockEntities) {
        modBus.addListener((EntityRenderersEvent.RegisterRenderers event) -> blockEntities.kinds.values().stream()
                .filter(kind -> kind.factory.hasBeams()).forEach(kind -> event.registerBlockEntityRenderer(kind.type, context -> new BeamRenderer())));
    }
}
