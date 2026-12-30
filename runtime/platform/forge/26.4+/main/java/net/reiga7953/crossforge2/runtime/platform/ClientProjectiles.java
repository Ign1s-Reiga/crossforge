package net.reiga7953.crossforge2.runtime.platform;

import net.minecraft.client.core.registries.ClientRegistries;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.ThrownItemRenderer;
import net.minecraftforge.eventbus.api.bus.BusGroup;
import net.minecraftforge.registries.RegisterEvent;

/** クライアント専用。弾の描画に、バニラの雪玉の描き手を使う。 */
final class ClientProjectiles {
    private ClientProjectiles() {
    }

    static void listen(BusGroup modBus, PlatformProjectiles projectiles) {
        RegisterEvent.getBus(modBus).addListener(event -> event.register(ClientRegistries.ENTITY_RENDERER, helper -> helper.register(
                Locations.of(PlatformProjectiles.ID), (EntityRendererProvider<CrossForgeProjectile>) ThrownItemRenderer::new)));
    }
}
