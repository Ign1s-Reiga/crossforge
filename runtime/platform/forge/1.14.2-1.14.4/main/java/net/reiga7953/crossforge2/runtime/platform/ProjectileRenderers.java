package net.reiga7953.crossforge2.runtime.platform;

import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.entity.SpriteRenderer;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fml.client.registry.RenderingRegistry;
import net.minecraftforge.fml.event.lifecycle.FMLClientSetupEvent;

/** 弾の描画に、バニラの雪玉の描き手を使う。専用サーバーでは読み込まれない。この版は、種類ではなくクラスで登録する。 */
final class ProjectileRenderers {
    private ProjectileRenderers() {
    }

    static void listen(IEventBus modBus, PlatformProjectiles projectiles) {
        modBus.addListener((FMLClientSetupEvent event) -> RenderingRegistry.registerEntityRenderingHandler(CrossForgeProjectile.class,
                manager -> new SpriteRenderer<>(manager, Minecraft.getInstance().getItemRenderer())));
    }
}
