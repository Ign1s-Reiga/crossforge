package net.reiga7953.crossforge2.runtime.platform;

import net.minecraft.entity.EntityType;
import net.minecraftforge.event.RegistryEvent;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fml.client.registry.RenderingRegistry;
import net.minecraftforge.fml.event.lifecycle.FMLClientSetupEvent;
import net.reiga7953.crossforge2.api.Side;
import net.reiga7953.crossforge2.spi.MobBackend;

import java.util.Optional;

/** 独自の生き物を、ゲームに登録する。 */
final class MobSupport {
    private static final PlatformMobs MOBS = new PlatformMobs();

    private MobSupport() {
    }

    static Optional<MobBackend> backend() {
        return Optional.of(MOBS);
    }

    static void listen(IEventBus modBus) {
        modBus.addGenericListener(EntityType.class, (RegistryEvent.Register<EntityType<?>> event) ->
                MOBS.kinds.forEach((id, kind) -> Registration.register(event.getRegistry(), id, kind.create())));
        LoaderHooks.attributes(modBus, MOBS.kinds.values());
        MobSpawns.listen(MOBS.kinds.values());
        if (PlatformEnvironment.side() == Side.CLIENT) {
            Client.listen(modBus);
        }
    }

    /** 専用サーバーでは読み込まれない。 */
    private static final class Client {
        static void listen(IEventBus modBus) {
            modBus.addListener((FMLClientSetupEvent event) -> MOBS.kinds.values()
                    .forEach(kind -> RenderingRegistry.registerEntityRenderingHandler(kind.type, manager -> new CrossForgeMobRenderer(manager, kind.factory))));
        }
    }
}
