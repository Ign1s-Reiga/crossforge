package net.reiga7953.crossforge2.runtime.platform;

import net.minecraft.resources.IResourceManager;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.fml.event.server.FMLServerAboutToStartEvent;
import net.minecraftforge.fml.event.server.FMLServerStartingEvent;

/** 機械のレシピを読み込む時期。この版の読み直しは 1 つずつ順に反映され、タグはバニラが先に済ませている。 */
final class RecipeLoader extends RecipeFiles {
    private boolean started;
    /** ゲームは読み込みで投げた例外をログに書くだけなので、あとで投げ直す。 */
    private RuntimeException failure;

    private RecipeLoader() {
    }

    static void listen() {
        MinecraftForge.EVENT_BUS.addListener((FMLServerAboutToStartEvent event) -> {
            RecipeLoader loader = new RecipeLoader();
            // 足したときに、まだ空のデータパックで 1 回呼ばれる。中身は、このあとの読み込みで届く
            event.getServer().getResourceManager().addReloadListener(loader);
            current = loader;
        });
        MinecraftForge.EVENT_BUS.addListener((FMLServerStartingEvent event) -> {
            current.started = true;
            if (current.failure != null) {
                throw current.failure;
            }
        });
    }

    /** いま動いているか、始まろうとしているサーバーのもの。 */
    private static RecipeLoader current;

    @Override
    public void onResourceManagerReload(IResourceManager manager) {
        super.onResourceManagerReload(manager);
        // 空のデータパックで呼ばれた回の「値の表が無い」を、残さない
        failure = null;
        try {
            deliver(started);
        } catch (RuntimeException e) {
            failure = e;
        }
    }
}
