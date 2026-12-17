package net.reiga7953.crossforge.runtime.forge1122;

import net.minecraft.client.renderer.block.model.ModelResourceLocation;
import net.minecraft.item.Item;
import net.minecraftforge.client.event.ModelRegistryEvent;
import net.minecraftforge.client.model.ModelLoader;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.relauncher.Side;
import net.reiga7953.crossforge.runtime.CrossForgeRuntime;

/** クライアント専用。サーバーではこのクラス自体が読み込まれない。 */
@Mod.EventBusSubscriber(value = Side.CLIENT, modid = "crossforge")
public final class ClientEvents {
    private ClientEvents() {
    }

    @SubscribeEvent
    public static void registerModels(ModelRegistryEvent event) {
        for (Item item : ((ForgeBackend) CrossForgeRuntime.get().backend()).items()) {
            ModelLoader.setCustomModelResourceLocation(item, 0, new ModelResourceLocation(item.getRegistryName(), "inventory"));
        }
    }
}
