package net.reiga7953.crossforge2.runtime.platform;

import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.TagsUpdatedEvent;
import net.minecraftforge.server.ServerLifecycleHooks;

/** 集めた機械のレシピを、共通部に渡す時期。 */
final class RecipeDelivery {
    private RecipeDelivery() {
    }

    static void listen(RecipeFiles recipes) {
        MinecraftForge.EVENT_BUS.addListener((TagsUpdatedEvent event) -> {
            if (event.getUpdateCause() == TagsUpdatedEvent.UpdateCause.SERVER_DATA_LOAD) {
                recipes.deliver(ServerLifecycleHooks.getCurrentServer() != null);
            }
        });
    }
}
