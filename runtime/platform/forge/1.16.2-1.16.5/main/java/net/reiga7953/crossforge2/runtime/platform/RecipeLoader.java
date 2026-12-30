package net.reiga7953.crossforge2.runtime.platform;

import net.minecraft.resources.DataPackRegistries;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.AddReloadListenerEvent;
import net.minecraftforge.event.TagsUpdatedEvent;
import net.minecraftforge.fml.server.ServerLifecycleHooks;

/** 機械のレシピを読み込む時期。 */
final class RecipeLoader {
    /** 最後に読み込みを始めたデータパックのもの。共通部に渡したら null に戻す。 */
    private static RecipeFiles recipes;

    private RecipeLoader() {
    }

    static void listen() {
        MinecraftForge.EVENT_BUS.addListener((AddReloadListenerEvent event) -> {
            recipes = new RecipeFiles(event.getDataPackRegistries());
            event.addListener(recipes);
        });
        // クライアントにタグが届いたときにも起きるので、読み込んだデータパックのタグかを確かめる。
        // 1 回の読み込みで VanillaTagTypes、CustomTagTypes の順に起きる。1.16.2 では、後のほうが起きない
        MinecraftForge.EVENT_BUS.addListener((TagsUpdatedEvent event) -> {
            RecipeFiles loaded = recipes;
            if (loaded != null && ((DataPackRegistries) loaded.source).getTags() == event.getTagManager()) {
                recipes = null;
                loaded.deliver(ServerLifecycleHooks.getCurrentServer() != null);
            }
        });
    }
}
