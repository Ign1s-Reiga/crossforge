package net.reiga7953.crossforge.generator;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonPrimitive;
import net.reiga7953.crossforge.content.ContentDb;
import net.reiga7953.crossforge.content.ContentDb.GroupRef;
import net.reiga7953.crossforge.content.ContentDb.ItemRef;
import net.reiga7953.crossforge.project.Diagnostic;

import java.io.IOException;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.EnumSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;
import java.util.stream.Stream;

/** クラフトとかまどのレシピ。機械のレシピは {@link MachineRecipes} に渡す。素材は中立ID（cf:...）か、この MOD のアイテムで指定する。定数の名前は targets.toml の rules.recipe の値と対応する。 */
enum Recipes implements Generator {
    /** 1.12.2 の JSON レシピ。素材はメタデータ値と鉱石辞書で表す。 */
    FORGE_1_12 {
        @Override
        String path(Generation gen, String name) {
            return gen.assets("recipes/" + name + ".json");
        }

        /** 種類を分けていないアイテムのメタデータ値は耐久の減りなので、現代版と同じく、減っていても受け付ける。 */
        @Override
        JsonElement ingredient(ItemRef item) {
            return result(item.meta() != null ? item : new ItemRef(item.item(), ANY_META));
        }

        @Override
        JsonElement ingredient(GroupRef group) {
            JsonObject json = new JsonObject();
            json.addProperty("type", "forge:ore_dict");
            json.addProperty("ore", group.tag());
            return json;
        }

        @Override
        JsonObject result(ItemRef item) {
            JsonObject json = new JsonObject();
            json.addProperty("item", item.item());
            if (item.meta() != null) {
                json.addProperty("data", item.meta());
            }
            return json;
        }

        /** かまどのレシピのデータファイルが無いので、ランタイムが一覧を読んで登録する。 */
        @Override
        void writeSmelting(Generation gen, NeutralResources.Resource recipe, List<String> ingredient, ItemRef result, BigDecimal experience,
                           StringBuilder list) {
            String ids = ingredient.stream().map(id -> item(gen, id).map(ItemRef::id).or(() -> gen.content().group(id, gen.target()).map(GroupRef::id)).orElseThrow())
                    .collect(Collectors.joining(","));
            // ランタイムが読めるのは、小数点以下 6 桁まで
            list.append(recipe.name()).append('=').append(ids).append(' ').append(result.id()).append(' ')
                    .append(experience.setScale(6, RoundingMode.HALF_UP).stripTrailingZeros().toPlainString()).append('\n');
        }
    },
    /** 1.19 の Forge のデータパック形式。フォルダは recipes（複数形）で、結果は {"item": ID} で表す。 */
    RECIPES_ITEM {
        @Override
        String path(Generation gen, String name) {
            return gen.data("recipes/" + name + ".json");
        }

        @Override
        JsonElement ingredient(ItemRef item) {
            return Json.object("item", new JsonPrimitive(item.item()));
        }

        @Override
        JsonElement ingredient(GroupRef group) {
            return Json.object("tag", new JsonPrimitive(group.tag()));
        }

        @Override
        JsonObject result(ItemRef item) {
            return Json.object("item", new JsonPrimitive(item.item()));
        }

        /** 1.20.4 までのかまどの結果は、ID の文字列。 */
        @Override
        JsonElement smeltingResult(ItemRef item) {
            return new JsonPrimitive(item.item());
        }
    },
    /** 1.20.5 と 1.20.6 のデータパック形式。フォルダと素材は 1.20.4 までと同じで、結果は {"id": ID} で表す。 */
    RECIPES_ID {
        @Override
        String path(Generation gen, String name) {
            return RECIPES_ITEM.path(gen, name);
        }

        @Override
        JsonElement ingredient(ItemRef item) {
            return RECIPES_ITEM.ingredient(item);
        }

        @Override
        JsonElement ingredient(GroupRef group) {
            return RECIPES_ITEM.ingredient(group);
        }

        @Override
        JsonObject result(ItemRef item) {
            return RECIPE_ID_STRING.result(item);
        }
    },
    /** 1.21 と 1.21.1 のデータパック形式。素材は {"item": ID} か {"tag": タグ} で表す。 */
    RECIPE_ID {
        @Override
        String path(Generation gen, String name) {
            return gen.data("recipe/" + name + ".json");
        }

        @Override
        JsonElement ingredient(ItemRef item) {
            return Json.object("item", new JsonPrimitive(item.item()));
        }

        @Override
        JsonElement ingredient(GroupRef group) {
            return Json.object("tag", new JsonPrimitive(group.tag()));
        }

        @Override
        JsonObject result(ItemRef item) {
            return RECIPE_ID_STRING.result(item);
        }
    },
    /** 1.21.2 以降のデータパック形式。素材は ID の文字列か、# を付けたタグで表す。 */
    RECIPE_ID_STRING {
        @Override
        JsonElement any(JsonArray candidates) {
            return compound(candidates, "neoforge:ingredient_type", "neoforge:compound");
        }

        @Override
        String path(Generation gen, String name) {
            return gen.data("recipe/" + name + ".json");
        }

        @Override
        JsonElement ingredient(ItemRef item) {
            return new JsonPrimitive(item.item());
        }

        @Override
        JsonElement ingredient(GroupRef group) {
            return new JsonPrimitive("#" + group.tag());
        }

        @Override
        JsonObject result(ItemRef item) {
            JsonObject json = new JsonObject();
            json.addProperty("id", item.item());
            return json;
        }
    },
    /** RECIPE_ID_STRING と同じで、素材の候補だけが Forge の書き方。 */
    RECIPE_ID_STRING_FORGE {
        @Override
        JsonElement any(JsonArray candidates) {
            return compound(candidates, "type", "forge:compound");
        }

        @Override
        String path(Generation gen, String name) {
            return RECIPE_ID_STRING.path(gen, name);
        }

        @Override
        JsonElement ingredient(ItemRef item) {
            return RECIPE_ID_STRING.ingredient(item);
        }

        @Override
        JsonElement ingredient(GroupRef group) {
            return RECIPE_ID_STRING.ingredient(group);
        }

        @Override
        JsonObject result(ItemRef item) {
            return RECIPE_ID_STRING.result(item);
        }
    };

    /** 1.12.2 のレシピで、どのメタデータ値でもよいことを表す値。 */
    private static final long ANY_META = 32767;
    /** 素材 1 つに書ける候補の数。前提MOD の RecipeTable も同じ数までを読む。 */
    private static final int MAX_CANDIDATES = 8;
    static final Set<ContentDb.Kind> MATERIALS = EnumSet.of(ContentDb.Kind.ITEM, ContentDb.Kind.GROUP);

    abstract String path(Generation gen, String name);

    abstract JsonElement ingredient(ItemRef item);

    abstract JsonElement ingredient(GroupRef group);

    abstract JsonObject result(ItemRef item);

    /** 1.21.2 以降の、2 つ以上の素材。バニラの書き方で並べられるのはアイテムだけになったので、タグがあればローダーの書き方にする。 */
    private static JsonElement compound(JsonArray candidates, String key, String type) {
        if (candidates.asList().stream().noneMatch(candidate -> candidate.getAsString().startsWith("#"))) {
            return candidates;
        }
        JsonObject json = Json.object(key, new JsonPrimitive(type));
        json.add("children", candidates);
        return json;
    }

    /** どれか 1 つに当てはまればよい、2 つ以上の素材。 */
    JsonElement any(JsonArray candidates) {
        return candidates;
    }

    @Override
    public void generate(Generation gen) throws IOException {
        StringBuilder stacks = new StringBuilder();
        StringBuilder smelting = new StringBuilder();
        for (NeutralResources.Resource recipe : gen.resources().all(NeutralResources.Kind.RECIPE)) {
            JsonObject json = recipe.json();
            if (recipe.name().startsWith(Values.FOLDER)) {
                gen.diagnostics().add(Diagnostic.error("CF1309", "レシピの名前は " + Values.FOLDER + " から始められません", recipe.location(),
                        "ゲームの中で、値の表と同じ場所になります。別のフォルダに移します"));
                continue;
            }
            if (MachineRecipes.isMachine(json, gen.project().id())) {
                MachineRecipes.generate(gen, recipe, json);
                continue;
            }
            if (!Json.hasType(gen, recipe, json, "crossforge:shaped", "crossforge:shapeless", "crossforge:smelting",
                    gen.project().id() + ":<機械のレシピの種類>")) {
                continue;
            }
            switch (json.get("type").getAsString()) {
                case "crossforge:shaped" -> shaped(gen, recipe, json, stacks);
                case "crossforge:shapeless" -> shapeless(gen, recipe, json, stacks);
                default -> smelting(gen, recipe, json, smelting);
            }
        }
        // MOD のアイテムの上限はコードで決まるので、ランタイムが登録のあとで照らす（CF2104）。ID はこのターゲットでのもの
        if (!stacks.isEmpty()) {
            gen.files().write(gen.metaInf("recipe-results.properties"), "# レシピの名前=作るアイテム 個数\n" + stacks);
        }
        if (!smelting.isEmpty()) {
            gen.files().write(gen.metaInf("smelting.properties"), "# レシピの名前=素材 作るアイテム 経験値\n" + smelting);
        }
    }

    private void shaped(Generation gen, NeutralResources.Resource recipe, JsonObject json, StringBuilder stacks) throws IOException {
        if (!(json.get("pattern") instanceof JsonArray pattern) || !(json.get("key") instanceof JsonObject key)
                || !(json.get("result") instanceof JsonObject result)) {
            gen.diagnostics().add(Diagnostic.error("CF1303", "pattern、key、result が必要です", recipe.location(),
                    "例: \"pattern\": [\"I\"], \"key\": { \"I\": \"cf:stick\" }, \"result\": { \"item\": \"" + gen.project().id() + ":...\" }"));
            return;
        }
        Diagnostic shape = checkShape(recipe, pattern, key);
        if (shape != null) {
            gen.diagnostics().add(shape);
            return;
        }
        JsonObject keys = new JsonObject();
        for (String symbol : key.keySet()) {
            List<String> ids = candidates(gen, recipe, "$.key." + symbol, key.get(symbol));
            if (!ids.isEmpty()) {
                keys.add(symbol, ingredient(gen, ids));
            }
        }
        JsonObject generated = new JsonObject();
        generated.addProperty("type", "minecraft:crafting_shaped");
        generated.add("pattern", pattern);
        generated.add("key", keys);
        writeCrafting(gen, recipe, generated, result, stacks);
    }

    private void shapeless(Generation gen, NeutralResources.Resource recipe, JsonObject json, StringBuilder stacks) throws IOException {
        String example = "例: \"ingredients\": [\"cf:dusts/copper\", \"cf:dusts/tin\"], \"result\": { \"item\": \"" + gen.project().id() + ":...\" }";
        Json.onlyKeys(gen, recipe, json, "CF1303", "type", "ingredients", "result");
        if (!(json.get("result") instanceof JsonObject result)) {
            gen.diagnostics().add(Diagnostic.error("CF1303", "ingredients と result が必要です", recipe.location(), example));
            return;
        }
        if (!(json.get("ingredients") instanceof JsonArray written) || written.isEmpty() || written.size() > 9) {
            gen.diagnostics().add(Diagnostic.error("CF1303", "ingredients には、1 個から 9 個の素材を並べます", recipe.at("ingredients"),
                    "同じ素材を 2 個使うなら、2 回書きます。" + example));
            return;
        }
        JsonArray ingredients = new JsonArray();
        for (int i = 0; i < written.size(); i++) {
            List<String> ids = candidates(gen, recipe, "$.ingredients[" + i + "]", written.get(i));
            if (!ids.isEmpty()) {
                ingredients.add(ingredient(gen, ids));
            }
        }
        JsonObject generated = new JsonObject();
        generated.addProperty("type", "minecraft:crafting_shapeless");
        generated.add("ingredients", ingredients);
        writeCrafting(gen, recipe, generated, result, stacks);
    }

    /** result を足して書き出す。 */
    private void writeCrafting(Generation gen, NeutralResources.Resource recipe, JsonObject generated, JsonObject result, StringBuilder stacks)
            throws IOException {
        Optional<ItemRef> item = resultItem(gen, recipe, result);
        if (item.isEmpty()) {
            return;
        }
        int count = count(result);
        if (count == 0) {
            gen.diagnostics().add(Diagnostic.error("CF1303", "result の count は 1 から 64 の整数にします: " + result.get("count"),
                    recipe.at("count"), "例: \"count\": 4。省略すると 1"));
            return;
        }
        if (count > 1) {
            stacks.append(recipe.name()).append('=').append(item.get().id()).append(' ').append(count).append('\n');
        }
        JsonObject generatedResult = result(item.get());
        generatedResult.addProperty("count", count);
        generated.add("result", generatedResult);
        gen.files().write(path(gen, recipe.name()), Json.text(generated));
    }

    /** 焼く時間と、できる個数は書けない。1.12.2 のかまどはどのレシピも 200 tick で、1.20.4 までの JSON には個数を書けないため。 */
    private void smelting(Generation gen, NeutralResources.Resource recipe, JsonObject json, StringBuilder list) throws IOException {
        Json.onlyKeys(gen, recipe, json, "CF1303", "type", "ingredient", "result", "experience");
        if (!(json.get("result") instanceof JsonObject result)) {
            gen.diagnostics().add(Diagnostic.error("CF1303", "ingredient と result が必要です", recipe.location(),
                    "例: \"ingredient\": \"cf:ores/tin\", \"result\": { \"item\": \"" + gen.project().id() + ":...\" }, \"experience\": 0.7"));
            return;
        }
        Json.onlyKeys(gen, recipe, result, "CF1303", "item");
        BigDecimal experience = BigDecimal.ZERO;
        if (json.has("experience")) {
            experience = json.get("experience") instanceof JsonPrimitive value && value.isNumber() ? value.getAsBigDecimal() : BigDecimal.valueOf(-1);
            if (experience.signum() < 0 || experience.compareTo(BigDecimal.valueOf(100)) > 0) {
                gen.diagnostics().add(Diagnostic.error("CF1303", "experience は 0 から 100 の数にします: " + json.get("experience"),
                        recipe.at("experience"), "取り出したときにもらえる経験値です。例: \"experience\": 0.7。省略すると 0"));
                return;
            }
        }
        List<String> ids = candidates(gen, recipe, "$.ingredient", json.get("ingredient"));
        Optional<ItemRef> item = resultItem(gen, recipe, result);
        if (!ids.isEmpty() && item.isPresent()) {
            writeSmelting(gen, recipe, ids, item.get(), experience, list);
        }
    }

    /** @param list データファイルの代わりに、ランタイムが読む一覧 */
    void writeSmelting(Generation gen, NeutralResources.Resource recipe, List<String> ingredient, ItemRef result, BigDecimal experience,
                       StringBuilder list) throws IOException {
        JsonObject generated = new JsonObject();
        generated.addProperty("type", "minecraft:smelting");
        generated.add("ingredient", ingredient(gen, ingredient));
        generated.add("result", smeltingResult(result));
        generated.addProperty("experience", experience);
        // 26.3 から省略できない。ほかの版の既定値と同じ
        generated.addProperty("cookingtime", 200);
        gen.files().write(path(gen, recipe.name()), Json.text(generated));
    }

    JsonElement smeltingResult(ItemRef item) {
        return result(item);
    }

    /** @param ids {@link #candidates} が返したもの */
    private JsonElement ingredient(Generation gen, List<String> ids) {
        JsonArray candidates = new JsonArray();
        ids.forEach(id -> candidates.add(item(gen, id).map(this::ingredient).or(() -> gen.content().group(id, gen.target()).map(this::ingredient)).orElseThrow()));
        return candidates.size() == 1 ? candidates.get(0) : any(candidates);
    }

    /**
     * 素材 1 つに書いた中立ID のうち、このターゲットにあるもの。どれか 1 つに当てはまればよい候補を、配列で書ける。
     *
     * @param path 書いた場所の JSON のパス
     * @return 1 つも使えなければ空。そのときは、診断を記録してある
     */
    static List<String> candidates(Generation gen, NeutralResources.Resource recipe, String path, JsonElement written) {
        return candidates(gen, recipe, path, written, MAX_CANDIDATES);
    }

    /** @param max 書ける候補の数 */
    static List<String> candidates(Generation gen, NeutralResources.Resource recipe, String path, JsonElement written, int max) {
        List<JsonElement> elements = written instanceof JsonArray array ? array.asList() : written == null ? List.of() : List.of(written);
        if (elements.isEmpty() || elements.size() > max || Set.copyOf(elements).size() < elements.size()
                || !elements.stream().allMatch(id -> id instanceof JsonPrimitive text && text.isString())) {
            gen.diagnostics().add(Diagnostic.error("CF1303", "素材は、文字列か、違う文字列を 1 個から " + max + " 個並べた配列で書きます: " + written,
                    recipe.atPath(path), "例: \"cf:ores/iron\"。どれか 1 つでよければ [\"cf:ores/iron\", \"cf:raw_materials/iron\"]"));
            return List.of();
        }
        List<String> ids = elements.stream().map(JsonElement::getAsString).toList();
        List<String> found = ids.stream().filter(id -> item(gen, id).isPresent() || gen.content().group(id, gen.target()).isPresent()).toList();
        // 書き間違いを「このターゲットに無い」と取り違えると、レシピが黙って狭くなる
        List<String> wrong = ids.stream().filter(id -> !found.contains(id) && (ids.size() == 1 || !gen.content().knows(id, MATERIALS))).toList();
        wrong.forEach(id -> gen.reportUnresolved(id, recipe, MATERIALS));
        if (found.isEmpty() && wrong.isEmpty()) {
            gen.diagnostics().add(Diagnostic.error("CF1301", "素材の候補が、どれも " + gen.target() + " に存在しません: " + String.join("、", ids),
                    recipe.atPath(path), "対応表で " + gen.target() + " にあるものを候補に足すか、crossforge.toml から " + gen.target() + " を外します"));
        }
        return wrong.isEmpty() ? found : List.of();
    }

    private static Optional<ItemRef> resultItem(Generation gen, NeutralResources.Resource recipe, JsonObject result) {
        String id = Json.string(gen, recipe, result, "item");
        Optional<ItemRef> item = id == null ? Optional.empty() : item(gen, id);
        if (id != null && item.isEmpty()) {
            gen.reportUnresolved(id, recipe, Set.of(ContentDb.Kind.ITEM));
        }
        return item;
    }

    /**
     * 両ターゲットのゲームが読み込みを拒む形。拒まれたレシピは、ビルドが通ってもゲーム内で黙って使えない。
     *
     * @return 問題が無ければ null
     */
    private static Diagnostic checkShape(NeutralResources.Resource recipe, JsonArray pattern, JsonObject key) {
        String example = "例: \"pattern\": [\"III\", \" S \"], \"key\": { \"I\": \"cf:ingots/iron\", \"S\": \"cf:stick\" }";
        List<String> rows = new ArrayList<>();
        for (JsonElement row : pattern) {
            if (!(row instanceof JsonPrimitive text) || !text.isString()) {
                return Diagnostic.error("CF1303", "pattern の各行は文字列で書きます", recipe.at("pattern"), example);
            }
            rows.add(text.getAsString());
        }
        int width = rows.isEmpty() ? 0 : rows.get(0).length();
        if (rows.size() > 3 || width == 0 || width > 3 || rows.stream().anyMatch(row -> row.length() != width)) {
            return Diagnostic.error("CF1303", "pattern は 1 から 3 行で、どの行も同じ 1 から 3 文字の長さにします", recipe.at("pattern"),
                    "空きのマスは空白で埋めます。" + example);
        }
        if (key.size() == 0) {
            return Diagnostic.error("CF1303", "key に素材が 1 つもありません", recipe.at("key"), example);
        }
        for (String symbol : key.keySet()) {
            if (symbol.length() != 1 || symbol.equals(" ")) {
                return Diagnostic.error("CF1303", "key の記号 '" + symbol + "' は使えません", recipe.at("key"), "記号は空白以外の 1 文字です。" + example);
            }
            if (rows.stream().noneMatch(row -> row.contains(symbol))) {
                return Diagnostic.error("CF1303", "key の '" + symbol + "' を pattern で使っていません", recipe.at("key"),
                        "使わない記号は key から消します");
            }
        }
        for (String row : rows) {
            for (char symbol : row.toCharArray()) {
                if (symbol != ' ' && !key.has(String.valueOf(symbol))) {
                    return Diagnostic.error("CF1303", "pattern の '" + symbol + "' が key にありません", recipe.at("pattern"),
                            "key に記号と素材の対応を足すか、空きのマスなら空白にします");
                }
            }
        }
        return null;
    }

    /** @return 1 から 64 の整数でなければ 0。省略すれば 1 */
    private static int count(JsonObject result) {
        if (!result.has("count")) {
            return 1;
        }
        if (!(result.get("count") instanceof JsonPrimitive value) || !value.isNumber()) {
            return 0;
        }
        try {
            int count = value.getAsBigDecimal().intValueExact();
            return count >= 1 && count <= 64 ? count : 0;
        } catch (ArithmeticException e) {
            return 0;
        }
    }

    /** 素材に総称を使っているか。候補の 1 つだけが総称でも、使っているとする。 */
    static boolean usesGroup(JsonObject json, String modId, ContentDb content) {
        boolean machine = MachineRecipes.isMachine(json, modId);
        JsonElement written = json.get(machine ? "ingredients" : switch (json.get("type").getAsString()) {
            case "crossforge:shaped" -> "key";
            case "crossforge:shapeless" -> "ingredients";
            default -> "ingredient";
        });
        return (written instanceof JsonObject key ? key.asMap().values().stream() : elements(written))
                .flatMap(ingredient -> elements(machine && ingredient instanceof JsonObject stack ? stack.get("item") : ingredient))
                .anyMatch(id -> id instanceof JsonPrimitive text && content.knows(text.getAsString(), Set.of(ContentDb.Kind.GROUP)));
    }

    private static Stream<JsonElement> elements(JsonElement written) {
        return written instanceof JsonArray array ? array.asList().stream() : Stream.ofNullable(written);
    }

    static Optional<ItemRef> item(Generation gen, String id) {
        return gen.project().isModContent(id) ? Optional.of(new ItemRef(id, null)) : gen.content().item(id, gen.target());
    }
}
