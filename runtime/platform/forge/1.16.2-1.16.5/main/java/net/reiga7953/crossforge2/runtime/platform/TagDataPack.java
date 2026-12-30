package net.reiga7953.crossforge2.runtime.platform;

import net.minecraft.resources.IResourcePack;
import net.minecraft.resources.ResourcePackType;
import net.minecraft.resources.data.IMetadataSectionSerializer;
import net.minecraft.util.ResourceLocation;
import net.reiga7953.crossforge2.runtime.BlockDataFiles;

import java.io.ByteArrayInputStream;
import java.io.FileNotFoundException;
import java.io.InputStream;
import java.util.Collection;
import java.util.Collections;
import java.util.Set;
import java.util.function.Predicate;
import java.util.stream.Collectors;

/** MOD が付けた総称のデータパック。ルートテーブルと道具は、この版ではブロックのクラスが決めるので入れない。 */
final class TagDataPack implements IResourcePack {
    static final String ID = "crossforge2_tags";

    private final BlockDataFiles files;

    TagDataPack(BlockDataFiles files) {
        this.files = files;
    }

    @Override
    public InputStream getRootResource(String name) throws FileNotFoundException {
        throw new FileNotFoundException(name);
    }

    @Override
    public InputStream getResource(ResourcePackType type, ResourceLocation location) throws FileNotFoundException {
        if (!hasResource(type, location)) {
            throw new FileNotFoundException(location.toString());
        }
        return new ByteArrayInputStream(files.get(location.getNamespace(), location.getPath()));
    }

    /** 1.14.4 まで。1.15 からは下の形。 */
    public Collection<ResourceLocation> getResources(ResourcePackType type, String path, int depth, Predicate<String> filter) {
        return getNamespaces(type).stream().flatMap(namespace -> getResources(type, namespace, path, depth, filter).stream()).collect(Collectors.toList());
    }

    public Collection<ResourceLocation> getResources(ResourcePackType type, String namespace, String path, int depth, Predicate<String> filter) {
        return type != ResourcePackType.SERVER_DATA ? Collections.emptyList()
                : files.list(namespace, path).stream().filter(file -> filter.test(file.substring(file.lastIndexOf('/') + 1)))
                        .map(file -> new ResourceLocation(namespace, file)).collect(Collectors.toList());
    }

    @Override
    public boolean hasResource(ResourcePackType type, ResourceLocation location) {
        return type == ResourcePackType.SERVER_DATA && files.get(location.getNamespace(), location.getPath()) != null;
    }

    @Override
    public Set<String> getNamespaces(ResourcePackType type) {
        return type == ResourcePackType.SERVER_DATA ? files.namespaces() : Collections.emptySet();
    }

    @Override
    public <T> T getMetadataSection(IMetadataSectionSerializer<T> serializer) {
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
