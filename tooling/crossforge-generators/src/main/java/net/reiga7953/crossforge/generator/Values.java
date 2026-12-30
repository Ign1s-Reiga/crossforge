package net.reiga7953.crossforge.generator;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonPrimitive;
import net.reiga7953.crossforge.content.ContentDb;
import net.reiga7953.crossforge.generator.NeutralResources.Resource;
import net.reiga7953.crossforge.project.Diagnostic;

import java.io.IOException;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * 値の表。機械のレシピと同じ場所に、同じ形の素材で書き、CrossForge のランタイムが読む。
 * 値の名前は Java にあって分からないので、ランタイムが読み込むときに調べる（CF2401）。
 */
final class Values implements Generator {
    /** 機械のレシピのフォルダの中の、値の表の場所。 */
    static final String FOLDER = "values/";
    private static final String EXAMPLE = "例: { \"items\": [{ \"item\": \"cf:coal\", \"values\": { \"heat\": 8 } }], "
            + "\"living\": [{ \"living\": \"cf:cow\", \"values\": { \"life\": 6 } }] }";
    /** ランタイムの RecipeTable も、同じ数までを読む。 */
    private static final int MAX_CANDIDATES = 16;
    private static final int MAX_VALUE = 10_000;

    @Override
    public void generate(Generation gen) throws IOException {
        for (Resource table : gen.resources().all(NeutralResources.Kind.VALUES)) {
            JsonObject json = table.json();
            onlyKeys(gen, table, "$", json, "items", "living");
            JsonObject generated = Json.object("type", new JsonPrimitive("crossforge2:values"));
            generated.add("items", rows(gen, table, json, "items", "item"));
            generated.add("living", rows(gen, table, json, "living", "living"));
            gen.files().write(gen.data("crossforge2_recipe/" + FOLDER + table.name() + ".json"), Json.text(generated));
        }
    }

    private static void problem(Generation gen, Resource table, String path, String message) {
        gen.diagnostics().add(Diagnostic.error("CF1309", message, table.atPath(path), EXAMPLE));
    }

    private static void onlyKeys(Generation gen, Resource table, String path, JsonObject json, String... supported) {
        for (String key : json.keySet()) {
            if (!List.of(supported).contains(key)) {
                problem(gen, table, path + "." + key, "項目 \"" + key + "\" には対応していません。使える項目: " + String.join(", ", supported));
            }
        }
    }

    private static JsonArray rows(Generation gen, Resource table, JsonObject json, String list, String key) {
        JsonArray generated = new JsonArray();
        if (!json.has(list)) {
            return generated;
        }
        if (!(json.get(list) instanceof JsonArray rows)) {
            problem(gen, table, "$." + list, "\"" + list + "\" は [ ] で並べます");
            return generated;
        }
        Set<String> used = new HashSet<>();
        for (int i = 0; i < rows.size(); i++) {
            String path = "$." + list + "[" + i + "]";
            if (!(rows.get(i) instanceof JsonObject row) || !row.has(key) || !(row.get("values") instanceof JsonObject values)) {
                problem(gen, table, path, "行は { \"" + key + "\": \"...\", \"values\": { ... } } の形で書きます");
                continue;
            }
            onlyKeys(gen, table, path, row, key, "values");
            JsonObject converted = key.equals("item") ? item(gen, table, path, row.get("item")) : living(gen, table, path, row.get("living"));
            // 初めの候補が同じ 2 行も、ここで見つかる
            for (JsonElement id : row.get(key) instanceof JsonArray candidates ? candidates.asList() : List.of(row.get(key))) {
                if (!used.add(id.toString())) {
                    problem(gen, table, path + "." + key, id + " を 2 回書いています");
                }
            }
            JsonObject checked = new JsonObject();
            for (String value : values.keySet()) {
                checked.addProperty(value, value(gen, table, path + ".values." + value, value, values.get(value)));
            }
            if (converted != null) {
                converted.add("values", checked);
                generated.add(converted);
            }
        }
        return generated;
    }

    /** 行の名前は、このターゲットに無くても、初めの候補にする。どの版でも同じ名前で保存するため。 */
    private static JsonObject item(Generation gen, Resource table, String path, JsonElement written) {
        List<String> ids = Recipes.candidates(gen, table, path + ".item", written, MAX_CANDIDATES);
        if (ids.isEmpty()) {
            return null;
        }
        JsonObject row = new JsonObject();
        row.add("name", written instanceof JsonArray candidates ? candidates.get(0) : written);
        MachineRecipes.ingredient(gen, ids).entrySet().forEach(entry -> row.add(entry.getKey(), entry.getValue()));
        return row;
    }

    /** ゲームの中でも {@code cf:} の名前で引くので、このターゲットにあるかだけを調べる。 */
    private static JsonObject living(Generation gen, Resource table, String path, JsonElement written) {
        if (!(written instanceof JsonPrimitive id) || !id.isString()) {
            problem(gen, table, path + ".living", "生き物は 1 つの文字列で書きます: " + written);
            return null;
        }
        if (gen.content().entity(id.getAsString(), gen.target()).isEmpty()) {
            gen.reportUnresolved(id.getAsString(), table, Set.of(ContentDb.Kind.ENTITY));
            return null;
        }
        return Json.object("name", written);
    }

    /** ランタイムは {@code 8.0} を整数として読まないので、書いたままの形ではなく、整数にして渡す。 */
    private static int value(Generation gen, Resource table, String path, String name, JsonElement element) {
        if (element instanceof JsonPrimitive value && value.isNumber()) {
            try {
                int number = value.getAsBigDecimal().intValueExact();
                if (number >= 0 && number <= MAX_VALUE) {
                    return number;
                }
            } catch (ArithmeticException e) {
                // 下で知らせる
            }
        }
        problem(gen, table, path, "\"" + name + "\" は 0 から " + MAX_VALUE + " の整数にします: " + element);
        return 0;
    }
}
