package net.reiga7953.crossforge2.runtime.platform;

import net.minecraft.client.renderer.entity.ThrownItemRenderer;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;

/** クライアント専用。弾の描画に、バニラの雪玉の描き手を使う。 */
final class ClientProjectiles {
    private ClientProjectiles() {
    }

    static void listen(IEventBus modBus, PlatformProjectiles projectiles) {
        modBus.addListener((EntityRenderersEvent.RegisterRenderers event) -> event.registerEntityRenderer(projectiles.type, ThrownItemRenderer::new));
    }
}
