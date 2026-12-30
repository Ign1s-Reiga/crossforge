package net.reiga7953.crossforge2.runtime.platform;

import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.server.packs.resources.SimplePreparableReloadListener;
import net.minecraft.util.profiling.ProfilerFiller;
import net.reiga7953.crossforge2.runtime.CrossForgeRuntime;
import net.reiga7953.crossforge2.spi.RecipeFile;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import java.util.List;

/**
 * データパックから機械のレシピを集める。読み込みの途中では、タグとアイテムごとの重ねられる数がまだ古いので、
 * 共通部には {@link #deliver} で渡す。
 */
final class RecipeFiles extends SimplePreparableReloadListener<List<RecipeFile>> {
    private static final Logger LOG = LogManager.getLogger("CrossForge");

    private List<RecipeFile> files = List.of();

    @Override
    protected List<RecipeFile> prepare(ResourceManager manager, ProfilerFiller profiler) {
        return RecipeReader.read(manager);
    }

    @Override
    protected void apply(List<RecipeFile> found, ResourceManager manager, ProfilerFiller profiler) {
        files = found;
    }

    /**
     * 集めたレシピを共通部に渡す。タグと重ねられる数が、読み込んだばかりのデータパックのものに替わったあとで呼ぶ。
     *
     * @param serverRunning /reload なら true。ワールドを開くときは false で、MOD のレシピに誤りがあれば例外を投げて止める
     */
    void deliver(boolean serverRunning) {
        try {
            CrossForgeRuntime.get().reloadRecipes(files);
        } catch (RuntimeException e) {
            if (!serverRunning) {
                throw e;
            }
            // ここで投げると /reload が半分で終わり、新しいタグとバニラのレシピがクライアントに届かなくなる
            LOG.error("機械のレシピを読み直せないので、前のレシピを使い続けます: {}", e.getMessage());
        }
    }
}
