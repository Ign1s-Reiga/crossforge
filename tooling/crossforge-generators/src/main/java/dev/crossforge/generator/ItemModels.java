package dev.crossforge.generator;

import com.google.gson.JsonObject;
import dev.crossforge.project.Diagnostic;

import java.io.IOException;
import java.nio.file.Files;

/**
 * アイテムモデルとテクスチャ。
 *
 * @param textureFolder   アイテムのテクスチャの置き場所。1.13 より前は items、以降は item
 * @param itemDefinitions モデルを選ぶ assets/&lt;id&gt;/items/*.json が要るか（1.21.4 以降）
 */
record ItemModels(String textureFolder, boolean itemDefinitions) implements Generator {
    @Override
    public void generate(Generation gen) throws IOException {
        for (NeutralResources.Resource model : gen.resources().all(NeutralResources.Kind.ITEM_MODEL)) {
            JsonObject json = model.json();
            if (!Json.hasType(gen, model, json, "crossforge:generated", "crossforge:handheld")) {
                continue;
            }
            String texture = Json.string(gen, model, json, "texture");
            if (texture == null) {
                continue;
            }
            String prefix = gen.project().id() + ":";
            if (!texture.startsWith(prefix)) {
                gen.diagnostics().add(Diagnostic.error("CF1303", "texture は \"" + prefix + "...\" の形で指定します: " + texture, model.location()));
                continue;
            }
            String textureName = texture.substring(prefix.length());
            if (!gen.resources().has(NeutralResources.Kind.TEXTURE, "item/" + textureName)) {
                gen.diagnostics().add(Diagnostic.warning("CF1304", "テクスチャがありません: " + texture, model.location(),
                        "src/common/resources/crossforge/textures/item/" + textureName + ".png に置きます"));
            }
            JsonObject textures = new JsonObject();
            textures.addProperty("layer0", prefix + textureFolder + "/" + textureName);
            JsonObject generated = new JsonObject();
            generated.addProperty("parent", "minecraft:item/" + json.get("type").getAsString().substring("crossforge:".length()));
            generated.add("textures", textures);
            gen.files().write(gen.assets("models/item/" + model.name() + ".json"), Json.text(generated));

            if (itemDefinitions) {
                JsonObject definition = new JsonObject();
                definition.addProperty("type", "minecraft:model");
                definition.addProperty("model", prefix + "item/" + model.name());
                gen.files().write(gen.assets("items/" + model.name() + ".json"), Json.text(Json.object("model", definition)));
            }
        }
        for (NeutralResources.Resource texture : gen.resources().all(NeutralResources.Kind.TEXTURE)) {
            String name = texture.name().replaceFirst("^item/", textureFolder + "/");
            gen.files().write(gen.assets("textures/" + name + ".png"), Files.readAllBytes(texture.file()));
        }
    }
}
