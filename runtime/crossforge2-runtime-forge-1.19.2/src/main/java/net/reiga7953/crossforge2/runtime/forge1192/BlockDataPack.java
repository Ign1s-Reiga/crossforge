package net.reiga7953.crossforge2.runtime.forge1192;

import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.PackResources;
import net.minecraft.server.packs.PackType;
import net.minecraft.server.packs.metadata.MetadataSectionSerializer;
import net.minecraft.server.packs.repository.Pack;
import net.minecraft.server.packs.repository.PackCompatibility;
import net.minecraft.server.packs.repository.PackSource;
import net.reiga7953.crossforge2.api.Id;
import net.reiga7953.crossforge2.api.registry.BlockDef;

import java.io.ByteArrayInputStream;
import java.io.FileNotFoundException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.Collection;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.function.Predicate;
import java.util.stream.Collectors;

/**
 * {@link BlockDef} から組み立てるデータパック。ドロップ、速く掘れる道具、必要な道具の等級はデータで決まる。
 * 共通コードに一度書けば済むように、ここで補う。優先順位は一番下なので、MOD やデータパックのルートテーブルで上書きできる。
 * 1.19.2 のデータパックは、フォルダの名前が複数形（loot_tables、tags/blocks）。
 */
final class BlockDataPack implements PackResources {
    private static final String ID = "crossforge2_blocks";

    private final Map<ResourceLocation, byte[]> files = new TreeMap<>();

    private BlockDataPack(Map<Id, BlockDef> blocks) {
        blocks.keySet().forEach(id -> put(id.namespace(), "loot_tables/blocks/" + id.path(), dropSelf(id)));
        blocks.entrySet().stream()
                .collect(Collectors.groupingBy(entry -> entry.getValue().tool().name().toLowerCase(Locale.ROOT), TreeMap::new,
                        Collectors.mapping(Map.Entry::getKey, Collectors.toList())))
                .forEach((tool, ids) -> put("minecraft", "tags/blocks/mineable/" + tool, tag(ids)));
        blocks.entrySet().stream().filter(entry -> entry.getValue().toolTier().isPresent())
                .collect(Collectors.groupingBy(entry -> entry.getValue().toolTier().get().name().toLowerCase(Locale.ROOT), TreeMap::new,
                        Collectors.mapping(Map.Entry::getKey, Collectors.toList())))
                .forEach((tier, ids) -> put("minecraft", "tags/blocks/needs_" + tier + "_tool", tag(ids)));
    }

    static Pack create(Map<Id, BlockDef> blocks) {
        Component title = Component.literal("CrossForge 2");
        return new Pack(ID, true, () -> new BlockDataPack(blocks), title, title, PackCompatibility.COMPATIBLE, Pack.Position.BOTTOM, true,
                PackSource.BUILT_IN, true);
    }

    // ID は小文字、数字、アンダースコア、スラッシュだけなので、そのまま JSON に埋め込める
    private static String dropSelf(Id id) {
        return """
                {"type": "minecraft:block", "pools": [{"rolls": 1.0,
                  "conditions": [{"condition": "minecraft:survives_explosion"}],
                  "entries": [{"type": "minecraft:item", "name": "%s"}]}]}
                """.formatted(id);
    }

    private static String tag(List<Id> ids) {
        return ids.stream().map(id -> "\"" + id + "\"").collect(Collectors.joining(", ", "{\"values\": [", "]}"));
    }

    private void put(String namespace, String path, String json) {
        files.put(new ResourceLocation(namespace, path + ".json"), json.getBytes(StandardCharsets.UTF_8));
    }

    @Override
    public InputStream getRootResource(String name) throws FileNotFoundException {
        throw new FileNotFoundException(name);
    }

    @Override
    public InputStream getResource(PackType type, ResourceLocation location) throws FileNotFoundException {
        byte[] content = type == PackType.SERVER_DATA ? files.get(location) : null;
        if (content == null) {
            throw new FileNotFoundException(location.toString());
        }
        return new ByteArrayInputStream(content);
    }

    @Override
    public Collection<ResourceLocation> getResources(PackType type, String namespace, String path, Predicate<ResourceLocation> filter) {
        return type != PackType.SERVER_DATA ? List.of() : files.keySet().stream()
                .filter(file -> file.getNamespace().equals(namespace) && file.getPath().startsWith(path + "/") && filter.test(file))
                .toList();
    }

    @Override
    public boolean hasResource(PackType type, ResourceLocation location) {
        return type == PackType.SERVER_DATA && files.containsKey(location);
    }

    @Override
    public Set<String> getNamespaces(PackType type) {
        return type == PackType.SERVER_DATA ? files.keySet().stream().map(ResourceLocation::getNamespace).collect(Collectors.toSet()) : Set.of();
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
