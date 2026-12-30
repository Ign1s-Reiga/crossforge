package net.reiga7953.crossforge2.runtime.platform;

import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.AddReloadListenerEvent;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fml.event.lifecycle.FMLCommonSetupEvent;
import net.reiga7953.crossforge2.runtime.CrossForgeRuntime;

/** レシピの結果を調べる時期と、機械のレシピを読み込む時期。 */
final class RecipeCheck {
    private RecipeCheck() {
    }

    /** アイテムの上限は登録の時点で決まるので、ゲームの読み込み中に調べられる。失敗は読み込みのエラーとして出る。 */
    static void listen(IEventBus modBus) {
        modBus.addListener((FMLCommonSetupEvent event) -> CrossForgeRuntime.get().checkRecipeResults());
        RecipeFiles recipes = new RecipeFiles();
        MinecraftForge.EVENT_BUS.addListener((AddReloadListenerEvent event) -> event.addListener(recipes));
        RecipeDelivery.listen(recipes);
    }
}
