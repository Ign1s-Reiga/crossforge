package net.reiga7953.crossforge2.runtime.platform;

import net.minecraft.client.core.registries.ClientRegistries;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraftforge.eventbus.api.bus.BusGroup;
import net.minecraftforge.registries.RegisterEvent;

/** クライアント専用。生き物の描画を登録する。 */
final class ClientMobs {
    private ClientMobs() {
    }

    /** 描画のレジストリは、生き物の種類と同じ ID で引かれ、同じ値を 2 度受け付けない。kind を使うラムダなので、種類ごとに別のものになる。 */
    static void listen(BusGroup modBus, PlatformMobs mobs) {
        RegisterEvent.getBus(modBus).addListener(event -> event.register(ClientRegistries.ENTITY_RENDERER, helper -> mobs.kinds.forEach((id, kind) ->
                helper.register(Locations.of(id), (EntityRendererProvider<CrossForgeMob>) context -> new CrossForgeMobRenderer(context, kind.factory)))));
    }
}
