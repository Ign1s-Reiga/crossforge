package net.reiga7953.crossforge2.runtime;

import net.reiga7953.crossforge2.api.Id;
import net.reiga7953.crossforge2.api.values.ValueRow;
import net.reiga7953.crossforge2.api.values.ValueTable;
import net.reiga7953.crossforge2.api.values.Values;
import net.reiga7953.crossforge2.spi.RecipeFile;
import org.junit.jupiter.api.Test;

import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Map;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** 値の表の読み取りと引き方。 */
class ValueTableTest {
    private static final String TABLE = "{'type': 'crossforge2:values', 'items': ["
            + "{'name': 'cf:metals', 'tag': 'c:metals', 'values': {'heat': 1}},"
            + "{'name': 'cf:iron', 'any': [{'item': 'test:iron'}, {'item': 'test:steel'}], 'values': {'water': 10000, 'heat': 2}},"
            + "{'name': 'cf:late', 'any': [{'tag': 'c:metals'}, {'item': 'test:late'}], 'values': {}}],"
            + " 'living': [{'name': 'cf:iron', 'values': {'heat': 5}}]}";

    private final FakeGame game = new FakeGame();
    private final CrossForgeRuntime runtime = new CrossForgeRuntime(game, false);
    private ValueTable table;

    ValueTableTest() {
        game.tags.put(Id.of("c", "metals"), Set.of(Id.of("test", "iron"), Id.of("test", "gold")));
        runtime.initialize("mymod", "2.0", ctx -> table = ctx.module(Values.class).table("essence", "heat", "water"));
    }

    private static RecipeFile file(String name, boolean fromMod, String json) {
        return new RecipeFile(Id.of("mymod", name), fromMod, json.replace('\'', '"').getBytes(StandardCharsets.UTF_8));
    }

    private String item(String name) {
        return table.item(game.world, Id.of("test", name)).map(row -> row.name() + " " + row.values()).orElse("-");
    }

    @Test
    void looksUpIdsBeforeTags() {
        assertEquals("-", item("iron"), "読み込む前は空");
        runtime.reloadRecipes(List.of(file("values/essence", true, TABLE)));
        assertEquals("cf:iron {heat=2, water=10000}", item("iron"), "ID の行が、先に書いた総称の行より先");
        assertEquals("cf:iron {heat=2, water=10000}", item("steel"));
        assertEquals("cf:metals {heat=1, water=0}", item("gold"), "総称どうしは、先に書いた行");
        assertEquals("cf:late {heat=0, water=0}", item("late"));
        assertEquals("-", item("other"));
        assertEquals(Map.of("heat", 5, "water", 0), table.living(game.world, Id.of("cf", "iron")).map(ValueRow::values).get());
        assertTrue(table.living(game.world, Id.of("test", "iron")).isEmpty());
        assertEquals("mymod:essence", table.id().toString());
        game.world.client = true;
        assertEquals("-", item("iron"), "クライアント側では、いつも空");
        assertTrue(table.living(game.world, Id.of("cf", "iron")).isEmpty());
    }

    @Test
    void reloadReplacesTheTable() {
        runtime.reloadRecipes(List.of(file("values/essence", true, TABLE)));
        runtime.reloadRecipes(List.of(file("values/essence", false, "{'type': 'crossforge2:values', 'items': [{'name': 'cf:x', 'item': 'test:gold', 'values': {'heat': 9}}]}")));
        assertEquals("- cf:x {heat=9, water=0}", item("iron") + " " + item("gold"));
        assertEquals(List.of(), game.warnings);
    }

    /** データパックの誤りは、その表だけを空にして知らせる。MOD の JAR の誤りと、ファイルの無い表は、読み込みを止める。 */
    @Test
    void reportsBrokenTables() {
        for (String[] change : new String[][] {
                {"'heat': 2", "'heat': -1", "\"heat\" は 0 から 10000"},
                {"'heat': 2", "'cold': 2", "\"cold\""},
                {"'heat': 2", "'heat': 1.5", "\"heat\""},
                {"'cf:late'", "'cf:iron'", "cf:iron が 2 つ"},
                {"'type': 'crossforge2:values'", "'type': 'mymod:values'", "\"type\""},
                {"'living'", "'mobs'", "\"mobs\""},
                {"'test:steel'", "'no:steel!'", "\"item\""}}) {
            String broken = TABLE.replace(change[0], change[1]);
            assertTrue(!broken.equals(TABLE), change[0]);
            game.warnings.clear();
            runtime.reloadRecipes(List.of(file("values/essence", false, broken)));
            assertEquals("-", item("gold"));
            assertEquals(1, game.warnings.size());
            assertTrue(game.warnings.get(0).contains("CF2401") && game.warnings.get(0).contains(change[2]), game.warnings.toString());
            assertEquals("CF2401", assertThrows(CrossForgeException.class, () -> runtime.reloadRecipes(List.of(file("values/essence", true, broken)))).code());
        }
        runtime.reloadRecipes(List.of(file("values/essence", true, TABLE)));
        assertTrue(assertThrows(CrossForgeException.class, () -> runtime.reloadRecipes(List.of())).getMessage().contains("mymod:essence のファイルがありません"));
        assertTrue(assertThrows(CrossForgeException.class, () -> runtime.reloadRecipes(List.of(file("essence", false, "{}"))))
                .getMessage().contains("mymod:essence のファイルがありません"), "同じ名前の機械のレシピは、表のファイルに数えない");
        assertTrue(assertThrows(CrossForgeException.class, () -> runtime.reloadRecipes(List.of(file("values/essence", true, TABLE), file("values/other", true, TABLE))))
                .getMessage().contains("mymod:other は登録されていません"));
        assertEquals("cf:metals {heat=1, water=0}", item("gold"), "止めたら、前の表のまま");
    }

    @Test
    void refusesBrokenNames() {
        for (String[] names : new String[][] {{}, {"a", "a"}, {"A"}, {""}}) {
            assertThrows(IllegalArgumentException.class, () -> new CrossForgeRuntime(game, false)
                    .initialize("other", "2.0", ctx -> ctx.module(Values.class).table("t", names)));
        }
    }
}
