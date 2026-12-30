package net.reiga7953.crossforge2.runtime;

import net.reiga7953.crossforge2.api.Handle;
import net.reiga7953.crossforge2.api.Id;
import net.reiga7953.crossforge2.api.blockentity.BlockEntities;
import net.reiga7953.crossforge2.api.blockentity.BlockEntityDef;
import net.reiga7953.crossforge2.api.blockentity.CrossBlockEntity;
import net.reiga7953.crossforge2.api.blockentity.CrossBlockEntityType;
import net.reiga7953.crossforge2.api.blockentity.ItemStorage;
import net.reiga7953.crossforge2.api.blockentity.SlotsDef;
import net.reiga7953.crossforge2.api.item.CrossItemStack;
import net.reiga7953.crossforge2.api.recipe.MachineIo;
import net.reiga7953.crossforge2.api.recipe.MachineRecipe;
import net.reiga7953.crossforge2.api.recipe.RecipeKind;
import net.reiga7953.crossforge2.api.recipe.RecipeKindDef;
import net.reiga7953.crossforge2.api.recipe.Recipes;
import net.reiga7953.crossforge2.api.registry.BlockDef;
import net.reiga7953.crossforge2.api.registry.BlockMaterial;
import net.reiga7953.crossforge2.api.registry.CrossBlock;
import net.reiga7953.crossforge2.api.registry.Registrar;
import net.reiga7953.crossforge2.api.world.BlockPosition;
import net.reiga7953.crossforge2.runtime.FakeGame.FakeBlock;
import net.reiga7953.crossforge2.spi.RecipeBackend.Smelting;
import net.reiga7953.crossforge2.spi.RecipeFile;
import org.junit.jupiter.api.Test;

import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Random;
import java.util.Set;
import java.util.TreeMap;

import static net.reiga7953.crossforge2.runtime.FakeGame.stack;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** 機械のレシピの読み取り、選び方、完成のさせ方。 */
class MachineRecipeTest {
    /** 枠 0 から 2 が素材、枠 3 と 4 が完成品。 */
    private static final SlotsDef SLOTS = SlotsDef.create("slots", 5).output(3, 4);
    private static final SlotsDef FUEL = SlotsDef.create("fuel", 1);
    private static final MachineIo IO = MachineIo.of(SLOTS);

    private final FakeGame game = new FakeGame();
    private final CrossForgeRuntime runtime = new CrossForgeRuntime(game, false);
    private Handle<CrossBlock> block;
    private Handle<CrossBlockEntityType> type;
    private Handle<RecipeKind> kind;
    private Recipes recipes;
    private final FakeBlock placed = place();
    private final CrossBlockEntity be = type.get().at(game.world, placed.position).get();
    private final ItemStorage items = be.items(SLOTS);

    private FakeBlock place() {
        runtime.initialize("mymod", "2.0", ctx -> {
            recipes = ctx.module(Recipes.class);
            kind = recipes.kind("crusher", RecipeKindDef.create().items(3, 2).integer("energy", 1, 100, 20));
            block = ctx.module(Registrar.class).block("crusher", BlockDef.create(BlockMaterial.METAL));
            type = ctx.module(BlockEntities.class).attach(block, BlockEntityDef.create().items(SLOTS).items(FUEL));
        });
        return game.place(block, BlockPosition.of(0, 0, 0));
    }

    private static RecipeFile file(String name, boolean fromMod, String json) {
        return new RecipeFile(Id.of("mymod", name), fromMod, json.replace('\'', '"').getBytes(StandardCharsets.UTF_8));
    }

    /** 素材と完成品は "iron*2 #ores" のように書く。# はタグ、~ のあとは確率。 */
    private static RecipeFile recipe(String name, String ingredients, String results) {
        return file(name, true, "{'type': 'mymod:crusher', 'ingredients': [" + stacks(ingredients) + "], 'results': [" + stacks(results) + "], 'duration': 40}");
    }

    private static String stacks(String text) {
        List<String> json = new ArrayList<>();
        for (String one : text.split(" ")) {
            String[] chance = one.split("~");
            String[] count = chance[0].split("\\*");
            json.add((count[0].startsWith("#") ? "{'tag': 'c:" + count[0].substring(1) : "{'item': 'test:" + count[0]) + "'"
                    + (count.length > 1 ? ", 'count': " + count[1] : "") + (chance.length > 1 ? ", 'chance': " + chance[1] : "") + "}");
        }
        return String.join(", ", json);
    }

    private Optional<MachineRecipe> find() {
        return kind.get().find(be, IO);
    }

    private String found() {
        return find().map(recipe -> recipe.id().path()).orElse("-");
    }

    private void fill(CrossItemStack... stacks) {
        for (int slot = 0; slot < items.size(); slot++) {
            items.set(slot, slot < stacks.length ? stacks[slot] : stack("none", 0));
        }
    }

    private String contents() {
        List<String> contents = new ArrayList<>();
        for (int slot = 0; slot < items.size(); slot++) {
            contents.add(items.get(slot).toString());
        }
        return String.join(", ", contents);
    }

    // ---- 読み取り

    @Test
    void readsEveryField() {
        runtime.reloadRecipes(List.of(file("full", true, "\uFEFF{\r\n 'type': 'mymod:crusher', 'ingredients': [{'item': 'test:\\u0069ron', 'count': 2}],\n"
                + " 'results': [{'item': 'test:dust', 'count': 3, 'chance': 5e-1}], 'duration': 200, 'energy': 100 }\n"), recipe("plain", "gold", "dust")));
        assertEquals("-", found());
        fill(stack("iron", 2));
        MachineRecipe recipe = find().get();
        assertEquals("mymod:full 200 100", recipe.id() + " " + recipe.duration() + " " + recipe.integer("energy"));
        assertEquals("CF2204", assertThrows(CrossForgeException.class, () -> recipe.integer("heat")).code());
        fill(stack("gold", 1));
        assertEquals(20, find().get().integer("energy"), "書いていなければ既定値");
        assertEquals("mymod:crusher", kind.get().id().toString());
    }

    @Test
    void rejectsBrokenFiles() {
        String good = "{'type': 'mymod:crusher', 'ingredients': [{'item': 'test:iron'}], 'results': [{'item': 'test:dust'}], 'duration': 40}";
        String deep = String.join("", Collections.nCopies(16, "[")) + String.join("", Collections.nCopies(16, "]"));
        String[][] cases = {
                {"", "値が必要"}, {"[]", "最上位"}, {"{", "項目の名前"}, {good + "x", "余分"}, {good.substring(0, good.length() - 1), "'}'"},
                {good.replace("40", "040"), "'}'"}, {good.replace("40", "NaN"), "値が必要"}, {good.replace("40", "+4"), "値が必要"},
                {good.replace("40", "null"), "duration"}, {good.replace("40", "0"), "duration"}, {good.replace("40", "4.0"), "duration"},
                {good.replace("40", "'40'"), "duration"}, {good.replace("40", "99999999999"), "duration"}, {good.replace("40", "99999999999999999999"), "duration"},
                {good.replace(", 'duration': 40", ""), "duration"}, {good.replace("40", "40, 'duration': 41"), "2 つあります"},
                {good.replace("40", "40, // comment"), "項目の名前"}, {good.replace("40", "40,"), "項目の名前"},
                {good.replace("40", "40, 'speed': 1"), "\"speed\" には対応していません"}, {good.replace("40", "40, 'energy': 101"), "1 から 100"},
                {good.replace("40", "40, 'energy': 0"), "1 から 100"}, {good.replace("40", "40, 'energy': true"), "1 から 100"},
                {good.replace("40", "40, 'x': " + deep), "16 段"}, {good.replace("40", "40, 'x': '\n'"), "閉じていません"},
                {good.replace("40", "40, 'x': '\\x'"), "書き方"}, {good.replace("40", "40, 'x': '\\u12'"), "書き方"}, {good.replace("40", "40, 'x"), "閉じていません"},
                {good.replace("mymod:crusher", "mymod:press"), "登録されていません"}, {good.replace("mymod:crusher", "crusher"), "type"},
                {good.replace("[{'item': 'test:iron'}]", "[]"), "素材を 1 つ以上"}, {good.replace("[{'item': 'test:iron'}]", "{}"), "3 個までを"},
                {good.replace("[{'item': 'test:iron'}]", "['test:iron']"), "ingredients の中"},
                {good.replace("[{'item': 'test:iron'}]", "[" + stacks("a b c d") + "]"), "3 個までを"},
                {good.replace("{'item': 'test:dust'}", stacks("a b c")), "2 個までを"},
                {good.replace("'ingredients': [{'item': 'test:iron'}], ", ""), "素材を 1 つ以上"}, {good.replace("{'item': 'test:dust'}", ""), "完成品を 1 つ以上"},
                {good.replace("40", "40, 'fluid_ingredients': [{'fluid': 'minecraft:water', 'amount': 1}]"), "0 個までを"},
                {good.replace("'test:iron'", "'test:iron', 'tag': 'c:ores'"), "どちらか 1 つ"}, {good.replace("{'item': 'test:iron'}", "{}"), "どちらか 1 つ"},
                {good.replace("'item': 'test:iron'", "'any': []"), "1 個から 8 個"}, {good.replace("'item': 'test:iron'", "'any': [" + stacks("a a a a a a a a a") + "]"), "1 個から 8 個"},
                {good.replace("'item': 'test:iron'", "'any': ['test:iron']"), "any の中"}, {good.replace("'item': 'test:iron'", "'any': [{'any': []}]"), "any"},
                {good.replace("'item': 'test:iron'", "'any': [{}]"), "どちらか 1 つ"}, {good.replace("'item': 'test:iron'", "'any': [{'item': 'test:iron', 'count': 2}]"), "count"},
                {good.replace("'item': 'test:iron'", "'item': 'test:iron', 'any': [{'item': 'test:iron'}]"), "一緒に"},
                {good.replace("'item': 'test:iron'", "'any': [{'item': 'test:iron'}, {'item': 'test:missing'}]"), "ありません"},
                {good.replace("'item': 'test:iron'", "'any': [{'item': 'test:iron'}, {'item': 'test:tool'}], 'count': 2"), "1 個まで"},
                {good.replace("'test:iron'", "'test:iron', 'chance': 1"), "chance"}, {good.replace("'item': 'test:dust'", "'tag': 'c:dusts'"), "tag"},
                {good.replace("test:iron", "test:missing"), "ありません"}, {good.replace("test:dust", "test:missing"), "ありません"},
                {good.replace("test:dust", "minecraft:air"), "ありません"}, {good.replace("test:dust", "Test:Dust"), "ID"},
                {good.replace("'test:dust'", "'test:dust', 'count': 65"), "1 から 64"}, {good.replace("'test:dust'", "'test:dust', 'count': 0"), "1 から 64"},
                {good.replace("'test:dust'", "'test:pearl', 'count': 17"), "16 個まで"}, {good.replace("'test:iron'", "'test:tool', 'count': 2"), "1 個まで"},
                {good.replace("'test:dust'", "'test:dust', 'chance': 0"), "chance"}, {good.replace("'test:dust'", "'test:dust', 'chance': 1.01"), "chance"},
                {good.replace("'test:dust'", "'test:dust', 'chance': '1'"), "chance"}, {good.replace("'test:dust'", "'test:dust', 'chance': -0.5"), "chance"},
                {good + String.join("", Collections.nCopies(RecipeFile.MAX_SIZE, " ")), "64 KiB"}};
        fill(stack("iron", 1));
        for (String[] broken : cases) {
            game.warnings.clear();
            runtime.reloadRecipes(List.of(file("good", true, good), file("broken", false, broken[0])));
            assertEquals("good", found(), "ほかのレシピは使える");
            assertEquals(1, game.warnings.size(), broken[0]);
            String warning = game.warnings.get(0);
            assertTrue(warning.startsWith("[CF2401]") && warning.contains("data/mymod/crossforge2_recipe/broken.json") && warning.contains(broken[1]),
                    broken[0] + " -> " + warning);
            CrossForgeException error = assertThrows(CrossForgeException.class, () -> runtime.reloadRecipes(List.of(file("broken", true, broken[0]))));
            assertEquals("CF2401", error.code());
            assertEquals("good", found(), "失敗したら、前のレシピを残す");
        }
        runtime.reloadRecipes(List.of(file("large", true, good + String.join("", Collections.nCopies(RecipeFile.MAX_SIZE - good.length(), " ")))));
        assertEquals("large", found(), "ちょうど 64 KiB なら読む");

        game.warnings.clear();
        runtime.reloadRecipes(List.of(new RecipeFile(Id.of("mymod", "latin"), false, new byte[] {'"', (byte) 0xE9, '"'}),
                file("lines", false, good.replace(", 'results'", ",\n\n'results' 1"))));
        assertTrue(game.warnings.get(0).contains("UTF-8") && game.warnings.get(1).contains("3 行目"), game.warnings.toString());
    }

    @Test
    void reloadsTagsAndRecipes() {
        RecipeFile ore = recipe("ore", "#ores", "dust");
        runtime.reloadRecipes(List.of(ore));
        fill(stack("iron", 1));
        assertEquals("-", found(), "タグが無ければ、どの素材にも合わない");
        assertEquals(List.of(), game.warnings);
        game.tags.put(Id.of("c", "ores"), Set.of(Id.of("test", "iron"), Id.of("test", "gold")));
        runtime.reloadRecipes(List.of(ore));
        assertEquals("ore", found(), "中身が同じでも、読み直したら探し直す");
        fill(stack("gold", 1));
        assertEquals("ore", found());
        runtime.reloadRecipes(List.of());
        assertEquals("-", found());
    }

    // ---- 選び方

    /** 候補がいくつあっても 1 つの素材と数え、どれか 1 つが、必要な個数だけあればよい。 */
    @Test
    void takesAnyCandidate() {
        game.tags.put(Id.of("c", "ores"), Set.of(Id.of("test", "ore"), Id.of("test", "deep_ore")));
        String any = "'ingredients': [{'any': [{'tag': 'c:ores'}, {'tag': 'c:none'}, {'item': 'test:raw'}], 'count': 2}]";
        RecipeFile many = file("z_any", true, "{'type': 'mymod:crusher', " + any + ", 'results': [{'item': 'test:dust'}], 'duration': 40}");
        runtime.reloadRecipes(List.of(many));
        for (String item : List.of("ore", "deep_ore", "raw")) {
            fill(stack(item, 3));
            assertTrue(find().get().finish(), item);
            assertEquals("1 " + item + ", -, -, 1 dust, -", contents());
            assertEquals("-", found(), "個数が足りない");
        }
        fill(stack("ore", 1), stack("raw", 1));
        assertEquals("-", found(), "候補を合わせて数えない");
        runtime.reloadRecipes(List.of(many, recipe("a_one", "raw", "dust"), recipe("b_two", "raw*2 dirt", "dust")));
        fill(stack("raw", 2));
        assertEquals("a_one", found(), "候補の数は、選ぶ順に関係しない");
        fill(stack("raw", 2), stack("dirt", 1));
        assertEquals("b_two", found());
    }

    @Test
    void choosesTheSameRecipeInAnyOrder() {
        List<RecipeFile> files = new ArrayList<>(List.of(recipe("a_one", "iron", "dust"), recipe("z_two", "gold iron", "dust"),
                recipe("b_two", "iron gold", "dust"), recipe("c_two", "iron*3 gold", "dust"), recipe("a_coal", "coal", "dust")));
        Random random = new Random(26);
        for (int i = 0; i < 20; i++) {
            Collections.shuffle(files, random);
            runtime.reloadRecipes(files);
            fill(stack("iron", 5));
            assertEquals("a_one", found());
            fill(stack("gold", 5), stack("iron", 5));
            assertEquals("b_two", found(), "素材の種類が多いもの、同じなら ID の順");
            fill(stack("coal", 1), stack("iron", 5));
            assertEquals("a_coal", found());
            fill(stack("gold", 5));
            assertEquals("-", found());
        }
    }

    @Test
    void neverUsesOneSlotTwice() {
        game.tags.put(Id.of("c", "any"), Set.of(Id.of("test", "iron"), Id.of("test", "gold")));
        runtime.reloadRecipes(List.of(recipe("pair", "#any iron*2", "dust")));
        fill(stack("iron", 64));
        assertEquals("-", found());
        fill(stack("iron", 2), stack("iron", 1));
        assertEquals("pair", found());
        // 1 つ目の素材が枠 0 を取ると 2 つ目が余る並びでも、割り当て直す
        assertTrue(find().get().finish());
        assertEquals("-, -, -, 1 dust, -", contents());
        fill(stack("none", 0), stack("iron", 5), stack("gold", 3));
        assertTrue(find().get().finish());
        assertEquals("-, 3 iron, 2 gold, 1 dust, -", contents());
        fill(stack("iron", 1), stack("iron", 1));
        assertEquals("-", found(), "素材 1 つは、枠 1 つから取る");
        items.set(3, stack("iron", 10));
        assertEquals("-", found(), "完成品の枠は、素材に数えない");
    }

    @Test
    void searchesAgainOnlyAfterAChange() {
        fill(stack("sand", 5));
        game.smelting.put(Id.of("test", "sand"), new Smelting(Id.of("minecraft", "glass"), stack("glass", 1), 200));
        RecipeKind smelting = recipes.smelting();
        for (int i = 0; i < 5; i++) {
            assertTrue(smelting.find(be, IO).get().fits());
        }
        assertEquals(1, game.smeltingCalls);
        fill(stack("dirt", 5));
        for (int i = 0; i < 5; i++) {
            assertEquals(Optional.empty(), smelting.find(be, IO));
        }
        assertEquals(2, game.smeltingCalls, "見つからなかったことも覚える");
        runtime.reloadRecipes(List.of());
        smelting.find(be, IO);
        assertEquals(3, game.smeltingCalls);
        assertEquals(Optional.empty(), smelting.find(be, MachineIo.of(FUEL)));
        assertEquals(3, game.smeltingCalls, "空の枠では聞かない");
    }

    @Test
    void usesFurnaceRecipesAndFuel() {
        game.smelting.put(Id.of("test", "sand"), new Smelting(Id.of("minecraft", "glass"), stack("glass", 1), 0));
        game.burnTimes.put(Id.of("test", "coal"), 1600);
        game.burnTimes.put(Id.of("test", "broken"), -5);
        fill(stack("dirt", 1), stack("sand", 2, "x"));
        MachineRecipe recipe = recipes.smelting().find(be, IO).get();
        assertEquals("minecraft:glass 1", recipe.id() + " " + recipe.duration());
        assertThrows(CrossForgeException.class, () -> recipe.integer("energy"));
        items.set(1, stack("sand", 2, "y"));
        assertFalse(recipe.finish(), "見つけたときとデータが違う");
        items.set(1, stack("sand", 2, "x"));
        assertTrue(recipe.finish());
        assertEquals("1 dirt, 1 sandx, -, 1 glass, -", contents());
        assertEquals(1600, recipes.burnTime(stack("coal", 1)));
        assertEquals(1600, recipes.burnTime(Id.of("test", "coal")));
        for (String item : List.of("test:dirt", "test:broken", "test:missing", "minecraft:air")) {
            assertEquals(0, recipes.burnTime(Id.parse(item)), item);
        }
        assertEquals(0, recipes.burnTime(stack("dirt", 1)) + recipes.burnTime(stack("broken", 1)) + recipes.burnTime(stack("coal", 0)));
        try (EventScope scope = new EventScope(new RuntimeWarnings(game.warnings::add, true))) {
            assertEquals(1600, recipes.burnTime(scope.bind(CrossItemStack.class, stack("coal", 1))));
        }
    }

    @Test
    void rejectsUndeclaredSlotsAndNames() {
        assertEquals("CF2204", assertThrows(CrossForgeException.class,
                () -> kind.get().find(be, MachineIo.of(SlotsDef.create("other", 1)))).code());
        CrossForgeException twice = assertThrows(CrossForgeException.class, () -> new CrossForgeRuntime(game, false).initialize("mymod", "2.0", ctx -> {
            ctx.module(Recipes.class).kind("press", RecipeKindDef.create());
            ctx.module(Recipes.class).kind("press", RecipeKindDef.create());
        }));
        assertEquals("CF2102", twice.code());
    }

    // ---- 完成

    @Test
    void finishesCompletelyOrNotAtAll() {
        runtime.reloadRecipes(List.of(recipe("two", "iron*2 gold", "dust*3 slag*2")));
        fill(stack("iron", 4), stack("gold", 2));
        MachineRecipe recipe = find().get();
        assertTrue(recipe.fits());
        int changes = placed.changes;
        assertTrue(recipe.finish());
        assertEquals("2 iron, 1 gold, -, 3 dust, 2 slag", contents());
        assertEquals(changes + 1, placed.changes, "確定は 1 回");

        items.set(4, stack("slag", 63));
        recipe = find().get();
        assertFalse(recipe.fits());
        changes = placed.changes;
        String before = contents();
        assertFalse(recipe.finish());
        assertEquals(before, contents(), "1 つでも入らなければ、何も変えない");
        assertEquals(changes, placed.changes);

        items.set(4, stack("slag", 62));
        assertTrue(recipe.fits() && recipe.finish(), "同じ窓口でも、いまの中身で調べる");
        assertEquals("-, -, -, 6 dust, 64 slag", contents());
        assertFalse(recipe.finish(), "素材が無くなっている");
        placed.core.removed();
        assertFalse(recipe.finish());
        assertEquals(Optional.empty(), kind.get().find(be, IO));
    }

    @Test
    void fillsSameItemsBeforeEmptySlots() {
        runtime.reloadRecipes(List.of(recipe("one", "iron", "dust*3")));
        fill(stack("iron", 9), stack("none", 0), stack("none", 0), stack("none", 0), stack("dust", 62));
        assertTrue(find().get().finish());
        assertEquals("8 iron, -, -, 1 dust, 64 dust", contents());
        items.set(4, stack("dust", 62, "x"));
        assertTrue(find().get().finish());
        assertEquals("7 iron, -, -, 4 dust, 62 dustx", contents(), "データの違うものには重ねない");
    }

    private String roll(long seed) {
        runtime.seedRecipes(seed);
        StringBuilder made = new StringBuilder();
        for (int i = 0; i < 1000; i++) {
            fill(stack("iron", 1));
            assertTrue(find().get().finish());
            assertEquals(1, items.get(3).count(), "確率 1 のものは必ず入る");
            made.append(items.get(4).count());
        }
        return made.toString();
    }

    @Test
    void chancesFollowTheSeed() {
        runtime.reloadRecipes(List.of(recipe("rare", "iron", "dust nickel~0.1")));
        String first = roll(7953);
        assertEquals(first, roll(7953));
        assertNotEquals(first, roll(7954));
        long rare = first.chars().filter(count -> count == '1').count();
        assertTrue(rare > 60 && rare < 140, "0.1 に近い: " + rare);

        // 当たるかどうかに関係なく、全部が入らなければ始めない
        fill(stack("iron", 1), stack("none", 0), stack("none", 0), stack("dust", 1), stack("slag", 1));
        assertFalse(find().get().fits());
        assertFalse(find().get().finish());
    }

    /** 完成のたびに、素材と完成品がレシピのとおりに動く。 */
    @Test
    void randomOperationsKeepTheRecipeBalanced() {
        runtime.reloadRecipes(List.of(recipe("one", "iron*2", "dust*3"), recipe("two", "iron gold*2", "dust slag*5")));
        Random random = new Random(26);
        int finished = 0;
        int refused = 0;
        for (int step = 0; step < 5000; step++) {
            if (random.nextInt(4) == 0) {
                items.set(random.nextInt(3), stack(Arrays.asList("iron", "gold", "coal").get(random.nextInt(3)), random.nextInt(8)));
            }
            if (random.nextInt(10) == 0) {
                items.set(3 + random.nextInt(2), stack(random.nextBoolean() ? "dust" : "slag", random.nextInt(65)));
            }
            MachineRecipe recipe = find().orElse(null);
            if (recipe == null) {
                continue;
            }
            Map<String, Integer> expected = totals();
            boolean fits = recipe.fits();
            assertEquals(expected, totals(), "調べるだけでは変わらない");
            boolean done = recipe.finish();
            assertEquals(fits, done);
            if (done) {
                boolean one = recipe.id().path().equals("one");
                expected.merge("iron", one ? -2 : -1, Integer::sum);
                expected.merge("gold", one ? 0 : -2, Integer::sum);
                expected.merge("dust", one ? 3 : 1, Integer::sum);
                expected.merge("slag", one ? 0 : 5, Integer::sum);
                finished++;
            } else {
                refused++;
            }
            assertEquals(expected, totals(), "手順 " + step);
        }
        assertTrue(finished > 300 && refused > 300, finished + " " + refused);
    }

    private Map<String, Integer> totals() {
        Map<String, Integer> totals = new TreeMap<>(Map.of("iron", 0, "gold", 0, "coal", 0, "dust", 0, "slag", 0));
        for (int slot = 0; slot < items.size(); slot++) {
            CrossItemStack stack = items.get(slot);
            if (!stack.isEmpty()) {
                totals.merge(stack.itemId().path(), stack.count(), Integer::sum);
            }
        }
        return totals;
    }
}
