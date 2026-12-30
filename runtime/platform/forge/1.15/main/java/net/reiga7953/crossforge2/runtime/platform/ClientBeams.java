package net.reiga7953.crossforge2.runtime.platform;

import net.minecraft.client.renderer.tileentity.TileEntityRendererDispatcher;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fml.DeferredWorkQueue;
import net.minecraftforge.fml.client.registry.ClientRegistry;
import net.minecraftforge.fml.event.lifecycle.FMLClientSetupEvent;

/** クライアント専用。光線を出す種類にだけ、描画を登録する。 */
final class ClientBeams {
    private ClientBeams() {
    }

    /** このイベントは MOD ごとに並列に呼ばれるので、メインスレッドに移す。 */
    static void listen(IEventBus modBus, PlatformBlockEntities blockEntities) {
        modBus.addListener((FMLClientSetupEvent event) -> DeferredWorkQueue.runLater(() -> blockEntities.kinds.values().stream()
                .filter(kind -> kind.factory.hasBeams()).forEach(kind -> ClientRegistry.bindTileEntityRenderer(kind.type, new BeamRenderer(TileEntityRendererDispatcher.instance)))));
    }
}
