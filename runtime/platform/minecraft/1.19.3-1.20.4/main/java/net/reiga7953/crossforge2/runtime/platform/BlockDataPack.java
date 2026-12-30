package net.reiga7953.crossforge2.runtime.platform;

import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.PackResources;
import net.minecraft.server.packs.PackType;
import net.minecraft.server.packs.metadata.MetadataSectionSerializer;
import net.minecraft.server.packs.repository.RepositorySource;
import net.minecraft.server.packs.resources.IoSupplier;
import net.reiga7953.crossforge2.api.Id;
import net.reiga7953.crossforge2.api.registry.BlockDef;
import net.reiga7953.crossforge2.runtime.BlockDataFiles;
import net.reiga7953.crossforge2.runtime.CrossForgeRuntime;

import java.io.ByteArrayInputStream;
import java.io.InputStream;
import java.util.Map;
import java.util.Set;

/** {@link BlockDataFiles} をデータパックとして見せる。優先順位は一番下なので、MOD やデータパックのルートテーブルで上書きできる。 */
record BlockDataPack(BlockDataFiles files) implements PackResources {
    private static final String ID = "crossforge2_blocks";

    static RepositorySource source(Map<Id, BlockDef> blocks) {
        return consumer -> consumer.accept(BlockDataEntry.create(ID, Component.literal("CrossForge 2"),
                () -> new BlockDataPack(CrossForgeRuntime.get().dataFiles(blocks, "loot_tables", "tags/blocks", "tags/items"))));
    }

    @Override
    public IoSupplier<InputStream> getRootResource(String... path) {
        return null;
    }

    @Override
    public IoSupplier<InputStream> getResource(PackType type, ResourceLocation location) {
        byte[] content = type == PackType.SERVER_DATA ? files.get(location.getNamespace(), location.getPath()) : null;
        return content == null ? null : () -> new ByteArrayInputStream(content);
    }

    @Override
    public void listResources(PackType type, String namespace, String path, ResourceOutput output) {
        if (type == PackType.SERVER_DATA) {
            files.list(namespace, path).forEach(file -> output.accept(Locations.of(namespace, file),
                    () -> new ByteArrayInputStream(files.get(namespace, file))));
        }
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
    public String packId() {
        return ID;
    }

    @Override
    public boolean isBuiltin() {
        return true;
    }

    @Override
    public void close() {
    }
}
