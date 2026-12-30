package net.reiga7953.crossforge.generator;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonPrimitive;
import net.reiga7953.crossforge.generator.NeutralResources.Kind;
import net.reiga7953.crossforge.generator.NeutralResources.Resource;
import net.reiga7953.crossforge.project.Diagnostic;

import java.io.IOException;
import java.nio.file.Files;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * アイテムとブロックのモデル、テクスチャ。
 *
 * @param itemDefinitions モデルを選ぶ assets/&lt;id&gt;/items/*.json が要るか（1.21.4 以降）
 * @param renderType     絵の透ける所を透かすのに、モデルに render_type が要るか（1.19 から 1.21.11。前後の版では、ランタイムかゲームが決める）
 */
record Models(boolean itemDefinitions, boolean renderType) implements Generator {
    /** バニラの item/generated が持つ layer0 から layer4 まで。 */
    private static final int MAX_LAYERS = 5;
    private static final List<String> FACES = List.of("down", "up", "north", "south", "west", "east");

    @Override
    public void generate(Generation gen) throws IOException {
        for (Resource model : gen.resources().all(Kind.ITEM_MODEL)) {
            JsonObject json = model.json();
            if (Json.hasType(gen, model, json, "crossforge:generated", "crossforge:handheld")) {
                if (json.has("layers")) {
                    JsonObject layers = layers(gen, model, json);
                    if (layers != null) {
                        gen.files().write(gen.assets("models/item/" + model.name() + ".json"), Json.text(model(json, "item", layers)));
                        writeItemDefinition(gen, model.name(), "item/" + model.name(), layers.size());
                    }
                    continue;
                }
                String texture = texture(gen, model, json, "texture", "item");
                if (texture != null) {
                    gen.files().write(gen.assets("models/item/" + model.name() + ".json"), Json.text(model(json, "item", "layer0", texture)));
                    writeItemDefinition(gen, model.name(), "item/" + model.name(), 0);
                }
            }
        }
        for (Resource model : gen.resources().all(Kind.BLOCK_MODEL)) {
            JsonObject json = model.json();
            if (Json.hasType(gen, model, json, "crossforge:cube_all", "crossforge:cube", "crossforge:boxes", "crossforge:cross")) {
                JsonObject generated = switch (json.get("type").getAsString()) {
                    case "crossforge:cube" -> cube(gen, model, json);
                    case "crossforge:boxes" -> boxes(gen, model, json);
                    case "crossforge:cross" -> cross(gen, model, json);
                    default -> {
                        String texture = texture(gen, model, json, "texture", "block");
                        yield texture == null ? null : model(json, "block", "all", texture);
                    }
                };
                if (generated != null) {
                    gen.files().write(gen.assets("models/block/" + model.name() + ".json"), Json.text(generated));
                    writeBlockItem(gen, model.name(), json);
                }
            }
        }
        for (Resource texture : gen.resources().all(Kind.TEXTURE)) {
            gen.files().write(gen.assets("textures/" + texture.name() + ".png"), Files.readAllBytes(texture.file()));
        }
    }

    /** バニラのひな形に、テクスチャを 1 枚はめたモデル。 */
    private static JsonObject model(JsonObject neutral, String folder, String slot, String texture) {
        JsonObject textures = new JsonObject();
        textures.addProperty(slot, texture);
        return model(neutral, folder, textures);
    }

    private static JsonObject model(JsonObject neutral, String folder, JsonObject textures) {
        JsonObject model = new JsonObject();
        model.addProperty("parent", "minecraft:" + folder + "/" + neutral.get("type").getAsString().substring("crossforge:".length()));
        model.add("textures", textures);
        return model;
    }

    /** 重ねる絵。{@code layer0} から順の参照。使えなければ診断を記録して null を返す。 */
    private static JsonObject layers(Generation gen, Resource model, JsonObject json) {
        Json.onlyKeys(gen, model, json, "CF1303", "type", "layers");
        if (!(json.get("layers") instanceof JsonArray names) || names.isEmpty() || names.size() > MAX_LAYERS
                || !names.asList().stream().allMatch(name -> name instanceof JsonPrimitive text && text.isString())) {
            gen.diagnostics().add(Diagnostic.error("CF1303", "layers には、テクスチャの名前を、下の層から順に 1 から " + MAX_LAYERS + " 個並べます", model.at("layers"),
                    "例: \"layers\": [\"" + gen.project().id() + ":pickaxe_handle\", \"" + gen.project().id() + ":pickaxe_head\"]"));
            return null;
        }
        JsonObject textures = new JsonObject();
        for (JsonElement name : names) {
            String texture = texture(gen, model, name.getAsString(), "layers", "item");
            if (texture != null) {
                textures.addProperty("layer" + textures.size(), texture);
            }
        }
        return textures.size() == names.size() ? textures : null;
    }

    /** 草花のように、2 枚の板を斜めに交わらせた形。 */
    private JsonObject cross(Generation gen, Resource model, JsonObject json) {
        Json.onlyKeys(gen, model, json, "CF1303", "type", "texture");
        String texture = texture(gen, model, json, "texture", "block");
        if (texture == null) {
            return null;
        }
        JsonObject generated = model(json, "block", "cross", texture);
        if (renderType) {
            generated.addProperty("render_type", "minecraft:cutout");
        }
        return generated;
    }

    /** 面ごとにテクスチャを選べる立方体。 */
    private static JsonObject cube(Generation gen, Resource model, JsonObject json) {
        Json.onlyKeys(gen, model, json, "CF1303", "type", "texture", "textures");
        Map<String, String> faces = faces(gen, model, json);
        if (faces == null) {
            return null;
        }
        JsonObject textures = new JsonObject();
        // 壊したときの粒子。書かないと、ゲームは欠けた画像を使う。前の面を使うのはバニラのかまどと同じ
        textures.addProperty("particle", faces.get("north"));
        faces.forEach(textures::addProperty);
        JsonObject generated = new JsonObject();
        generated.addProperty("parent", "minecraft:block/cube");
        generated.add("textures", textures);
        return generated;
    }

    /** 箱を並べた形。画像は、箱の位置と大きさに合う部分が使われる。 */
    private static JsonObject boxes(Generation gen, Resource model, JsonObject json) {
        Json.onlyKeys(gen, model, json, "CF1303", "type", "boxes");
        if (!(json.get("boxes") instanceof JsonArray boxes) || boxes.isEmpty()) {
            gen.diagnostics().add(Diagnostic.error("CF1303", "boxes に、箱を 1 つ以上並べた配列が必要です", model.at("boxes"), boxExample(gen)));
            return null;
        }
        Map<String, String> variables = new LinkedHashMap<>();
        JsonObject textures = new JsonObject();
        JsonArray elements = new JsonArray();
        for (JsonElement element : boxes) {
            if (!(element instanceof JsonObject box) || !isBox(box.get("from"), box.get("to"))) {
                gen.diagnostics().add(Diagnostic.error("CF1303", "箱の from と to は、0 から 16 の数を 3 つ（x、y、z）並べ、どれも from を to より小さくします: " + element,
                        model.at("boxes"), boxExample(gen)));
                continue;
            }
            Json.onlyKeys(gen, model, box, "CF1303", "from", "to", "texture", "textures");
            Map<String, String> chosen = faces(gen, model, box);
            if (chosen == null) {
                continue;
            }
            if (!textures.has("particle")) {
                textures.addProperty("particle", chosen.get("north"));
            }
            JsonObject faces = new JsonObject();
            chosen.forEach((name, texture) -> {
                String variable = variables.computeIfAbsent(texture, key -> "texture" + variables.size());
                textures.addProperty(variable, texture);
                JsonObject face = new JsonObject();
                face.addProperty("texture", "#" + variable);
                // ブロックの端に接する面は、隣のブロックに隠れたら描かない
                if (touchesEdge(box, name)) {
                    face.addProperty("cullface", name);
                }
                faces.add(name, face);
            });
            JsonObject generated = new JsonObject();
            generated.add("from", box.get("from"));
            generated.add("to", box.get("to"));
            generated.add("faces", faces);
            elements.add(generated);
        }
        JsonObject generated = new JsonObject();
        generated.addProperty("parent", "minecraft:block/block");
        generated.add("textures", textures);
        generated.add("elements", elements);
        return generated;
    }

    private static String boxExample(Generation gen) {
        return "例: \"boxes\": [ { \"from\": [5, 0, 5], \"to\": [11, 16, 11], \"texture\": \"" + gen.project().id() + ":...\" } ]";
    }

    private static boolean isBox(JsonElement from, JsonElement to) {
        if (!(from instanceof JsonArray low) || !(to instanceof JsonArray high) || low.size() != 3 || high.size() != 3) {
            return false;
        }
        for (int axis = 0; axis < 3; axis++) {
            if (!(low.get(axis) instanceof JsonPrimitive a) || !a.isNumber() || !(high.get(axis) instanceof JsonPrimitive b) || !b.isNumber()
                    || a.getAsDouble() < 0 || b.getAsDouble() > 16 || a.getAsDouble() >= b.getAsDouble()) {
                return false;
            }
        }
        return true;
    }

    private static boolean touchesEdge(JsonObject box, String face) {
        JsonArray from = box.getAsJsonArray("from");
        JsonArray to = box.getAsJsonArray("to");
        return switch (face) {
            case "down" -> from.get(1).getAsDouble() == 0;
            case "up" -> to.get(1).getAsDouble() == 16;
            case "north" -> from.get(2).getAsDouble() == 0;
            case "south" -> to.get(2).getAsDouble() == 16;
            case "west" -> from.get(0).getAsDouble() == 0;
            default -> to.get(0).getAsDouble() == 16;
        };
    }

    /** 6 面のテクスチャ。textures に書いた面はそれを、残りの面は texture を使う。使えなければ診断を記録して null を返す。 */
    private static Map<String, String> faces(Generation gen, Resource model, JsonObject json) {
        JsonObject textures = new JsonObject();
        if (json.has("textures")) {
            if (!(json.get("textures") instanceof JsonObject chosen)) {
                gen.diagnostics().add(Diagnostic.error("CF1303", "textures は、面の名前とテクスチャの組を { } で囲んで書きます", model.at("textures"),
                        "例: \"textures\": { \"north\": \"" + gen.project().id() + ":...\" }"));
                return null;
            }
            textures = chosen;
            Json.onlyKeys(gen, model, textures, "CF1303", FACES.toArray(String[]::new));
        }
        Map<String, String> faces = new LinkedHashMap<>();
        for (String face : FACES) {
            if (!textures.has(face) && !json.has("texture")) {
                gen.diagnostics().add(Diagnostic.error("CF1303", "面 \"" + face + "\" のテクスチャがありません", model.location(),
                        "textures に \"" + face + "\" を足すか、残りの面に使う \"texture\" を書きます。面の名前: " + String.join(", ", FACES)));
                continue;
            }
            String texture = textures.has(face) ? texture(gen, model, textures, face, "block") : texture(gen, model, json, "texture", "block");
            if (texture != null) {
                faces.put(face, texture);
            }
        }
        return faces.size() == FACES.size() ? faces : null;
    }

    /** 中立のテクスチャ名 "modid:名前" を、ターゲットでの参照に直す。使えなければ診断を記録して null を返す。 */
    private static String texture(Generation gen, Resource model, JsonObject json, String key, String folder) {
        String texture = Json.string(gen, model, json, key);
        return texture == null ? null : texture(gen, model, texture, key, folder);
    }

    private static String texture(Generation gen, Resource model, String texture, String key, String folder) {
        String prefix = gen.project().id() + ":";
        if (!texture.startsWith(prefix)) {
            gen.diagnostics().add(Diagnostic.error("CF1303", key + " は \"" + prefix + "...\" の形で指定します: " + texture, model.at(texture),
                    "バニラのテクスチャは名前がバージョンで違うため、使う画像を src/common/resources/crossforge/textures/" + folder + "/ に置きます"));
            return null;
        }
        String name = texture.substring(prefix.length());
        if (!gen.resources().has(Kind.TEXTURE, folder + "/" + name)) {
            gen.diagnostics().add(Diagnostic.warning("CF1304", "テクスチャがありません: " + texture, model.at(texture),
                    "src/common/resources/crossforge/textures/" + folder + "/" + name + ".png に置きます"));
        }
        return prefix + folder + "/" + name;
    }

    /** ブロックのアイテムは、同じ名前のアイテムモデルが書かれていない限り、ブロックと同じ見た目にする。交わる板は、手に持つと厚みが無く見えるので、1 枚の絵にする。 */
    private void writeBlockItem(Generation gen, String name, JsonObject json) throws IOException {
        if (gen.resources().has(Kind.ITEM_MODEL, name)) {
            return;
        }
        JsonObject model = new JsonObject();
        if (json.get("type").getAsString().equals("crossforge:cross")) {
            model.addProperty("parent", "minecraft:item/generated");
            model.add("textures", Json.object("layer0", new JsonPrimitive(json.get("texture").getAsString().replace(":", ":block/"))));
        } else {
            model.addProperty("parent", gen.project().id() + ":block/" + name);
        }
        gen.files().write(gen.assets("models/item/" + name + ".json"), Json.text(model));
        writeItemDefinition(gen, name, "item/" + name, 0);
    }

    /** @param tints 色を付ける層の数。色は、ランタイムがスタックの custom_model_data に書く */
    private void writeItemDefinition(Generation gen, String name, String model, int tints) throws IOException {
        if (itemDefinitions) {
            JsonObject definition = new JsonObject();
            definition.addProperty("type", "minecraft:model");
            definition.addProperty("model", gen.project().id() + ":" + model);
            if (tints > 0) {
                JsonArray colors = new JsonArray();
                for (int layer = 0; layer < tints; layer++) {
                    JsonObject color = new JsonObject();
                    color.addProperty("type", "minecraft:custom_model_data");
                    color.addProperty("index", layer);
                    color.addProperty("default", 0xFFFFFF);
                    colors.add(color);
                }
                definition.add("tints", colors);
            }
            gen.files().write(gen.assets("items/" + name + ".json"), Json.text(Json.object("model", definition)));
        }
    }
}
