package net.reiga7953.crossforge2.runtime.platform;

import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.RenderTypeLookup;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fml.DeferredWorkQueue;
import net.minecraftforge.fml.event.lifecycle.FMLClientSetupEvent;
import net.minecraftforge.registries.ForgeRegistries;

/** クライアント専用。草花の画像の透明な所を透かす。 */
final class ClientPlants {
    private ClientPlants() {
    }

    static void listen(IEventBus modBus) {
        // このイベントは MOD ごとに並列に呼ばれるので、メインスレッドに移す
        modBus.addListener((FMLClientSetupEvent event) -> DeferredWorkQueue.runLater(() -> ForgeRegistries.BLOCKS.getValues().stream()
                .filter(block -> block instanceof StateBlock && ((StateBlock) block).isPlant())
                .forEach(block -> RenderTypeLookup.setRenderLayer(block, RenderType.getCutout()))));
    }
}
