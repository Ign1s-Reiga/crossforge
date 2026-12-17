package net.reiga7953.crossforge.generator;

import com.google.gson.JsonObject;
import net.reiga7953.crossforge.generator.NeutralResources.Kind;
import net.reiga7953.crossforge.generator.NeutralResources.Resource;
import net.reiga7953.crossforge.project.Diagnostic;

import java.io.IOException;
import java.nio.file.Files;

/**
 * アイテムとブロックのモデル、blockstate、テクスチャ。
 *
 * @param flattened       1.13 以降の配置か。テクスチャのフォルダ名（items と item）と、状態の無い blockstate の書き方が変わる
 * @param itemDefinitions モデルを選ぶ assets/&lt;id&gt;/items/*.json が要るか（1.21.4 以降）
 */
record Models(boolean flattened, boolean itemDefinitions) implements Generator {
    @Override
    public void generate(Generation gen) throws IOException {
        for (Resource model : gen.resources().all(Kind.ITEM_MODEL)) {
            JsonObject json = model.json();
            if (Json.hasType(gen, model, json, "crossforge:generated", "crossforge:handheld")) {
                String texture = texture(gen, model, json, "item");
                if (texture != null) {
                    gen.files().write(gen.assets("models/item/" + model.name() + ".json"), Json.text(model(json, "item", "layer0", texture)));
                    writeItemDefinition(gen, model.name(), "item/" + model.name());
                }
            }
        }
        for (Resource model : gen.resources().all(Kind.BLOCK_MODEL)) {
            JsonObject json = model.json();
            if (Json.hasType(gen, model, json, "crossforge:cube_all")) {
                String texture = texture(gen, model, json, "block");
                if (texture != null) {
                    gen.files().write(gen.assets("models/block/" + model.name() + ".json"), Json.text(model(json, "block", "all", texture)));
                    writeBlockState(gen, model.name());
                    writeBlockItem(gen, model.name());
                }
            }
        }
        for (Resource texture : gen.resources().all(Kind.TEXTURE)) {
            String name = flattened ? texture.name() : texture.name().replaceFirst("^(item|block)/", "$1s/");
            gen.files().write(gen.assets("textures/" + name + ".png"), Files.readAllBytes(texture.file()));
        }
    }

    /** バニラのひな形に、テクスチャを 1 枚はめたモデル。 */
    private static JsonObject model(JsonObject neutral, String folder, String slot, String texture) {
        JsonObject textures = new JsonObject();
        textures.addProperty(slot, texture);
        JsonObject model = new JsonObject();
        model.addProperty("parent", "minecraft:" + folder + "/" + neutral.get("type").getAsString().substring("crossforge:".length()));
        model.add("textures", textures);
        return model;
    }

    /** 中立のテクスチャ名 "modid:名前" を、ターゲットでの参照に直す。使えなければ診断を記録して null を返す。 */
    private String texture(Generation gen, Resource model, JsonObject json, String folder) {
        String texture = Json.string(gen, model, json, "texture");
        if (texture == null) {
            return null;
        }
        String prefix = gen.project().id() + ":";
        if (!texture.startsWith(prefix)) {
            gen.diagnostics().add(Diagnostic.error("CF1303", "texture は \"" + prefix + "...\" の形で指定します: " + texture, model.at(texture),
                    "バニラのテクスチャは名前がバージョンで違うため、使う画像を src/common/resources/crossforge/textures/" + folder + "/ に置きます"));
            return null;
        }
        String name = texture.substring(prefix.length());
        if (!gen.resources().has(Kind.TEXTURE, folder + "/" + name)) {
            gen.diagnostics().add(Diagnostic.warning("CF1304", "テクスチャがありません: " + texture, model.at(texture),
                    "src/common/resources/crossforge/textures/" + folder + "/" + name + ".png に置きます"));
        }
        return prefix + folder + (flattened ? "/" : "s/") + name;
    }

    /** 状態を持たないブロックなので、モデルを 1 つ指すだけの blockstate になる。 */
    private void writeBlockState(Generation gen, String name) throws IOException {
        JsonObject variant = new JsonObject();
        variant.addProperty("model", gen.project().id() + ":" + (flattened ? "block/" : "") + name);
        JsonObject variants = Json.object(flattened ? "" : "normal", variant);
        gen.files().write(gen.assets("blockstates/" + name + ".json"), Json.text(Json.object("variants", variants)));
    }

    /** ブロックのアイテムは、同じ名前のアイテムモデルが書かれていない限り、ブロックと同じ見た目にする。 */
    private void writeBlockItem(Generation gen, String name) throws IOException {
        if (gen.resources().has(Kind.ITEM_MODEL, name)) {
            return;
        }
        JsonObject model = new JsonObject();
        model.addProperty("parent", gen.project().id() + ":block/" + name);
        gen.files().write(gen.assets("models/item/" + name + ".json"), Json.text(model));
        writeItemDefinition(gen, name, "item/" + name);
    }

    private void writeItemDefinition(Generation gen, String name, String model) throws IOException {
        if (itemDefinitions) {
            JsonObject definition = new JsonObject();
            definition.addProperty("type", "minecraft:model");
            definition.addProperty("model", gen.project().id() + ":" + model);
            gen.files().write(gen.assets("items/" + name + ".json"), Json.text(Json.object("model", definition)));
        }
    }
}
