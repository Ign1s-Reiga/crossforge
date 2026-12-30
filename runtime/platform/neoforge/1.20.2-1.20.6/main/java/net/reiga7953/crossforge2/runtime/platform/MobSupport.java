package net.reiga7953.crossforge2.runtime.platform;

import net.minecraft.core.registries.Registries;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import net.neoforged.neoforge.event.entity.EntityAttributeCreationEvent;
import net.neoforged.neoforge.registries.RegisterEvent;
import net.reiga7953.crossforge2.api.Side;
import net.reiga7953.crossforge2.spi.MobBackend;

import java.util.Optional;

/** 独自の生き物を、ゲームに登録する。湧きの配置は、登録が無くても 1.21 より前の NeoForge は ERROR を書かないので、登録しない。 */
final class MobSupport {
    private static final PlatformMobs MOBS = new PlatformMobs();

    private MobSupport() {
    }

    static Optional<MobBackend> backend() {
        return Optional.of(MOBS);
    }

    static void listen(IEventBus modBus) {
        modBus.addListener((RegisterEvent event) -> event.register(Registries.ENTITY_TYPE,
                helper -> MOBS.kinds.forEach((id, kind) -> helper.register(Locations.of(id), kind.create(id)))));
        modBus.addListener((EntityAttributeCreationEvent event) -> MOBS.kinds.values().forEach(kind -> event.put(kind.type, VersionedMob.attributes(kind.factory))));
        if (PlatformEnvironment.side() == Side.CLIENT) {
            Client.listen(modBus);
        }
    }

    /** 専用サーバーでは読み込まれない。 */
    private static final class Client {
        static void listen(IEventBus modBus) {
            modBus.addListener((EntityRenderersEvent.RegisterRenderers event) -> MOBS.kinds.values()
                    .forEach(kind -> event.registerEntityRenderer(kind.type, context -> new CrossForgeMobRenderer(context, kind.factory))));
        }
    }
}
