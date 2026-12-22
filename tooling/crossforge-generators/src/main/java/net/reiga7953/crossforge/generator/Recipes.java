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
import java.util.ArrayList;
import java.util.EnumSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;

/** クラフトレシピ。素材は中立ID（cf:...）か、この MOD のアイテムで指定する。 */
enum Recipes implements Generator {
    /** 1.12 の JSON レシピ。素材はメタデータ値と鉱石辞書で表す。 */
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
            json.addProperty("ore", group.oredict());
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
    },
    /** 1.21 と 1.21.1 のデータパック形式。素材は {"item": ID} か {"tag": タグ} で表す。 */
    DATA_PACK_1_21 {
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
            return DATA_PACK.result(item);
        }
    },
    /** 1.21.2 以降のデータパック形式。素材は ID の文字列か、# を付けたタグで表す。 */
    DATA_PACK {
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
    };

    /** 1.12.2 のレシピで、どのメタデータ値でもよいことを表す値。 */
    private static final long ANY_META = 32767;
    private static final Set<ContentDb.Kind> MATERIALS = EnumSet.of(ContentDb.Kind.ITEM, ContentDb.Kind.GROUP);

    abstract String path(Generation gen, String name);

    abstract JsonElement ingredient(ItemRef item);

    abstract JsonElement ingredient(GroupRef group);

    abstract JsonObject result(ItemRef item);

    @Override
    public void generate(Generation gen) throws IOException {
        StringBuilder stacks = new StringBuilder();
        for (NeutralResources.Resource recipe : gen.resources().all(NeutralResources.Kind.RECIPE)) {
            JsonObject json = recipe.json();
            if (!Json.hasType(gen, recipe, json, "crossforge:shaped")) {
                continue;
            }
            if (!(json.get("pattern") instanceof JsonArray pattern) || !(json.get("key") instanceof JsonObject key)
                    || !(json.get("result") instanceof JsonObject result)) {
                gen.diagnostics().add(Diagnostic.error("CF1303", "pattern、key、result が必要です", recipe.location(),
                        "例: \"pattern\": [\"I\"], \"key\": { \"I\": \"cf:stick\" }, \"result\": { \"item\": \"" + gen.project().id() + ":...\" }"));
                continue;
            }
            Diagnostic shape = checkShape(recipe, pattern, key);
            if (shape != null) {
                gen.diagnostics().add(shape);
                continue;
            }
            JsonObject keys = new JsonObject();
            for (String symbol : key.keySet()) {
                String id = Json.string(gen, recipe, key, symbol);
                if (id != null) {
                    item(gen, id).map(this::ingredient)
                            .or(() -> group(gen, id, recipe).map(this::ingredient))
                            .ifPresentOrElse(ingredient -> keys.add(symbol, ingredient), () -> gen.reportUnresolved(id, recipe, MATERIALS));
                }
            }
            String resultId = Json.string(gen, recipe, result, "item");
            Optional<ItemRef> resultItem = resultId == null ? Optional.empty() : item(gen, resultId);
            if (resultItem.isEmpty()) {
                if (resultId != null) {
                    gen.reportUnresolved(resultId, recipe, Set.of(ContentDb.Kind.ITEM));
                }
                continue;
            }
            int count = count(result);
            if (count == 0) {
                gen.diagnostics().add(Diagnostic.error("CF1303", "result の count は 1 から 64 の整数にします: " + result.get("count"),
                        recipe.at("count"), "例: \"count\": 4。省略すると 1"));
                continue;
            }
            if (count > 1) {
                stacks.append(recipe.name()).append('=').append(resultItem.get().item()).append(' ').append(count).append('\n');
            }
            JsonObject generatedResult = result(resultItem.get());
            generatedResult.addProperty("count", count);

            JsonObject generated = new JsonObject();
            generated.addProperty("type", "minecraft:crafting_shaped");
            generated.add("pattern", pattern);
            generated.add("key", keys);
            generated.add("result", generatedResult);
            gen.files().write(path(gen, recipe.name()), Json.text(generated));
        }
        // MOD のアイテムの上限はコードで決まるので、ランタイムが登録のあとで照らす（CF2104）。ID はこのターゲットでのもの
        if (stacks.length() > 0) {
            gen.files().write("generated/resources/META-INF/crossforge/" + gen.project().id() + "/recipe-results.properties",
                    "# レシピの名前=作るアイテム 個数\n" + stacks);
        }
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

    private static Optional<ItemRef> item(Generation gen, String id) {
        return id.startsWith(gen.project().id() + ":") ? Optional.of(new ItemRef(id, null)) : gen.content().item(id, gen.target());
    }

    private static Optional<GroupRef> group(Generation gen, String id, NeutralResources.Resource recipe) {
        Optional<GroupRef> group = gen.content().group(id, gen.target());
        group.filter(found -> !found.vanilla()).ifPresent(found -> gen.diagnostics().add(Diagnostic.warning("CF1305",
                "'" + id + "' に当たるバニラのアイテムは " + gen.target() + " にありません。ほかの MOD が '" + found.name()
                        + "' を登録していないと、このレシピは使えません", recipe.at(id),
                "全ターゲットのバニラにある素材に替えるか、素材を足す MOD が必要なことを利用者に知らせます")));
        return group;
    }
}
