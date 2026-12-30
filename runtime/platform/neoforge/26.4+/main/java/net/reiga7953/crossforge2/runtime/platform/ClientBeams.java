package net.reiga7953.crossforge2.runtime.platform;

import net.minecraft.client.core.registries.ClientRegistries;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.RegisterEvent;

/** クライアント専用。光線を出す種類にだけ、描画を登録する。 */
final class ClientBeams {
    private ClientBeams() {
    }

    /** 描画のレジストリは、ブロックエンティティの種類と同じ ID で引かれる。 */
    static void listen(IEventBus modBus, PlatformBlockEntities blockEntities) {
        modBus.addListener((RegisterEvent event) -> event.register(ClientRegistries.BLOCK_ENTITY_RENDERER, helper -> blockEntities.kinds.forEach((id, kind) -> {
            if (kind.factory.hasBeams()) {
                helper.register(Locations.of(id), new BeamRendererFactory());
            }
        })));
    }
}
