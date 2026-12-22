package net.reiga7953.crossforge2.runtime.neoforge1211;

import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.AbstractPackResources;
import net.minecraft.server.packs.PackLocationInfo;
import net.minecraft.server.packs.PackResources;
import net.minecraft.server.packs.PackSelectionConfig;
import net.minecraft.server.packs.PackType;
import net.minecraft.server.packs.metadata.MetadataSectionSerializer;
import net.minecraft.server.packs.repository.Pack;
import net.minecraft.server.packs.repository.PackCompatibility;
import net.minecraft.server.packs.repository.PackSource;
import net.minecraft.server.packs.resources.IoSupplier;
import net.minecraft.world.flag.FeatureFlagSet;
import net.reiga7953.crossforge2.api.Id;
import net.reiga7953.crossforge2.api.registry.BlockDef;
import org.jetbrains.annotations.Nullable;

import java.io.ByteArrayInputStream;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.TreeMap;
import java.util.stream.Collectors;

/**
 * {@link BlockDef} から組み立てるデータパック。ドロップ、速く掘れる道具、必要な道具の等級はデータで決まる。
 * 共通コードに一度書けば済むように、ここで補う。優先順位は一番下なので、MOD やデータパックのルートテーブルで上書きできる。
 */
final class BlockDataPack extends AbstractPackResources {
    private static final String ID = "crossforge2_blocks";

    private final Map<ResourceLocation, byte[]> files = new TreeMap<>();

    private BlockDataPack(PackLocationInfo location, Map<Id, BlockDef> blocks) {
        super(location);
        blocks.keySet().forEach(id -> put(id.namespace(), "loot_table/blocks/" + id.path(), dropSelf(id)));
        blocks.entrySet().stream()
                .collect(Collectors.groupingBy(entry -> tool(entry.getValue()), TreeMap::new, Collectors.mapping(Map.Entry::getKey, Collectors.toList())))
                .forEach((tool, ids) -> put("minecraft", "tags/block/mineable/" + tool, tag(ids)));
        blocks.entrySet().stream().filter(entry -> entry.getValue().toolTier().isPresent())
                .collect(Collectors.groupingBy(entry -> entry.getValue().toolTier().get().name().toLowerCase(Locale.ROOT), TreeMap::new,
                        Collectors.mapping(Map.Entry::getKey, Collectors.toList())))
                .forEach((tier, ids) -> put("minecraft", "tags/block/needs_" + tier + "_tool", tag(ids)));
    }

    static Pack create(Map<Id, BlockDef> blocks) {
        PackLocationInfo location = new PackLocationInfo(ID, Component.literal("CrossForge 2"), PackSource.BUILT_IN, Optional.empty());
        Pack.ResourcesSupplier supplier = new Pack.ResourcesSupplier() {
            @Override
            public PackResources openPrimary(PackLocationInfo info) {
                return new BlockDataPack(info, blocks);
            }

            @Override
            public PackResources openFull(PackLocationInfo info, Pack.Metadata metadata) {
                return openPrimary(info);
            }
        };
        Pack.Metadata metadata = new Pack.Metadata(
                Component.literal("CrossForge 2"), PackCompatibility.COMPATIBLE, FeatureFlagSet.of(), List.of(), true);
        return new Pack(location, supplier, metadata, new PackSelectionConfig(true, Pack.Position.BOTTOM, true));
    }

    private static String tool(BlockDef def) {
        return def.tool().name().toLowerCase(Locale.ROOT);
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
        files.put(ResourceLocation.fromNamespaceAndPath(namespace, path + ".json"), json.getBytes(StandardCharsets.UTF_8));
    }

    @Override
    public @Nullable IoSupplier<InputStream> getRootResource(String... path) {
        return null;
    }

    @Override
    public @Nullable IoSupplier<InputStream> getResource(PackType type, ResourceLocation location) {
        byte[] content = type == PackType.SERVER_DATA ? files.get(location) : null;
        return content == null ? null : () -> new ByteArrayInputStream(content);
    }

    @Override
    public void listResources(PackType type, String namespace, String directory, ResourceOutput output) {
        files.keySet().stream()
                .filter(file -> file.getNamespace().equals(namespace) && file.getPath().startsWith(directory + "/"))
                .forEach(file -> {
                    IoSupplier<InputStream> resource = getResource(type, file);
                    if (resource != null) {
                        output.accept(file, resource);
                    }
                });
    }

    @Override
    public Set<String> getNamespaces(PackType type) {
        return type == PackType.SERVER_DATA ? files.keySet().stream().map(ResourceLocation::getNamespace).collect(Collectors.toSet()) : Set.of();
    }

    @Override
    public <T> @Nullable T getMetadataSection(MetadataSectionSerializer<T> serializer) {
        return null;
    }

    @Override
    public void close() {
    }
}
