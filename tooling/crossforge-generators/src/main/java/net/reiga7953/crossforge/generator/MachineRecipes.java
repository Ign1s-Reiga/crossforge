package net.reiga7953.crossforge.generator;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonPrimitive;
import net.reiga7953.crossforge.content.ContentDb;
import net.reiga7953.crossforge.project.Diagnostic;

import java.io.IOException;
import java.math.BigDecimal;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

/**
 * 機械のレシピ。中立ID をターゲットの ID（{@link ContentDb.ItemRef#id}）かタグに直すだけで、形はどのターゲットでも同じ。ゲームではなく CrossForge のランタイムが読む。
 * 種類の名前、素材と完成品の数の上限、整数の項目の範囲は Java にあって分からないので、ランタイムが読み込むときに調べる（CF2401）。
 */
final class MachineRecipes {
    private static final String EXAMPLE = "例: \"ingredients\": [{ \"item\": \"cf:ores/iron\" }], \"results\": [{ \"item\": \"cf:iron_ingot\", \"count\": 2 }], \"duration\": 200";

    private static final String FLUID_EXAMPLE = "例: \"fluid_ingredients\": [{ \"fluid\": \"cf:water\", \"amount\": 1000 }]。1000 でバケツ 1 杯です";
    /** この MOD のもののほかに使える液体と、ゲームの中の ID。どのターゲットでも同じ。 */
    private static final Map<String, String> FLUIDS = Map.of("cf:water", "minecraft:water", "cf:lava", "minecraft:lava");

    private final Generation gen;
    private final NeutralResources.Resource recipe;
    private boolean failed;

    private MachineRecipes(Generation gen, NeutralResources.Resource recipe) {
        this.gen = gen;
        this.recipe = recipe;
    }

    /** type の名前空間が、この MOD のものか。 */
    static boolean isMachine(JsonObject json, String modId) {
        return json.get("type") instanceof JsonPrimitive type && type.getAsString().startsWith(modId + ":");
    }

    static void generate(Generation gen, NeutralResources.Resource recipe, JsonObject json) throws IOException {
        MachineRecipes generator = new MachineRecipes(gen, recipe);
        JsonObject generated = generator.convert(json);
        if (!generator.failed) {
            gen.files().write(gen.data("crossforge2_recipe/" + recipe.name() + ".json"), Json.text(generated));
        }
    }

    private void problem(String path, String message, String help) {
        failed = true;
        gen.diagnostics().add(Diagnostic.error("CF1303", message, recipe.atPath(path), help));
    }

    private JsonObject convert(JsonObject json) {
        JsonObject generated = new JsonObject();
        generated.add("type", json.get("type"));
        generated.add("ingredients", stacks(json, "ingredients", List.of("item", "count")));
        generated.add("results", stacks(json, "results", List.of("item", "count", "chance")));
        for (String key : List.of("fluid_ingredients", "fluid_results")) {
            JsonArray fluids = fluids(json, key, key.equals("fluid_ingredients"));
            if (!fluids.isEmpty()) {
                generated.add(key, fluids);
            }
        }
        if (!failed && generated.getAsJsonArray("results").isEmpty() && !generated.has("fluid_results")) {
            problem("$.results", "\"results\" か \"fluid_results\" に、完成品を 1 つ以上並べます", EXAMPLE);
        }
        if (!json.has("duration")) {
            problem("$", "\"duration\" が必要です", "掛かる tick 数を書きます。" + EXAMPLE);
        }
        for (String key : json.keySet()) {
            if (generated.has(key) || key.equals("fluid_ingredients") || key.equals("fluid_results")) {
                continue;
            }
            boolean duration = key.equals("duration");
            generated.addProperty(key, integer("$." + key, json.get(key), duration ? 1 : Integer.MIN_VALUE, Integer.MAX_VALUE,
                    duration ? "掛かる tick 数です。20 で 1 秒です" : "type、ingredients、results、fluid_ingredients、fluid_results、duration のほかに書けるのは、RecipeKindDef.integer で宣言した項目だけです"));
        }
        return generated;
    }

    private JsonArray stacks(JsonObject json, String name, List<String> supported) {
        JsonArray generated = new JsonArray();
        String path = "$." + name;
        if (!json.has(name)) {
            return generated;
        }
        if (!(json.get(name) instanceof JsonArray stacks)) {
            problem(path, "\"" + name + "\" は [ ] で並べます", EXAMPLE);
            return generated;
        }
        for (int i = 0; i < stacks.size(); i++) {
            stack(path + "[" + i + "]", stacks.get(i), supported).ifPresent(generated::add);
        }
        return generated;
    }

    private Optional<JsonObject> stack(String path, JsonElement element, List<String> supported) {
        // 総称と、候補の配列を使えるのは素材だけ
        boolean result = supported.contains("chance");
        if (!(element instanceof JsonObject stack) || !(stack.get("item") instanceof JsonElement item) || result && !(item instanceof JsonPrimitive text && text.isString())) {
            problem(path, "アイテムは { \"item\": \"...\" } の形で書きます", EXAMPLE);
            return Optional.empty();
        }
        for (String key : stack.keySet()) {
            if (!supported.contains(key)) {
                problem(path + "." + key, "項目 \"" + key + "\" には対応していません", "使える項目: " + String.join(", ", supported));
            }
        }
        List<String> ids = result ? List.of(item.getAsString()) : Recipes.candidates(gen, recipe, path + ".item", item);
        if (result && Recipes.item(gen, ids.get(0)).isEmpty()) {
            gen.reportUnresolved(ids.get(0), recipe, Set.of(ContentDb.Kind.ITEM));
            ids = List.of();
        }
        if (ids.isEmpty()) {
            failed = true;
            return Optional.empty();
        }
        JsonObject generated = ingredient(gen, ids);
        generated.addProperty("count", stack.has("count") ? integer(path + ".count", stack.get("count"), 1, 64, "例: \"count\": 4。省略すると 1") : 1);
        if (stack.has("chance")) {
            if (stack.get("chance") instanceof JsonPrimitive chance && chance.isNumber()
                    && chance.getAsBigDecimal().signum() > 0 && chance.getAsBigDecimal().compareTo(BigDecimal.ONE) <= 0) {
                generated.add("chance", chance);
            } else {
                problem(path + ".chance", "chance は 0 より大きく 1 以下の数にします: " + stack.get("chance"), "例: \"chance\": 0.1。省略すると、必ずできます");
            }
        }
        return Optional.of(generated);
    }

    /** ランタイムの RecipeTable が読む形。 @param ids {@link Recipes#candidates} が返したもの */
    static JsonObject ingredient(Generation gen, List<String> ids) {
        JsonArray any = new JsonArray();
        ids.forEach(id -> any.add(Recipes.item(gen, id).map(found -> Json.object("item", new JsonPrimitive(found.id())))
                .orElseGet(() -> Json.object("tag", new JsonPrimitive(gen.content().group(id, gen.target()).orElseThrow().id())))));
        return any.size() == 1 ? any.get(0).getAsJsonObject() : Json.object("any", any);
    }

    /** 書いていなければ空。素材の数の上限が 0 の種類かは分からないので、素材が 1 つも無いことは調べない。 */
    private JsonArray fluids(JsonObject json, String name, boolean ingredient) {
        JsonArray generated = new JsonArray();
        String path = "$." + name;
        if (!json.has(name)) {
            return generated;
        }
        if (!(json.get(name) instanceof JsonArray fluids)) {
            problem(path, "\"" + name + "\" は [ ] で並べます", FLUID_EXAMPLE);
            return generated;
        }
        List<String> supported = ingredient ? List.of("fluid", "amount", "consume") : List.of("fluid", "amount");
        for (int i = 0; i < fluids.size(); i++) {
            String at = path + "[" + i + "]";
            if (!(fluids.get(i) instanceof JsonObject fluid) || !(fluid.get("fluid") instanceof JsonPrimitive id) || !id.isString()) {
                problem(at, "液体は { \"fluid\": \"...\", \"amount\": ... } の形で書きます", FLUID_EXAMPLE);
                continue;
            }
            for (String key : fluid.keySet()) {
                if (!supported.contains(key)) {
                    problem(at + "." + key, "項目 \"" + key + "\" には対応していません", "使える項目: " + String.join(", ", supported));
                }
            }
            // MOD が登録した液体の一覧は Java にあって分からないので、登録しているかはランタイムが調べる
            String own = gen.project().id() + ":";
            String known = id.getAsString().matches(own + "[a-z0-9_]+(/[a-z0-9_]+)*") ? id.getAsString() : FLUIDS.get(id.getAsString());
            if (known == null) {
                problem(at + ".fluid", "液体 " + id.getAsString() + " は使えません", "使える液体: cf:water, cf:lava, " + own + "<Fluids.fluid に渡した名前>");
                continue;
            }
            JsonObject converted = Json.object("fluid", new JsonPrimitive(known));
            converted.addProperty("amount", integer(at + ".amount", fluid.get("amount"), 1, Integer.MAX_VALUE, FLUID_EXAMPLE));
            if (fluid.has("consume")) {
                if (!(fluid.get("consume") instanceof JsonPrimitive consume) || !consume.isBoolean()) {
                    problem(at + ".consume", "consume は true か false にします: " + fluid.get("consume"), "false にすると、入っていることだけを求め、減らしません");
                }
                converted.add("consume", fluid.get("consume"));
            }
            generated.add(converted);
        }
        return generated;
    }

    private int integer(String path, JsonElement element, int min, int max, String help) {
        if (element instanceof JsonPrimitive value && value.isNumber()) {
            try {
                int number = value.getAsBigDecimal().intValueExact();
                if (number >= min && number <= max) {
                    return number;
                }
            } catch (ArithmeticException e) {
                // 下で知らせる
            }
        }
        problem(path, path.substring(path.lastIndexOf('.') + 1) + " は " + min + " から " + max + " の整数にします: " + element, help);
        return min;
    }
}
