package net.reiga7953.crossforge2.runtime.platform;

import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.AbstractPackResources;
import net.minecraft.server.packs.PackLocationInfo;
import net.minecraft.server.packs.PackType;
import net.minecraft.server.packs.metadata.MetadataSectionSerializer;
import net.minecraft.server.packs.resources.IoSupplier;
import net.reiga7953.crossforge2.runtime.BlockDataFiles;

import java.io.ByteArrayInputStream;
import java.io.InputStream;
import java.util.Set;

/** {@link BlockDataPack} の中身を読む窓口。 */
final class BlockDataResources extends AbstractPackResources {
    private final BlockDataFiles files;

    BlockDataResources(PackLocationInfo location, BlockDataFiles files) {
        super(location);
        this.files = files;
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
    public void listResources(PackType type, String namespace, String directory, ResourceOutput output) {
        if (type == PackType.SERVER_DATA) {
            files.list(namespace, directory).forEach(file -> output.accept(Locations.of(namespace, file),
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
    public void close() {
    }
}
