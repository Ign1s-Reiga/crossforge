package net.reiga7953.crossforge2.runtime.forge1194;

import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.PackResources;
import net.minecraft.server.packs.PackType;
import net.minecraft.server.packs.metadata.MetadataSectionSerializer;
import net.minecraft.server.packs.repository.Pack;
import net.minecraft.server.packs.repository.PackSource;
import net.minecraft.server.packs.resources.IoSupplier;
import net.minecraft.world.flag.FeatureFlagSet;
import net.reiga7953.crossforge2.api.Id;
import net.reiga7953.crossforge2.api.registry.BlockDef;

import java.io.ByteArrayInputStream;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.stream.Collectors;

/**
 * {@link BlockDef} から組み立てるデータパック。ドロップ、速く掘れる道具、必要な道具の等級はデータで決まる。
 * 共通コードに一度書けば済むように、ここで補う。優先順位は一番下なので、MOD やデータパックのルートテーブルで上書きできる。
 * 1.19.4 のデータパックは、フォルダの名前が複数形（loot_tables、tags/blocks）。
 */
final class BlockDataPack implements PackResources {
    private static final String ID = "crossforge2_blocks";
    /** 1.19.4 のデータパックの形式の番号。 */
    private static final int DATA_FORMAT = 12;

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
        Pack.Info info = new Pack.Info(title, DATA_FORMAT, DATA_FORMAT, FeatureFlagSet.of(), true);
        return Pack.create(ID, title, true, name -> new BlockDataPack(blocks), info, PackType.SERVER_DATA, Pack.Position.BOTTOM, true,
                PackSource.BUILT_IN);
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
    public IoSupplier<InputStream> getRootResource(String... path) {
        return null;
    }

    @Override
    public IoSupplier<InputStream> getResource(PackType type, ResourceLocation location) {
        byte[] content = type == PackType.SERVER_DATA ? files.get(location) : null;
        return content == null ? null : () -> new ByteArrayInputStream(content);
    }

    @Override
    public void listResources(PackType type, String namespace, String path, ResourceOutput output) {
        files.keySet().stream()
                .filter(file -> type == PackType.SERVER_DATA && file.getNamespace().equals(namespace) && file.getPath().startsWith(path + "/"))
                .forEach(file -> output.accept(file, getResource(type, file)));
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
