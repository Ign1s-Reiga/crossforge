package net.reiga7953.crossforge2.runtime.platform;

import net.minecraft.server.packs.resources.ResourceManager;
import net.reiga7953.crossforge2.api.Id;
import net.reiga7953.crossforge2.spi.RecipeFile;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.List;

/** データパックにある、機械のレシピのファイルの読み方。 */
final class RecipeReader {
    private static final Logger LOG = LoggerFactory.getLogger("CrossForge");
    private static final String FOLDER = "crossforge2_recipe";
    private static final String SUFFIX = ".json";

    private RecipeReader() {
    }

    static List<RecipeFile> read(ResourceManager manager) {
        List<RecipeFile> found = new ArrayList<>();
        int prefix = FOLDER.length() + 1;
        manager.listResources(FOLDER, id -> id.getPath().endsWith(SUFFIX) && id.getPath().length() > prefix + SUFFIX.length()).forEach((location, resource) -> {
            String path = location.getPath().substring(prefix, location.getPath().length() - SUFFIX.length());
            byte[] content;
            try (InputStream in = resource.open()) {
                content = in.readNBytes(RecipeFile.MAX_SIZE + 1);
            } catch (IOException e) {
                LOG.error("機械のレシピのファイル {} を開けません", location, e);
                // 空のファイルとして渡し、書き方の誤りと同じに扱わせる
                content = new byte[0];
            }
            found.add(new RecipeFile(Id.of(location.getNamespace(), path), ModPacks.contains(resource.sourcePackId()), content));
        });
        return found;
    }
}
