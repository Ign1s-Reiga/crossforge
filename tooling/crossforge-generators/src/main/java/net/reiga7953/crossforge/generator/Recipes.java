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
import java.util.EnumSet;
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
            JsonObject generatedResult = result(resultItem.get());
            generatedResult.add("count", result.has("count") ? result.get("count") : new JsonPrimitive(1));

            JsonObject generated = new JsonObject();
            generated.addProperty("type", "minecraft:crafting_shaped");
            generated.add("pattern", pattern);
            generated.add("key", keys);
            generated.add("result", generatedResult);
            gen.files().write(path(gen, recipe.name()), Json.text(generated));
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
