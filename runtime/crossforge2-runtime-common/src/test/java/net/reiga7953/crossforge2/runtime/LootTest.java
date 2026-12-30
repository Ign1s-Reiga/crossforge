package net.reiga7953.crossforge2.runtime;

import net.reiga7953.crossforge2.api.Id;
import net.reiga7953.crossforge2.api.loot.Loot;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Random;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;

/** チェストの戦利品に足す処理。 */
class LootTest {
    private static final Id CHEST = Id.of("minecraft", "chests/simple_dungeon");

    private final FakeGame game = new FakeGame();
    private final CrossForgeRuntime runtime = new CrossForgeRuntime(game, false);

    @Test
    void addsToChestsOnly() {
        List<String> tables = new ArrayList<>();
        runtime.initialize("examplemod", "2.0", ctx -> {
            Loot loot = ctx.module(Loot.class);
            loot.onChestLoot(chest -> {
                tables.add(chest.table() + " " + chest.random().nextInt(100));
                chest.add(FakeGame.stack("gold", 2));
                assertThrows(IllegalStateException.class, () -> chest.add(FakeGame.stack("iron", 1)));
            });
            loot.onChestLoot(chest -> { });
            loot.onChestLoot(chest -> chest.add(FakeGame.stack("air", 0)));
        });
        runtime.freeze();
        assertEquals("[2 gold]", game.loot.chest(CHEST, 5).toString());
        assertEquals("[]", game.loot.chest(Id.of("minecraft", "gameplay/fishing"), 5).toString());
        assertEquals(List.of(CHEST + " " + new Random(5).nextInt(100)), tables);
        assertNotNull(runtime.dataFiles(Map.of(), "loot_table", "tags/block", "tags/item").get("crossforge2", "loot_modifiers/chest_loot.json"));
    }

    @Test
    void doesNothingWithoutAMod() {
        runtime.initialize("examplemod", "2.0", ctx -> ctx.module(Loot.class));
        runtime.freeze();
        assertNull(game.loot);
        assertNull(runtime.dataFiles(Map.of(), "loot_table", "tags/block", "tags/item").get("crossforge2", "loot_modifiers/chest_loot.json"));
    }
}
