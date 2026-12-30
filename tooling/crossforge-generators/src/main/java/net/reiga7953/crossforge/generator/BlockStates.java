package net.reiga7953.crossforge.generator;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonPrimitive;
import net.reiga7953.crossforge.generator.NeutralResources.Kind;
import net.reiga7953.crossforge.generator.NeutralResources.Resource;
import net.reiga7953.crossforge.project.Diagnostic;

import java.io.IOException;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Pattern;

/**
 * ブロックの状態ごとのモデル（設計書 26 章「見た目の中立形式」）。
 * Java に書いた状態の一覧は分からないので、{@code when} と {@code rotate} の属性名がブロックにあるかは調べられない。
 *
 * @param flattened 1.13 以降の書き方か。1.12.2 では、モデルの参照に block/ を付けず、状態の無いブロックの名前が違う
 */
record BlockStates(boolean flattened) implements Generator {
    /** 北向きに作ったモデルを、その向きに回す角度。バニラのオブザーバーと同じ。 */
    private record Turn(String direction, int x, int y) {
    }

    /** 前の 4 つが水平。 */
    private static final List<Turn> TURNS = List.of(new Turn("north", 0, 0), new Turn("south", 0, 180), new Turn("west", 0, 270),
            new Turn("east", 0, 90), new Turn("down", 90, 0), new Turn("up", 270, 0));
    // BlockProperty の名前と値の形
    private static final Pattern PROPERTY = Pattern.compile("[a-z0-9_]+");
    private static final Pattern BOOLEAN = Pattern.compile("true|false");
    private static final Pattern INTEGER = Pattern.compile("0|[1-9][0-9]*");

    @Override
    public void generate(Generation gen) throws IOException {
        for (Resource model : gen.resources().all(Kind.BLOCK_MODEL)) {
            if (!gen.resources().has(Kind.BLOCK_STATE, model.name())) {
                // 状態を持たないブロックは、モデルを 1 つ指すだけになる
                write(gen, model.name(), "variants", Json.object(flattened ? "" : "normal", variant(gen, model.name())));
            }
        }
        for (Resource state : gen.resources().all(Kind.BLOCK_STATE)) {
            if (!gen.resources().has(Kind.BLOCK_MODEL, state.name()) && !gen.resources().has(Kind.ITEM_MODEL, state.name())) {
                error(gen, state.location(), "ブロック '" + state.name() + "' のアイテムの見た目が分かりません",
                        "ファイル名はブロックの登録名にします。合っていれば、同じ名前のモデルを models/block/ か models/item/ に置きます");
            }
            write(gen, state.name(), "multipart", multipart(gen, state, state.json()));
        }
    }

    private static void write(Generation gen, String name, String form, JsonElement content) throws IOException {
        gen.files().write(gen.assets("blockstates/" + name + ".json"), Json.text(Json.object(form, content)));
    }

    /** blockstate からのモデルの参照。 */
    private JsonObject variant(Generation gen, String model) {
        JsonObject variant = new JsonObject();
        variant.addProperty("model", gen.project().id() + (flattened ? ":block/" : ":") + model);
        return variant;
    }

    /** 誤りは診断に記録する。1 つでもあれば生成全体が失敗するので、戻り値は使われない。 */
    private JsonArray multipart(Generation gen, Resource state, JsonObject json) {
        JsonArray parts = new JsonArray();
        Json.onlyKeys(gen, state, json, "CF1306", "rotate", "models");
        String facing = null;
        List<Turn> turns = TURNS.subList(0, 1);
        if (json.has("rotate")) {
            if (json.get("rotate") instanceof JsonObject rotate && rotate.size() == 1 && (rotate.has("horizontal") || rotate.has("direction"))
                    && PROPERTY.matcher(string(rotate.entrySet().iterator().next().getValue())).matches()) {
                facing = string(rotate.entrySet().iterator().next().getValue());
                turns = rotate.has("horizontal") ? TURNS.subList(0, 4) : TURNS;
            } else {
                error(gen, state.at("rotate"), "rotate の書き方が違います: " + json.get("rotate"),
                        "BlockProperty.horizontal の状態（4 方向）なら { \"horizontal\": \"状態の名前\" }、BlockProperty.direction の状態（6 方向）なら { \"direction\": \"状態の名前\" } と書きます");
            }
        }
        if (!(json.get("models") instanceof JsonArray models) || models.isEmpty()) {
            error(gen, state.at("models"), "models に、モデルを 1 つ以上並べた配列が必要です",
                    "例: \"models\": [ { \"model\": \"" + gen.project().id() + ":" + state.name() + "\" } ]");
            return parts;
        }
        Map<String, String> types = new HashMap<>();
        for (JsonElement element : models) {
            if (!(element instanceof JsonObject entry)) {
                error(gen, state.at("models"), "models の要素は { } で書きます: " + element,
                        "例: { \"when\": { \"active\": \"true\" }, \"model\": \"" + gen.project().id() + ":" + state.name() + "\" }");
                continue;
            }
            Json.onlyKeys(gen, state, entry, "CF1306", "when", "model");
            String model = model(gen, state, entry);
            JsonObject when = when(gen, state, entry, facing, types);
            for (Turn turn : turns) {
                JsonObject condition = when.deepCopy();
                if (facing != null) {
                    condition.addProperty(facing, turn.direction());
                }
                JsonObject apply = variant(gen, model);
                if (turn.x() != 0) {
                    apply.addProperty("x", turn.x());
                }
                if (turn.y() != 0) {
                    apply.addProperty("y", turn.y());
                }
                JsonObject part = new JsonObject();
                // ゲームは空の when を受け付けない
                if (!condition.isEmpty()) {
                    part.add("when", condition);
                }
                part.add("apply", apply);
                parts.add(part);
            }
        }
        return parts;
    }

    private static String model(Generation gen, Resource state, JsonObject entry) {
        String model = string(entry.get("model"));
        String prefix = gen.project().id() + ":";
        if (!model.startsWith(prefix)) {
            error(gen, state.at(model.isEmpty() ? "model" : model), "model は \"" + prefix + "...\" の形の文字列で指定します: " + entry.get("model"),
                    "使うモデルを src/common/resources/crossforge/models/block/ に置き、拡張子を除いた名前を書きます");
            return "";
        }
        String name = model.substring(prefix.length());
        if (!gen.resources().has(Kind.BLOCK_MODEL, name)) {
            error(gen, state.at(model), "モデルがありません: " + model,
                    "src/common/resources/crossforge/models/block/" + name + ".json に置きます");
        }
        return name;
    }

    /** @param types このファイルでここまでに出た、属性名ごとの値の型 */
    private static JsonObject when(Generation gen, Resource state, JsonObject entry, String facing, Map<String, String> types) {
        if (!entry.has("when")) {
            return new JsonObject();
        }
        if (!(entry.get("when") instanceof JsonObject when) || when.isEmpty()) {
            error(gen, state.at("when"), "when には、状態の名前と値を 1 つ以上書きます: " + entry.get("when"),
                    "例: \"when\": { \"active\": \"true\" }。いつも出すモデルなら when を消します");
            return new JsonObject();
        }
        for (String property : when.keySet()) {
            String value = string(when.get(property));
            String type = BOOLEAN.matcher(value).matches() ? "真偽値" : INTEGER.matcher(value).matches() ? "整数"
                    : TURNS.stream().anyMatch(turn -> turn.direction().equals(value)) ? "向き" : null;
            if (!PROPERTY.matcher(property).matches()) {
                error(gen, state.at(property), "状態の名前に使えるのは、小文字、数字、アンダースコアだけです: " + property,
                        "BlockProperty に付けた名前をそのまま書きます");
            } else if (property.equals(facing)) {
                error(gen, state.at("when"), "rotate に使う状態 '" + property + "' は when に書けません",
                        "rotate を消して向きごとに when で書き分けるか、when から外します");
            } else if (type == null) {
                error(gen, state.at(property), "when の '" + property + "' の値が違います: " + when.get(property),
                        "引用符で囲んだ文字列で書きます。使える値: \"true\"、\"false\"、\"0\" のような 0 以上の整数、\"north\"、\"south\"、\"west\"、\"east\"、\"up\"、\"down\"");
            } else if (!type.equals(types.computeIfAbsent(property, key -> type))) {
                error(gen, state.at(property), "when の '" + property + "' に、" + types.get(property) + "と" + type + "が混ざっています",
                        "1 つの状態の値は、どの when でも同じ型にします");
            }
        }
        return when;
    }

    /** 文字列でなければ空。 */
    private static String string(JsonElement value) {
        return value instanceof JsonPrimitive primitive && primitive.isString() ? primitive.getAsString() : "";
    }

    private static void error(Generation gen, String location, String message, String help) {
        gen.diagnostics().add(Diagnostic.error("CF1306", message, location, help));
    }
}
