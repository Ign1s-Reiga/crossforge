package net.reiga7953.crossforge2.runtime.platform;

import net.minecraft.client.renderer.ItemBlockRenderTypes;
import net.minecraft.client.renderer.RenderType;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fml.event.lifecycle.FMLClientSetupEvent;
import net.minecraftforge.registries.ForgeRegistries;

/** クライアント専用。草花の画像の透明な所を透かす。1.19 からは、生成器がモデルの render_type に書く。 */
final class ClientPlants {
    private ClientPlants() {
    }

    static void listen(IEventBus modBus) {
        // このイベントは MOD ごとに並列に呼ばれるので、メインスレッドに移す
        modBus.addListener((FMLClientSetupEvent event) -> event.enqueueWork(() -> ForgeRegistries.BLOCKS.getValues().stream()
                .filter(block -> block instanceof StateBlock state && state.isPlant())
                .forEach(block -> ItemBlockRenderTypes.setRenderLayer(block, RenderType.cutout()))));
    }
}
