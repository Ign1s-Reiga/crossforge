package net.reiga7953.crossforge2.runtime.platform;

import net.minecraft.tileentity.TileEntityType;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fml.client.registry.ClientRegistry;
import net.minecraftforge.fml.event.lifecycle.FMLClientSetupEvent;
import net.minecraftforge.fml.DeferredWorkQueue;

import java.util.Set;
import java.util.stream.Collectors;

/** クライアント専用。光線を出す種類が 1 つでもあれば、描画を登録する。この版の登録は、種類ではなくクラスごと。 */
final class ClientBeams {
    private ClientBeams() {
    }

    /** このイベントは MOD ごとに並列に呼ばれるので、メインスレッドに移す。 */
    static void listen(IEventBus modBus, PlatformBlockEntities blockEntities) {
        modBus.addListener((FMLClientSetupEvent event) -> DeferredWorkQueue.runLater(() -> {
            Set<TileEntityType<?>> types = blockEntities.kinds.values().stream()
                    .filter(kind -> kind.factory.hasBeams()).map(kind -> kind.type).collect(Collectors.toSet());
            if (!types.isEmpty()) {
                ClientRegistry.bindTileEntitySpecialRenderer(CrossForgeBlockEntity.class, new BeamRenderer(types));
            }
        }));
    }
}
