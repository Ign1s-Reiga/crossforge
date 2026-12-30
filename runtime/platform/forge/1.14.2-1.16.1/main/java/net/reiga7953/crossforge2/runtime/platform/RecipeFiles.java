package net.reiga7953.crossforge2.runtime.platform;

import com.google.common.io.ByteStreams;
import net.minecraft.profiler.IProfiler;
import net.minecraft.resources.IFutureReloadListener;
import net.minecraft.resources.IResource;
import net.minecraft.resources.IResourceManager;
import net.minecraft.util.ResourceLocation;
import net.reiga7953.crossforge2.api.Id;
import net.reiga7953.crossforge2.runtime.CrossForgeRuntime;
import net.reiga7953.crossforge2.spi.RecipeFile;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import java.io.IOException;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.Executor;

/** データパックから機械のレシピを集める。読み込みの途中ではタグがまだ古いので、共通部には {@link #deliver} で渡す。ReloadListener は、1.14.2 ではクライアントにしか無いので使わない。 */
class RecipeFiles implements IFutureReloadListener {
    private static final Logger LOG = LogManager.getLogger("CrossForge");
    private static final String FOLDER = "crossforge2_recipe";
    private static final String SUFFIX = ".json";

    /** 読み込み元のデータパック。型は版で違う。 */
    final Object source;
    private List<RecipeFile> files = Collections.emptyList();

    RecipeFiles(Object source) {
        this.source = source;
    }

    @Override
    public CompletableFuture<Void> reload(IStage stage, IResourceManager manager, IProfiler loading, IProfiler applying, Executor background, Executor game) {
        return CompletableFuture.supplyAsync(() -> read(manager), background).thenCompose(stage::markCompleteAwaitingOthers)
                .thenAcceptAsync(this::apply, game);
    }

    void apply(List<RecipeFile> found) {
        files = found;
    }

    private static List<RecipeFile> read(IResourceManager manager) {
        List<RecipeFile> found = new ArrayList<>();
        int prefix = FOLDER.length() + 1;
        // 条件に渡されるのは、パスではなくファイル名だけ
        for (ResourceLocation location : manager.getAllResourceLocations(FOLDER, name -> name.endsWith(SUFFIX) && name.length() > SUFFIX.length())) {
            String path = location.getPath().substring(prefix, location.getPath().length() - SUFFIX.length());
            boolean fromMod = false;
            byte[] content;
            try (IResource resource = manager.getResource(location)) {
                fromMod = ModPacks.contains(resource.getPackName());
                content = ByteStreams.toByteArray(ByteStreams.limit(resource.getInputStream(), RecipeFile.MAX_SIZE + 1));
            } catch (IOException e) {
                LOG.error("機械のレシピのファイル {} を開けません", location, e);
                // 空のファイルとして渡し、書き方の誤りと同じに扱わせる
                content = new byte[0];
            }
            found.add(new RecipeFile(Id.of(location.getNamespace(), path), fromMod, content));
        }
        return found;
    }

    /**
     * 集めたレシピを共通部に渡す。タグが、読み込んだばかりのデータパックのものに替わったあとで呼ぶ。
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
