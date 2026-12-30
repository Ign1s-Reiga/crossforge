package net.reiga7953.crossforge2.runtime;

import net.reiga7953.crossforge2.api.Handle;
import net.reiga7953.crossforge2.api.Id;
import net.reiga7953.crossforge2.api.enchantment.CrossEnchantment;
import net.reiga7953.crossforge2.api.enchantment.EnchantmentDef;
import net.reiga7953.crossforge2.api.enchantment.EnchantmentRarity;
import net.reiga7953.crossforge2.api.enchantment.Enchantments;
import net.reiga7953.crossforge2.api.equipment.EquipmentKind;
import net.reiga7953.crossforge2.api.item.CrossItemStack;
import net.reiga7953.crossforge2.spi.EnchantmentBackend;

import java.util.Map;
import java.util.TreeMap;
import java.util.function.Function;
import java.util.stream.Collectors;

/** 1 つの MOD から見た、エンチャントの入口。 */
final class SimpleEnchantments implements Enchantments {
    private final CrossForgeRuntime runtime;
    private final EnchantmentBackend backend;
    private final Function<String, Id> claim;
    /** すべての MOD の定義。 */
    private final Map<Id, EnchantmentDef> all;

    /** @param claim 名前を調べて、ID にする */
    SimpleEnchantments(CrossForgeRuntime runtime, EnchantmentBackend backend, Function<String, Id> claim, Map<Id, EnchantmentDef> all) {
        this.runtime = runtime;
        this.backend = backend;
        this.claim = claim;
        this.all = all;
    }

    @Override
    public Handle<CrossEnchantment> enchantment(String path, EnchantmentDef def) {
        EnchantmentDef copy = def.copy();
        synchronized (runtime) {
            Id id = claim.apply(path);
            check(id, copy);
            all.put(id, copy);
            backend.registerEnchantment(id, copy);
            DeferredHandle<CrossEnchantment> handle = new DeferredHandle<>(id);
            handle.bind(new Enchantment(id, backend));
            return handle;
        }
    }

    private static void check(Id id, EnchantmentDef def) {
        int first = def.cost(1);
        int perLevel = def.cost(2) - first;
        String problem = def.kinds().isEmpty() ? "付けられる装備がありません"
                : def.maxLevel() < 1 || def.maxLevel() > 5 ? "最大の段が 1 から 5 ではありません: " + def.maxLevel()
                : first < 1 || first > 100 || perLevel < 0 || perLevel > 100 ? "費用が範囲の外です: " + first + ", " + perLevel : null;
        if (problem != null) {
            throw new CrossForgeException("CF2112", "エンチャント " + id + " の" + problem,
                    "EnchantmentDef.create に装備を 1 つ以上渡し、maxLevel は 1 から 5、cost は 1 から 100 と 0 から 100 にします");
        }
    }

    private record Enchantment(Id id, EnchantmentBackend backend) implements CrossEnchantment {
        @Override
        public int level(CrossItemStack stack) {
            CrossItemStack raw = (CrossItemStack) EventScope.unwrap(stack);
            return raw.isEmpty() ? 0 : backend.level(id, raw);
        }
    }

    /**
     * データパックに足すファイル。
     *
     * @param itemTags アイテムのタグのフォルダ
     * @return 名前空間と {@code .json} を除いたパス → 中身
     */
    static Map<Id, String> files(EnchantmentBackend.Files kind, Map<Id, EnchantmentDef> all, String itemTags) {
        Map<Id, String> files = new TreeMap<>((a, b) -> a.toString().compareTo(b.toString()));
        if (kind == EnchantmentBackend.Files.NONE || all.isEmpty()) {
            return files;
        }
        all.forEach((id, def) -> {
            files.put(Id.of(id.namespace(), itemTags + "/enchantable/" + id.path()),
                    "{\"values\": [\"" + def.kinds().stream().map(SimpleEnchantments::itemTag).collect(Collectors.joining("\", \"")) + "\"]}");
            if (kind == EnchantmentBackend.Files.ALL) {
                files.put(Id.of(id.namespace(), "enchantment/" + id.path()), json(id, def));
            }
        });
        if (kind == EnchantmentBackend.Files.ALL) {
            // 台、村人の取引、戦利品のタグは、どれもこれを含む
            files.put(Id.of("minecraft", "tags/enchantment/non_treasure"),
                    "{\"values\": [\"" + all.keySet().stream().map(Id::toString).sorted().collect(Collectors.joining("\", \"")) + "\"]}");
        }
        return files;
    }

    private static String itemTag(EquipmentKind kind) {
        switch (kind) {
            case SWORD: return "#minecraft:swords";
            case AXE: return "#minecraft:axes";
            case PICKAXE: return "#minecraft:pickaxes";
            case SHOVEL: return "#minecraft:shovels";
            case HELMET: return "#minecraft:head_armor";
            case CHESTPLATE: return "#minecraft:chest_armor";
            case LEGGINGS: return "#minecraft:leg_armor";
            default: return "#minecraft:foot_armor";
        }
    }

    /** 重みと金床の費用は、バニラの同じ珍しさのものに合わせる。ID は小文字、数字、アンダースコア、スラッシュだけなので、そのまま埋め込める。 */
    private static String json(Id id, EnchantmentDef def) {
        EnchantmentRarity rarity = def.rarity();
        int perLevel = def.cost(2) - def.cost(1);
        return """
                {"description": {"translate": "%s"}, "supported_items": "#%s:enchantable/%s", "weight": %d, "max_level": %d,
                 "min_cost": {"base": %d, "per_level_above_first": %d}, "max_cost": {"base": %d, "per_level_above_first": %d},
                 "anvil_cost": %d, "slots": ["any"]}
                """.formatted(translationKey(id), id.namespace(), id.path(), new int[] {10, 5, 2, 1}[rarity.ordinal()], def.maxLevel(),
                def.cost(1), perLevel, def.cost(1) + 30, perLevel, 1 << rarity.ordinal());
    }

    static String translationKey(Id id) {
        return "enchantment." + id.namespace() + "." + id.path().replace('/', '.');
    }
}
