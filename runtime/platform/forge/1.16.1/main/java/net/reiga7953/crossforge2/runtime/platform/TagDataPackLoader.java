package net.reiga7953.crossforge2.runtime.platform;

import net.minecraft.resources.IPackFinder;
import net.minecraft.resources.IPackNameDecorator;
import net.minecraft.resources.ResourcePackInfo;
import net.minecraft.resources.data.PackMetadataSection;
import net.minecraft.server.MinecraftServer;
import net.minecraft.util.SharedConstants;
import net.minecraft.util.text.StringTextComponent;
import net.minecraftforge.fml.event.server.FMLServerAboutToStartEvent;
import net.reiga7953.crossforge2.runtime.BlockDataFiles;
import net.reiga7953.crossforge2.runtime.CrossForgeRuntime;

import java.util.Collections;
import java.util.function.Consumer;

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
        PackMetadataSection metadata = new PackMetadataSection(new StringTextComponent("CrossForge 2"), SharedConstants.getVersion().getPackVersion());
        server.getResourcePacks().addPackFinder(new IPackFinder() {
            @Override
            public <T extends ResourcePackInfo> void func_230230_a_(Consumer<T> consumer, ResourcePackInfo.IFactory<T> factory) {
                consumer.accept(factory.create(TagDataPack.ID, true, () -> new TagDataPack(files), new TagDataPack(files), metadata,
                        ResourcePackInfo.Priority.BOTTOM, IPackNameDecorator.field_232626_b_));
            }
        });
        server.getResourcePacks().reloadPacksFromFinders();
        server.func_240780_a_(server.getResourcePacks().func_232621_d_()).join();
    }
}
