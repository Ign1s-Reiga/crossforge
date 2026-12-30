package net.reiga7953.crossforge.generator;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import net.reiga7953.crossforge.project.Diagnostic;

import java.util.List;

/** JSON の読み書きの補助。 */
final class Json {
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().disableHtmlEscaping().create();

    private Json() {
    }

    static String text(JsonElement json) {
        return GSON.toJson(json) + "\n";
    }

    static JsonObject object(String key, JsonElement value) {
        JsonObject object = new JsonObject();
        object.add(key, value);
        return object;
    }

    /** 文字列の項目を読む。無いか文字列でなければ CF1303 を記録して null を返す。 */
    static String string(Generation gen, NeutralResources.Resource resource, JsonObject json, String key) {
        JsonElement value = json.get(key);
        if (value == null || !value.isJsonPrimitive() || !value.getAsJsonPrimitive().isString()) {
            gen.diagnostics().add(Diagnostic.error("CF1303", "文字列の項目 \"" + key + "\" が必要です", resource.at(key),
                    "例: \"" + key + "\": \"...\""));
            return null;
        }
        return value.getAsString();
    }

    /** supported に無い項目を、書き間違いとして記録する。 */
    static void onlyKeys(Generation gen, NeutralResources.Resource resource, JsonObject json, String code, String... supported) {
        for (String key : json.keySet()) {
            if (!List.of(supported).contains(key)) {
                gen.diagnostics().add(Diagnostic.error(code, "項目 \"" + key + "\" には対応していません", resource.at(key),
                        "使える項目: " + String.join(", ", supported)));
            }
        }
    }

    /** "type" が対応しているものかを調べる。違えば CF1303 を記録する。 */
    static boolean hasType(Generation gen, NeutralResources.Resource resource, JsonObject json, String... supported) {
        String type = string(gen, resource, json, "type");
        if (type == null) {
            return false;
        }
        if (List.of(supported).contains(type)) {
            return true;
        }
        gen.diagnostics().add(Diagnostic.error("CF1303", "type '" + type + "' には対応していません", resource.at(type),
                "使える値: " + String.join(", ", supported)));
        return false;
    }
}
