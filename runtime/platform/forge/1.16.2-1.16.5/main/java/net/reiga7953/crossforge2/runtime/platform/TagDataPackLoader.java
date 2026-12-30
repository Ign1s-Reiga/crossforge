package net.reiga7953.crossforge2.runtime.platform;

import net.minecraft.resources.IPackNameDecorator;
import net.minecraft.resources.PackCompatibility;
import net.minecraft.resources.ResourcePackInfo;
import net.minecraft.server.MinecraftServer;
import net.minecraft.util.text.StringTextComponent;
import net.minecraftforge.fml.event.server.FMLServerAboutToStartEvent;
import net.reiga7953.crossforge2.runtime.BlockDataFiles;
import net.reiga7953.crossforge2.runtime.CrossForgeRuntime;

import java.util.Collections;

/** {@link TagDataPack} をワールドに足す。 */
final class TagDataPackLoader {
    private TagDataPackLoader() {
    }

    /** この版の Forge には、初めの読み込みの前にデータパックを足すイベントが無い。ワールドを開く前に足し、総称があるときだけ読み直す。 */
    static void onServerAboutToStart(FMLServerAboutToStartEvent event) {
        BlockDataFiles files = CrossForgeRuntime.get().dataFiles(Collections.emptyMap(), "loot_tables", "tags/blocks", "tags/items");
        if (files.namespaces().isEmpty()) {
            return;
        }
        MinecraftServer server = event.getServer();
        StringTextComponent title = new StringTextComponent("CrossForge 2");
        server.getPackRepository().addPackFinder((consumer, factory) -> consumer.accept(new ResourcePackInfo(TagDataPack.ID, true, () -> new TagDataPack(files),
                title, title, PackCompatibility.COMPATIBLE, ResourcePackInfo.Priority.BOTTOM, true, IPackNameDecorator.BUILT_IN)));
        server.getPackRepository().reload();
        server.reloadResources(server.getPackRepository().getSelectedIds()).join();
    }
}
