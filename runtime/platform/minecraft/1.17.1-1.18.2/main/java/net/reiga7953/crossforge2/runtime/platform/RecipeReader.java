package net.reiga7953.crossforge2.runtime.platform;

import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.Resource;
import net.minecraft.server.packs.resources.ResourceManager;
import net.reiga7953.crossforge2.api.Id;
import net.reiga7953.crossforge2.spi.RecipeFile;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;

/** データパックにある、機械のレシピのファイルの読み方。 */
final class RecipeReader {
    private static final Logger LOG = LogManager.getLogger("CrossForge");
    private static final String FOLDER = "crossforge2_recipe";
    private static final String SUFFIX = ".json";

    private RecipeReader() {
    }

    static List<RecipeFile> read(ResourceManager manager) {
        List<RecipeFile> found = new ArrayList<>();
        int prefix = FOLDER.length() + 1;
        // 条件に渡されるのは、パスではなくファイル名だけ
        for (ResourceLocation location : manager.listResources(FOLDER, name -> name.endsWith(SUFFIX) && name.length() > SUFFIX.length())) {
            String path = location.getPath().substring(prefix, location.getPath().length() - SUFFIX.length());
            boolean fromMod = false;
            byte[] content;
            try (Resource resource = manager.getResource(location)) {
                fromMod = ModPacks.contains(resource.getSourceName());
                content = resource.getInputStream().readNBytes(RecipeFile.MAX_SIZE + 1);
            } catch (IOException e) {
                LOG.error("機械のレシピのファイル {} を開けません", location, e);
                // 空のファイルとして渡し、書き方の誤りと同じに扱わせる
                content = new byte[0];
            }
            found.add(new RecipeFile(Id.of(location.getNamespace(), path), fromMod, content));
        }
        return found;
    }
}
