package net.reiga7953.crossforge2.runtime.platform;

import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.OnDatapackSyncEvent;
import net.minecraftforge.event.server.ServerAboutToStartEvent;

/** 集めた機械のレシピを、共通部に渡す時期。 */
final class RecipeDelivery {
    private RecipeDelivery() {
    }

    /** 1.21.3 からの Forge は、サーバーがデータパックを読んでも TagsUpdatedEvent を出さない。/reload の終わりは、相手を決めずに出る OnDatapackSyncEvent で知る。 */
    static void listen(RecipeFiles recipes) {
        MinecraftForge.EVENT_BUS.addListener((ServerAboutToStartEvent event) -> recipes.deliver(false));
        MinecraftForge.EVENT_BUS.addListener((OnDatapackSyncEvent event) -> {
            if (event.getPlayer() == null) {
                recipes.deliver(true);
            }
        });
    }
}
