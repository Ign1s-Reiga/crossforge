package net.reiga7953.crossforge2.runtime.platform;

import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.DefaultDataComponentsBoundEvent;
import net.neoforged.neoforge.event.server.ServerAboutToStartEvent;
import net.neoforged.neoforge.server.ServerLifecycleHooks;
import net.reiga7953.crossforge2.runtime.CrossForgeRuntime;

/** レシピの結果を調べる時期と、機械のレシピを読み込む時期。 */
final class RecipeCheck {
    private RecipeCheck() {
    }

    /** バニラのアイテムの上限は、サーバーがデータパックを読み込むまで決まらない。 */
    static void listen(IEventBus modBus) {
        NeoForge.EVENT_BUS.addListener(ServerAboutToStartEvent.class, event -> CrossForgeRuntime.get().checkRecipeResults());
        RecipeFiles recipes = new RecipeFiles();
        ReloadListeners.add(recipes);
        NeoForge.EVENT_BUS.addListener(DefaultDataComponentsBoundEvent.class, event -> {
            if (event.getUpdateCause() == DefaultDataComponentsBoundEvent.UpdateCause.SERVER_DATA_LOAD) {
                recipes.deliver(ServerLifecycleHooks.getCurrentServer() != null);
            }
        });
    }
}
