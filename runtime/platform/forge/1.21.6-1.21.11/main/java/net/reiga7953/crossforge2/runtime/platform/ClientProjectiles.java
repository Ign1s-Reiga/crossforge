package net.reiga7953.crossforge2.runtime.platform;

import net.minecraft.client.renderer.entity.ThrownItemRenderer;
import net.minecraftforge.client.event.EntityRenderersEvent;
import net.minecraftforge.eventbus.api.bus.BusGroup;

/** クライアント専用。弾の描画に、バニラの雪玉の描き手を使う。 */
final class ClientProjectiles {
    private ClientProjectiles() {
    }

    static void listen(BusGroup modBus, PlatformProjectiles projectiles) {
        EntityRenderersEvent.RegisterRenderers.getBus(modBus).addListener(event -> event.registerEntityRenderer(projectiles.type, ThrownItemRenderer::new));
    }
}
