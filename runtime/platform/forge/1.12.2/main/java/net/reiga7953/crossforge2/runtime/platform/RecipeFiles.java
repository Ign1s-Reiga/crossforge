package net.reiga7953.crossforge2.runtime.platform;

import com.google.common.io.ByteStreams;
import net.minecraftforge.common.crafting.CraftingHelper;
import net.minecraftforge.fml.common.Loader;
import net.minecraftforge.fml.common.ModContainer;
import net.reiga7953.crossforge2.api.Id;
import net.reiga7953.crossforge2.spi.RecipeFile;

import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** 機械のレシピのファイル。この版にはデータパックが無いので、MOD の JAR から起動時に 1 度だけ読む。 */
final class RecipeFiles {
    private static final Pattern PATH = Pattern.compile("([a-z0-9_.-]+)/crossforge2_recipe/([a-z0-9_./-]+)\\.json");

    private RecipeFiles() {
    }

    /** 同じ ID のものは、あとから読み込まれた MOD のものを使う。 */
    static List<RecipeFile> read() {
        Map<Id, RecipeFile> found = new HashMap<>();
        for (ModContainer mod : Loader.instance().getActiveModList()) {
            CraftingHelper.findFiles(mod, "data", null, (root, file) -> {
                Matcher path = PATH.matcher(root.relativize(file).toString().replace('\\', '/'));
                if (path.matches()) {
                    Id id = Id.of(path.group(1), path.group(2));
                    found.put(id, new RecipeFile(id, true, content(file)));
                }
                return true;
            }, true, true);
        }
        return new ArrayList<>(found.values());
    }

    private static byte[] content(Path file) {
        try (InputStream in = Files.newInputStream(file)) {
            return ByteStreams.toByteArray(ByteStreams.limit(in, RecipeFile.MAX_SIZE + 1));
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }
}
