package net.reiga7953.crossforge2.runtime;

import net.reiga7953.crossforge2.api.Id;
import net.reiga7953.crossforge2.api.item.CrossItemStack;
import net.reiga7953.crossforge2.api.recipe.RecipeKindDef;
import net.reiga7953.crossforge2.api.values.ValueRow;
import net.reiga7953.crossforge2.runtime.Recipe.FluidIngredient;
import net.reiga7953.crossforge2.runtime.Recipe.FluidResult;
import net.reiga7953.crossforge2.runtime.Recipe.Ingredient;
import net.reiga7953.crossforge2.runtime.Recipe.Result;
import net.reiga7953.crossforge2.runtime.SimpleValueTable.Rows;
import net.reiga7953.crossforge2.spi.RecipeBackend;
import net.reiga7953.crossforge2.spi.RecipeFile;
import net.reiga7953.crossforge2.spi.StackBackend;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/** データパックを 1 回読み込んだときの、すべての機械のレシピと値の表。作ったあとは変わらない。 */
final class RecipeTable {
    static final RecipeTable EMPTY = new RecipeTable();

    /** 種類と、1 つ目の素材に使えるアイテムごとに、選ぶ順に並べたレシピ。 */
    private final Map<Id, Map<Id, List<Recipe>>> index = new HashMap<>();
    /** 種類ごとの、アイテムの素材が無いレシピ。選ぶ順に並べる。 */
    private final Map<Id, List<Recipe>> withoutItems = new HashMap<>();

    private final Map<Id, Rows> values = new HashMap<>();

    private RecipeTable() {
    }

    /** 登録した値の表の中身。 */
    Rows values(Id table) {
        return values.getOrDefault(table, SimpleValueTable.EMPTY);
    }

    /** 当てはまるレシピのうち、選ぶ順で最初のもの。無ければ null。 */
    Recipe find(Id kind, MachineSlots slots) {
        Map<Id, List<Recipe>> recipes = index.getOrDefault(kind, Collections.emptyMap());
        Recipe best = first(withoutItems.getOrDefault(kind, Collections.emptyList()), slots, null);
        for (CrossItemStack input : slots.inputs()) {
            best = first(recipes.getOrDefault(input.itemId(), Collections.emptyList()), slots, best);
        }
        return best;
    }

    /** @param best これより先に選ぶものだけを探す。無ければ null */
    private static Recipe first(List<Recipe> recipes, MachineSlots slots, Recipe best) {
        for (Recipe recipe : recipes) {
            if (best != null && Recipe.ORDER.compare(recipe, best) >= 0) {
                break;
            }
            if (recipe.match(slots) != null) {
                return recipe;
            }
        }
        return best;
    }

    /** 読み取りと検査。サーバーの管理者が書いたファイルも読むので、内容を信用しない。 */
    static final class Reader {
        private static final int MAX_CANDIDATES = 8;
        /** 値の表の 1 行に書ける候補の数。1.12.2 で ID を分け合うブロックを、1 行にまとめられる数にする。 */
        private static final int MAX_ROW_CANDIDATES = 16;
        private static final int MAX_VALUE = 10_000;
        private static final String VALUES = "crossforge2:values";
        /** 値の表のファイルを置くフォルダ。 */
        private static final String VALUES_FOLDER = "values/";
        private static final Set<String> COMMON = Set.of("type", "ingredients", "results", "fluid_ingredients", "fluid_results", "duration");

        /** @param first 1 つ目の素材に使えるアイテム。アイテムの素材が無ければ null */
        private record Read(Id kind, Set<Id> first, Recipe recipe) {
        }

        private final Map<Id, RecipeKindDef> kinds;
        private final Map<Id, List<String>> tables;
        private final RecipeBackend backend;
        private final StackBackend stacks;
        private final FluidTable fluids;

        /** @param tables 登録した値の表と、行に書いてよい値の名前 */
        Reader(Map<Id, RecipeKindDef> kinds, Map<Id, List<String>> tables, RecipeBackend backend, StackBackend stacks, FluidTable fluids) {
            this.kinds = kinds;
            this.tables = tables;
            this.backend = backend;
            this.stacks = stacks;
            this.fluids = fluids;
        }

        /** MOD の JAR の中のファイルを読めなければ例外にし、データパックのファイルなら、それだけを飛ばす。 */
        RecipeTable read(List<RecipeFile> files, RuntimeWarnings warnings) {
            RecipeTable table = new RecipeTable();
            List<Read> found = new ArrayList<>();
            Set<Id> missing = new HashSet<>(tables.keySet());
            for (RecipeFile file : files) {
                boolean values = file.id().path().startsWith(VALUES_FOLDER) && !file.id().path().equals(VALUES_FOLDER);
                Id id = values ? Id.of(file.id().namespace(), file.id().path().substring(VALUES_FOLDER.length())) : file.id();
                if (values) {
                    missing.remove(id);
                }
                try {
                    if (values) {
                        table.values.put(id, readValues(id, file));
                    } else {
                        found.add(read(file));
                    }
                } catch (RecipeProblem e) {
                    String message = (values ? "値の表" : "機械のレシピ") + " data/" + file.id().namespace() + "/crossforge2_recipe/" + file.id().path()
                            + ".json を読めません: " + e.getMessage();
                    if (file.fromMod()) {
                        throw new CrossForgeException("CF2401", message, "MOD の src/common/resources/crossforge/" + (values ? "" : "recipes/") + file.id().path()
                                + ".json か、" + (values ? "Values.table に渡した名前" : "Recipes.kind に渡した RecipeKindDef") + "を直します");
                    }
                    warnings.warn("CF2401", message, "データパックのファイルを直して、/reload で読み込み直します。それまで、この"
                            + (values ? "表は空になります" : "レシピは使えません"));
                }
            }
            for (Id id : missing) {
                throw new CrossForgeException("CF2401", "値の表 " + id + " のファイルがありません",
                        "MOD の src/common/resources/crossforge/values/" + id.path() + ".json に表を書いて、ビルドし直します");
            }
            found.sort((a, b) -> Recipe.ORDER.compare(a.recipe(), b.recipe()));
            for (Read read : found) {
                if (read.first() == null) {
                    table.withoutItems.computeIfAbsent(read.kind(), key -> new ArrayList<>()).add(read.recipe());
                    continue;
                }
                Map<Id, List<Recipe>> recipes = table.index.computeIfAbsent(read.kind(), key -> new HashMap<>());
                read.first().forEach(item -> recipes.computeIfAbsent(item, key -> new ArrayList<>()).add(read.recipe()));
            }
            return table;
        }

        private static Map<?, ?> json(RecipeFile file) throws RecipeProblem {
            if (file.content().length > RecipeFile.MAX_SIZE) {
                throw new RecipeProblem("大きさは " + RecipeFile.MAX_SIZE / 1024 + " KiB までです");
            }
            return object(JsonText.parse(file.content()), "最上位");
        }

        private Rows readValues(Id id, RecipeFile file) throws RecipeProblem {
            Map<?, ?> json = json(file);
            List<String> names = tables.get(id);
            if (names == null) {
                throw new RecipeProblem("値の表 " + id + " は登録されていません");
            }
            if (!VALUES.equals(json.get("type"))) {
                throw new RecipeProblem("\"type\" は \"" + VALUES + "\" にします: " + json.get("type"));
            }
            onlyKeys(json, Set.of("type", "items", "living"));
            Map<Id, ValueRow> items = new HashMap<>();
            Map<Id, ValueRow> tagged = new HashMap<>();
            Set<Id> rows = new HashSet<>();
            for (Object value : list(json, "items", Integer.MAX_VALUE)) {
                Map<?, ?> written = object(value, "items の中");
                onlyKeys(written, Set.of("name", "item", "tag", "any", "values"));
                ValueRow row = row(written, names, rows);
                for (Map<?, ?> candidate : candidates(written, MAX_ROW_CANDIDATES)) {
                    Map<Id, ValueRow> into = candidate.containsKey("tag") ? tagged : items;
                    candidate(candidate, 1).forEach(item -> into.putIfAbsent(item, row));
                }
            }
            tagged.forEach(items::putIfAbsent);
            Map<Id, ValueRow> living = new HashMap<>();
            rows.clear();
            for (Object value : list(json, "living", Integer.MAX_VALUE)) {
                Map<?, ?> written = object(value, "living の中");
                onlyKeys(written, Set.of("name", "values"));
                ValueRow row = row(written, names, rows);
                living.put(row.name(), row);
            }
            return new Rows(items, living);
        }

        /** @param rows もう読んだ行の名前 */
        private static ValueRow row(Map<?, ?> json, List<String> names, Set<Id> rows) throws RecipeProblem {
            Id name = id(json, "name");
            if (!rows.add(name)) {
                throw new RecipeProblem("行 " + name + " が 2 つあります");
            }
            Map<?, ?> written = object(json.get("values"), "values");
            onlyKeys(written, new HashSet<>(names));
            Map<String, Integer> values = new LinkedHashMap<>();
            for (String value : names) {
                values.put(value, integer(written, value, 0, MAX_VALUE, 0));
            }
            return new ValueRow(name, values);
        }

        private Read read(RecipeFile file) throws RecipeProblem {
            Map<?, ?> json = json(file);
            Id type = id(json, "type");
            RecipeKindDef kind = kinds.get(type);
            if (kind == null) {
                throw new RecipeProblem("レシピの種類 " + type + " は登録されていません");
            }
            Set<String> known = new HashSet<>(COMMON);
            known.addAll(kind.integers());
            onlyKeys(json, known);

            List<Ingredient> ingredients = new ArrayList<>();
            Set<Id> first = null;
            for (Object value : list(json, "ingredients", kind.maxInputs())) {
                Map<?, ?> ingredient = object(value, "ingredients の中");
                Set<Id> items = items(ingredient);
                ingredients.add(new Ingredient(stack -> items.contains(stack.itemId()), integer(ingredient, "count", 1, 64, 1)));
                first = first == null ? items : first;
            }
            List<Result> results = new ArrayList<>();
            for (Object value : list(json, "results", kind.maxOutputs())) {
                Map<?, ?> result = object(value, "results の中");
                onlyKeys(result, Set.of("item", "count", "chance"));
                results.add(new Result(stack(id(result, "item"), integer(result, "count", 1, 64, 1)), chance(result)));
            }
            List<FluidIngredient> fluidIngredients = new ArrayList<>();
            Set<Id> fluids = new HashSet<>();
            for (Object value : list(json, "fluid_ingredients", kind.maxFluidInputs())) {
                Map<?, ?> ingredient = object(value, "fluid_ingredients の中");
                onlyKeys(ingredient, Set.of("fluid", "amount", "consume"));
                if (ingredient.containsKey("consume") && !(ingredient.get("consume") instanceof Boolean)) {
                    throw new RecipeProblem("\"consume\" は true か false にします: " + ingredient.get("consume"));
                }
                Id fluid = fluid(ingredient);
                if (!fluids.add(fluid)) {
                    throw new RecipeProblem("\"fluid_ingredients\" に、同じ液体が 2 つあります: " + fluid);
                }
                fluidIngredients.add(new FluidIngredient(fluid, integer(ingredient, "amount", 1, Integer.MAX_VALUE, null),
                        !Boolean.FALSE.equals(ingredient.get("consume"))));
            }
            List<FluidResult> fluidResults = new ArrayList<>();
            for (Object value : list(json, "fluid_results", kind.maxFluidOutputs())) {
                Map<?, ?> result = object(value, "fluid_results の中");
                onlyKeys(result, Set.of("fluid", "amount"));
                fluidResults.add(new FluidResult(fluid(result), integer(result, "amount", 1, Integer.MAX_VALUE, null)));
            }
            if (results.isEmpty() && fluidResults.isEmpty()) {
                throw new RecipeProblem("\"results\" か \"fluid_results\" に、完成品を 1 つ以上書きます");
            }
            if (ingredients.isEmpty() && fluidIngredients.isEmpty() && kind.maxInputs() + kind.maxFluidInputs() > 0) {
                throw new RecipeProblem("\"ingredients\" か \"fluid_ingredients\" に、素材を 1 つ以上書きます。素材の要らないレシピは、素材の数の上限が 0 の種類にだけ書けます");
            }
            int duration = integer(json, "duration", 1, Integer.MAX_VALUE, null);
            Map<String, Integer> integers = new HashMap<>();
            for (String name : kind.integers()) {
                integers.put(name, integer(json, name, kind.min(name), kind.max(name), kind.defaultValue(name)));
            }
            return new Read(type, first, new Recipe(file.id(), duration, integers, ingredients, results, fluidIngredients, fluidResults));
        }

        /** 素材に使えるアイテム。タグが空なら空で、そのレシピはどの素材にも合わない。 */
        private Set<Id> items(Map<?, ?> ingredient) throws RecipeProblem {
            onlyKeys(ingredient, Set.of("item", "tag", "any", "count"));
            int count = integer(ingredient, "count", 1, 64, 1);
            Set<Id> items = new HashSet<>();
            for (Map<?, ?> candidate : candidates(ingredient, MAX_CANDIDATES)) {
                items.addAll(candidate(candidate, count));
            }
            return items;
        }

        /** "any" の中身。無ければ、それ自身だけ。 */
        private static List<Map<?, ?>> candidates(Map<?, ?> json, int max) throws RecipeProblem {
            if (!json.containsKey("any")) {
                return List.of(json);
            }
            if (json.containsKey("item") || json.containsKey("tag")) {
                throw new RecipeProblem("\"any\" と一緒に \"item\" や \"tag\" は書けません");
            }
            if (!(json.get("any") instanceof List<?> written) || written.isEmpty() || written.size() > max) {
                throw new RecipeProblem("\"any\" には、1 個から " + max + " 個までを [ ] で並べます");
            }
            List<Map<?, ?>> candidates = new ArrayList<>();
            for (Object value : written) {
                Map<?, ?> candidate = object(value, "any の中");
                onlyKeys(candidate, Set.of("item", "tag"));
                candidates.add(candidate);
            }
            return candidates;
        }

        private Set<Id> candidate(Map<?, ?> json, int count) throws RecipeProblem {
            if (json.containsKey("item") == json.containsKey("tag")) {
                throw new RecipeProblem("素材には \"item\" か \"tag\" のどちらか 1 つを書きます");
            }
            if (json.containsKey("tag")) {
                return new HashSet<>(backend.itemsInTag(id(json, "tag")));
            }
            Id item = id(json, "item");
            stack(item, count);
            return Collections.singleton(item);
        }

        private Id fluid(Map<?, ?> json) throws RecipeProblem {
            Id fluid = id(json, "fluid");
            if (!fluids.contains(fluid)) {
                throw new RecipeProblem("液体 " + fluid + " は使えません。使えるのは " + String.join("、", fluids.names()) + " です");
            }
            return fluid;
        }

        /** 1 つの枠に収まるスタック。 */
        private CrossItemStack stack(Id item, int count) throws RecipeProblem {
            CrossItemStack stack = stacks.create(item, count).orElse(null);
            if (stack == null || stack.isEmpty()) {
                throw new RecipeProblem("アイテム " + item + " はありません");
            }
            int limit = stacks.maxStackSize(stack);
            if (count > limit) {
                throw new RecipeProblem(item + " を 1 つの枠に重ねられるのは " + limit + " 個までです: " + count);
            }
            return stack;
        }

        private static double chance(Map<?, ?> result) throws RecipeProblem {
            Object value = result.containsKey("chance") ? result.get("chance") : (Object) 1.0;
            double chance = value instanceof Number number ? number.doubleValue() : 0;
            if (!(chance > 0 && chance <= 1)) {
                throw new RecipeProblem("\"chance\" は 0 より大きく 1 以下の数にします: " + value);
            }
            return chance;
        }

        private static void onlyKeys(Map<?, ?> json, Set<String> known) throws RecipeProblem {
            for (Object key : json.keySet()) {
                if (!known.contains(key)) {
                    throw new RecipeProblem("項目 \"" + key + "\" には対応していません");
                }
            }
        }

        private static Map<?, ?> object(Object value, String where) throws RecipeProblem {
            if (value instanceof Map<?, ?> object) {
                return object;
            }
            throw new RecipeProblem(where + "は { } で書きます");
        }

        /** 書いていなければ空。 */
        private static List<?> list(Map<?, ?> json, String name, int max) throws RecipeProblem {
            if (!json.containsKey(name)) {
                return Collections.emptyList();
            }
            if (json.get(name) instanceof List<?> list && list.size() <= max) {
                return list;
            }
            throw new RecipeProblem("\"" + name + "\" には、" + max + " 個までを [ ] で並べます");
        }

        private static Id id(Map<?, ?> json, String name) throws RecipeProblem {
            try {
                if (json.get(name) instanceof String text) {
                    return Id.parse(text);
                }
            } catch (IllegalArgumentException e) {
                // 下で知らせる
            }
            throw new RecipeProblem("\"" + name + "\" には、名前空間の付いた ID を書きます: " + json.get(name));
        }

        /** @param defaultValue 省略できなければ null */
        private static int integer(Map<?, ?> json, String name, int min, int max, Integer defaultValue) throws RecipeProblem {
            if (defaultValue != null && !json.containsKey(name)) {
                return defaultValue;
            }
            if (json.get(name) instanceof Long value && value >= min && value <= max) {
                return (int) (long) value;
            }
            throw new RecipeProblem("\"" + name + "\" は " + min + " から " + max + " の整数にします: " + json.get(name));
        }
    }
}
