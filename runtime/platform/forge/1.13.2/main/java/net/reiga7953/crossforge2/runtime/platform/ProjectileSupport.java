package net.reiga7953.crossforge2.runtime.platform;

import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.entity.RenderManager;
import net.minecraft.client.renderer.entity.RenderSprite;
import net.minecraft.entity.EntityType;
import net.minecraft.init.Items;
import net.minecraft.item.ItemStack;
import net.minecraftforge.event.RegistryEvent;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fml.client.registry.RenderingRegistry;
import net.minecraftforge.fml.event.lifecycle.FMLClientSetupEvent;
import net.reiga7953.crossforge2.api.Side;
import net.reiga7953.crossforge2.spi.ProjectileBackend;

import java.util.Optional;

/** 飛んでいく弾を、ゲームに登録する。 */
final class ProjectileSupport {
    static final PlatformProjectiles PROJECTILES = new PlatformProjectiles();

    private ProjectileSupport() {
    }

    static Optional<ProjectileBackend> backend() {
        return Optional.of(PROJECTILES);
    }

    static void listen(IEventBus modBus) {
        modBus.addGenericListener(EntityType.class, (RegistryEvent.Register<EntityType<?>> event) ->
                Registration.register(event.getRegistry(), PlatformProjectiles.ID, PROJECTILES.create()));
        if (PlatformEnvironment.side() == Side.CLIENT) {
            Client.listen(modBus);
        }
    }

    /** 専用サーバーでは読み込まれない。 */
    private static final class Client {
        static void listen(IEventBus modBus) {
            modBus.addListener((FMLClientSetupEvent event) -> RenderingRegistry.registerEntityRenderingHandler(CrossForgeProjectile.class, Sprite::new));
        }
    }

    /** バニラの雪玉の描き手に、弾ごとのアイテムを渡す。 */
    private static final class Sprite extends RenderSprite<CrossForgeProjectile> {
        Sprite(RenderManager manager) {
            super(manager, Items.SNOWBALL, Minecraft.getInstance().getItemRenderer());
        }

        @Override
        public ItemStack getStackToRender(CrossForgeProjectile projectile) {
            return projectile.item();
        }
    }
}
