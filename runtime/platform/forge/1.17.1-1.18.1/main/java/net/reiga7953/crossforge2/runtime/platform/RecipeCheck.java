package net.reiga7953.crossforge2.runtime.platform;

import net.minecraft.server.ServerResources;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.AddReloadListenerEvent;
import net.minecraftforge.event.TagsUpdatedEvent;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fml.event.lifecycle.FMLCommonSetupEvent;
import net.reiga7953.crossforge2.runtime.CrossForgeRuntime;

/** レシピの結果を調べる時期と、機械のレシピを読み込む時期。 */
final class RecipeCheck {
    /** 最後に読み込みを始めたデータパック。機械のレシピを共通部に渡したら null に戻す。 */
    private static ServerResources loading;

    private RecipeCheck() {
    }

    /** アイテムの上限は登録の時点で決まるので、ゲームの読み込み中に調べられる。失敗は読み込みのエラーとして出る。 */
    static void listen(IEventBus modBus) {
        modBus.addListener((FMLCommonSetupEvent event) -> CrossForgeRuntime.get().checkRecipeResults());
        RecipeFiles recipes = new RecipeFiles();
        MinecraftForge.EVENT_BUS.addListener((AddReloadListenerEvent event) -> {
            loading = event.getDataPackRegistries();
            event.addListener(recipes);
        });
        // クライアントにタグが届いたときにも起きるので、読み込んだデータパックのタグかを確かめる
        MinecraftForge.EVENT_BUS.addListener((TagsUpdatedEvent event) -> {
            if (loading != null && loading.getTags() == event.getTagManager()) {
                loading = null;
                recipes.deliver(PlatformNetwork.onServerThread());
            }
        });
    }
}
