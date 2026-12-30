package net.reiga7953.crossforge2.runtime.platform;

import net.reiga7953.crossforge2.api.Id;
import net.reiga7953.crossforge2.api.registry.BlockDef;
import net.reiga7953.crossforge2.runtime.BlockDataFiles;
import net.reiga7953.crossforge2.runtime.CrossForgeRuntime;

import java.util.Map;

/** データパックのフォルダの名前。1.21 で単数形になった。 */
final class DataFolders {
    private DataFolders() {
    }

    static BlockDataFiles files(Map<Id, BlockDef> blocks) {
        return CrossForgeRuntime.get().dataFiles(blocks, "loot_tables", "tags/blocks", "tags/items");
    }
}
