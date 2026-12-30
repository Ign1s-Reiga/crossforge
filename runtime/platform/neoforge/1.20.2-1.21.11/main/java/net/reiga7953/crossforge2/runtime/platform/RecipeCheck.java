package net.reiga7953.crossforge2.runtime.platform;

import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.event.lifecycle.FMLCommonSetupEvent;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.TagsUpdatedEvent;
import net.neoforged.neoforge.server.ServerLifecycleHooks;
import net.reiga7953.crossforge2.runtime.CrossForgeRuntime;

/** レシピの結果を調べる時期と、機械のレシピを読み込む時期。 */
final class RecipeCheck {
    private RecipeCheck() {
    }

    /** 1.21.11 まではアイテムの上限が登録の時点で決まるので、ゲームの読み込み中に調べられる。失敗は読み込みのエラーとして出る。 */
    static void listen(IEventBus modBus) {
        modBus.addListener(FMLCommonSetupEvent.class, event -> CrossForgeRuntime.get().checkRecipeResults());
        RecipeFiles recipes = new RecipeFiles();
        ReloadListeners.add(recipes);
        NeoForge.EVENT_BUS.addListener(TagsUpdatedEvent.class, event -> {
            if (event.getUpdateCause() == TagsUpdatedEvent.UpdateCause.SERVER_DATA_LOAD) {
                recipes.deliver(ServerLifecycleHooks.getCurrentServer() != null);
            }
        });
    }
}
