package net.reiga7953.crossforge2.runtime.platform;

import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.TextComponent;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.PackResources;
import net.minecraft.server.packs.PackType;
import net.minecraft.server.packs.metadata.MetadataSectionSerializer;
import net.minecraft.server.packs.repository.Pack;
import net.minecraft.server.packs.repository.PackCompatibility;
import net.minecraft.server.packs.repository.PackSource;
import net.minecraft.server.packs.repository.RepositorySource;
import net.reiga7953.crossforge2.api.Id;
import net.reiga7953.crossforge2.api.registry.BlockDef;
import net.reiga7953.crossforge2.runtime.BlockDataFiles;
import net.reiga7953.crossforge2.runtime.CrossForgeRuntime;

import java.io.ByteArrayInputStream;
import java.io.FileNotFoundException;
import java.io.InputStream;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Predicate;

/** {@link BlockDataFiles} をデータパックとして見せる。優先順位は一番下なので、MOD やデータパックのルートテーブルで上書きできる。 */
record BlockDataPack(BlockDataFiles files) implements PackResources {
    private static final String ID = "crossforge2_blocks";

    static RepositorySource source(Map<Id, BlockDef> blocks) {
        Component title = new TextComponent("CrossForge 2");
        return (consumer, constructor) -> consumer.accept(new Pack(ID, true,
                () -> new BlockDataPack(CrossForgeRuntime.get().dataFiles(blocks, "loot_tables", "tags/blocks", "tags/items")), title, title,
                PackCompatibility.COMPATIBLE, Pack.Position.BOTTOM, true, PackSource.BUILT_IN, true));
    }

    @Override
    public InputStream getRootResource(String name) throws FileNotFoundException {
        throw new FileNotFoundException(name);
    }

    @Override
    public InputStream getResource(PackType type, ResourceLocation location) throws FileNotFoundException {
        if (!hasResource(type, location)) {
            throw new FileNotFoundException(location.toString());
        }
        return new ByteArrayInputStream(files.get(location.getNamespace(), location.getPath()));
    }

    /** 条件に渡すのは、パスではなくファイル名だけ。 */
    @Override
    public Collection<ResourceLocation> getResources(PackType type, String namespace, String path, int maxDepth, Predicate<String> filter) {
        return type != PackType.SERVER_DATA ? List.of()
                : files.list(namespace, path).stream().filter(file -> filter.test(file.substring(file.lastIndexOf('/') + 1)))
                        .map(file -> Locations.of(namespace, file)).toList();
    }

    @Override
    public boolean hasResource(PackType type, ResourceLocation location) {
        return type == PackType.SERVER_DATA && files.get(location.getNamespace(), location.getPath()) != null;
    }

    @Override
    public Set<String> getNamespaces(PackType type) {
        return type == PackType.SERVER_DATA ? files.namespaces() : Set.of();
    }

    @Override
    public <T> T getMetadataSection(MetadataSectionSerializer<T> serializer) {
        return null;
    }

    @Override
    public String getName() {
        return ID;
    }

    @Override
    public void close() {
    }
}
