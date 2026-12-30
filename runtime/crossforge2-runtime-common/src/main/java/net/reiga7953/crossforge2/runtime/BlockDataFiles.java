package net.reiga7953.crossforge2.runtime;

import net.reiga7953.crossforge2.api.Id;
import net.reiga7953.crossforge2.api.registry.BlockDef;
import net.reiga7953.crossforge2.api.registry.BlockMaterial;

import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;

/**
 * {@link BlockDef} から組み立てるデータパックの中身。ドロップ、速く掘れる道具、必要な道具の等級、素材の総称はデータで決まる。
 * 共通コードに一度書けば済むように、ここで補う。フォルダの名前だけがターゲットで違い、パックとして見せるのは backend が受け持つ。
 */
public final class BlockDataFiles {
    /** 名前空間 → パス → 中身。 */
    private final Map<String, Map<String, byte[]>> files = new TreeMap<>();

    /**
     * @param blockGroups 総称のタグと、付いているブロック
     * @param itemGroups  総称のタグと、付いているアイテム
     * @param lootTables  ルートテーブルのフォルダ
     * @param blockTags   ブロックのタグのフォルダ
     * @param itemTags    アイテムのタグのフォルダ
     */
    BlockDataFiles(Map<Id, BlockDef> blocks, Map<String, List<Id>> blockGroups, Map<String, List<Id>> itemGroups,
                   String lootTables, String blockTags, String itemTags) {
        Map<String, List<Id>> tags = new TreeMap<>();
        blocks.forEach((id, def) -> {
            if (def.hasItem()) {
                put(id.namespace(), lootTables + "/blocks/" + id.path(), dropSelf(id));
            }
            if (hasTool(def)) {
                tags.computeIfAbsent("mineable/" + lower(def.tool()), tag -> new ArrayList<>()).add(id);
            }
            def.toolTier().ifPresent(tier -> tags.computeIfAbsent("needs_" + lower(tier) + "_tool", tag -> new ArrayList<>()).add(id));
        });
        tags.forEach((tag, ids) -> put("minecraft", blockTags + "/" + tag, values(ids)));
        blockGroups.forEach((tag, ids) -> put(Id.parse(tag).namespace(), blockTags + "/" + Id.parse(tag).path(), values(ids)));
        itemGroups.forEach((tag, ids) -> put(Id.parse(tag).namespace(), itemTags + "/" + Id.parse(tag).path(), values(ids)));
    }

    /** 速く掘れる道具があるか。すぐ壊れて、道具が無くても採れる草花には無い。バニラの花と同じ。 */
    public static boolean hasTool(BlockDef def) {
        return def.material() != BlockMaterial.PLANT || def.hardness() > 0 || def.requiresTool();
    }

    /** 草花に、水に流されるブロックのタグを付ける。26.3 からは、流されるかがこのタグだけで決まる。 */
    public BlockDataFiles washPlantsAway(Map<Id, BlockDef> blocks) {
        List<Id> plants = blocks.keySet().stream().filter(id -> blocks.get(id).material() == BlockMaterial.PLANT).sorted(Comparator.comparing(Id::toString)).toList();
        if (!plants.isEmpty()) {
            put("minecraft", "tags/block/washed_away_by_fluids", values(plants));
        }
        return this;
    }

    /** @param id 名前空間と、{@code .json} を除いたパス */
    void add(Id id, String json) {
        put(id.namespace(), id.path(), json);
    }

    public Set<String> namespaces() {
        return files.keySet();
    }

    /** @return 無ければ null */
    public byte[] get(String namespace, String path) {
        return files.getOrDefault(namespace, Map.of()).get(path);
    }

    /** フォルダの下にあるファイルのパス。 */
    public List<String> list(String namespace, String directory) {
        return files.getOrDefault(namespace, Map.of()).keySet().stream().filter(path -> path.startsWith(directory + "/")).toList();
    }

    private static String lower(Enum<?> value) {
        return value.name().toLowerCase(Locale.ROOT);
    }

    // ID は小文字、数字、アンダースコア、スラッシュだけなので、そのまま JSON に埋め込める
    private static String dropSelf(Id id) {
        return """
                {"type": "minecraft:block", "pools": [{"rolls": 1.0,
                  "conditions": [{"condition": "minecraft:survives_explosion"}],
                  "entries": [{"type": "minecraft:item", "name": "%s"}]}]}
                """.formatted(id);
    }

    private static String values(List<Id> ids) {
        return "{\"values\": [\"" + String.join("\", \"", ids.stream().map(Id::toString).toList()) + "\"]}";
    }

    private void put(String namespace, String path, String json) {
        files.computeIfAbsent(namespace, key -> new TreeMap<>()).put(path + ".json", json.getBytes(StandardCharsets.UTF_8));
    }
}
