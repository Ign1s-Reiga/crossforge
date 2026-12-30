package net.reiga7953.crossforge2.runtime.platform;

import net.minecraft.resources.IPackFinder;
import net.minecraft.resources.ResourcePackInfo;
import net.minecraft.resources.data.PackMetadataSection;
import net.minecraft.util.SharedConstants;
import net.minecraft.util.text.StringTextComponent;
import net.minecraftforge.fml.event.server.FMLServerAboutToStartEvent;
import net.reiga7953.crossforge2.runtime.BlockDataFiles;
import net.reiga7953.crossforge2.runtime.CrossForgeRuntime;

import java.util.Collections;
import java.util.Map;

/** {@link TagDataPack} をワールドに足す。 */
final class TagDataPackLoader {
    private TagDataPackLoader() {
    }

    /** 1.15.2 までは、このイベントのあとで、初めの読み込みが始まる。 */
    static void onServerAboutToStart(FMLServerAboutToStartEvent event) {
        BlockDataFiles files = CrossForgeRuntime.get().dataFiles(Collections.emptyMap(), "loot_tables", "tags/blocks", "tags/items");
        if (files.namespaces().isEmpty()) {
            return;
        }
        PackMetadataSection metadata = new PackMetadataSection(new StringTextComponent("CrossForge 2"), SharedConstants.getVersion().getPackVersion());
        event.getServer().getResourcePacks().addPackFinder(new IPackFinder() {
            @Override
            public <T extends ResourcePackInfo> void addPackInfosToMap(Map<String, T> packs, ResourcePackInfo.IFactory<T> factory) {
                packs.put(TagDataPack.ID, factory.create(TagDataPack.ID, true, () -> new TagDataPack(files), new TagDataPack(files), metadata,
                        ResourcePackInfo.Priority.BOTTOM));
            }
        });
    }
}
