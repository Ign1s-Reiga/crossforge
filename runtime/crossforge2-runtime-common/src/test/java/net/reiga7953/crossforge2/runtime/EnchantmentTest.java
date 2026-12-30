package net.reiga7953.crossforge2.runtime;

import net.reiga7953.crossforge2.api.Handle;
import net.reiga7953.crossforge2.api.enchantment.CrossEnchantment;
import net.reiga7953.crossforge2.api.enchantment.EnchantmentDef;
import net.reiga7953.crossforge2.api.enchantment.EnchantmentRarity;
import net.reiga7953.crossforge2.api.enchantment.Enchantments;
import net.reiga7953.crossforge2.api.equipment.EquipmentKind;
import net.reiga7953.crossforge2.spi.EnchantmentBackend;
import org.junit.jupiter.api.Test;

import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Map;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** エンチャントの定義の検査と、データパックに書くもの。 */
class EnchantmentTest {
    private final FakeGame game = new FakeGame();
    private final CrossForgeRuntime runtime = new CrossForgeRuntime(game, false);
    private Handle<CrossEnchantment> warm;

    private void register(EnchantmentDef def) {
        runtime.initialize("examplemod", "2.0", ctx -> warm = ctx.module(Enchantments.class).enchantment("fire/warm", def));
    }

    @Test
    void rejectsBrokenDefinitions() {
        for (EnchantmentDef def : List.of(EnchantmentDef.create(), sword().maxLevel(0), sword().maxLevel(6), sword().cost(0, 1), sword().cost(101, 1),
                sword().cost(1, -1), sword().cost(1, 101))) {
            FakeGame other = new FakeGame();
            CrossForgeException error = assertThrows(CrossForgeException.class, () -> new CrossForgeRuntime(other, false).initialize("examplemod", "2.0",
                    ctx -> ctx.module(Enchantments.class).enchantment("warm", def)));
            assertTrue(error.getMessage().contains("CF2112") && error.getMessage().contains("examplemod:warm"), error.getMessage());
            assertTrue(other.enchantments.isEmpty());
        }
    }

    private static EnchantmentDef sword() {
        return EnchantmentDef.create(EquipmentKind.SWORD);
    }

    @Test
    void readsTheLevel() {
        EnchantmentDef def = sword();
        register(def);
        def.maxLevel(5);
        assertEquals(1, game.enchantments.get(warm.id()).maxLevel(), "登録したあとで変えても、変わらない");
        assertEquals(7, warm.get().level(FakeGame.stack("sword", 1, "examplemod:fire/warm=7")));
        assertEquals(0, warm.get().level(FakeGame.stack("sword", 1)));
        assertEquals(0, warm.get().level(FakeGame.stack("sword", 0)));
    }

    /** 1 文字でも誤ると、ワールドが開けなくなる。 */
    @Test
    void writesTheDataPack() {
        register(EnchantmentDef.create(EquipmentKind.PICKAXE, EquipmentKind.HELMET).maxLevel(3).rarity(EnchantmentRarity.RARE).cost(15, 9));
        assertTrue(runtime.hasExtraDataFiles());
        BlockDataFiles files = runtime.dataFiles(Map.of(), "loot_table", "tags/block", "tags/item");
        assertEquals("""
                {"description": {"translate": "enchantment.examplemod.fire.warm"}, "supported_items": "#examplemod:enchantable/fire/warm", "weight": 2, "max_level": 3,
                 "min_cost": {"base": 15, "per_level_above_first": 9}, "max_cost": {"base": 45, "per_level_above_first": 9},
                 "anvil_cost": 4, "slots": ["any"]}
                """, text(files, "examplemod", "enchantment/fire/warm.json"));
        assertEquals("{\"values\": [\"#minecraft:pickaxes\", \"#minecraft:head_armor\"]}", text(files, "examplemod", "tags/item/enchantable/fire/warm.json"));
        assertEquals("{\"values\": [\"examplemod:fire/warm\"]}", text(files, "minecraft", "tags/enchantment/non_treasure.json"));
    }

    @Test
    void writesOnlyWhatTheTargetReads() {
        game.enchantmentFiles = EnchantmentBackend.Files.TAGS;
        register(sword());
        BlockDataFiles files = runtime.dataFiles(Map.of(), "loot_tables", "tags/blocks", "tags/items");
        assertEquals(Set.of("examplemod"), files.namespaces());
        assertEquals("{\"values\": [\"#minecraft:swords\"]}", text(files, "examplemod", "tags/items/enchantable/fire/warm.json"));

        game.enchantmentFiles = EnchantmentBackend.Files.NONE;
        assertTrue(runtime.dataFiles(Map.of(), "loot_tables", "tags/blocks", "tags/items").namespaces().isEmpty());
        FakeGame other = new FakeGame();
        assertTrue(new CrossForgeRuntime(other, false).dataFiles(Map.of(), "loot_table", "tags/block", "tags/item").namespaces().isEmpty(), "エンチャントが無いとき");
    }

    private static String text(BlockDataFiles files, String namespace, String path) {
        return new String(files.get(namespace, path), StandardCharsets.UTF_8);
    }

    @Test
    void ignoresTheOrderOfTheKinds() {
        assertEquals(List.of(EquipmentKind.SWORD, EquipmentKind.BOOTS), List.copyOf(EnchantmentDef.create(EquipmentKind.BOOTS, EquipmentKind.SWORD).kinds()));
    }
}
