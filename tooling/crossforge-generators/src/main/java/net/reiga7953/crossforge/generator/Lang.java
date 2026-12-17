package net.reiga7953.crossforge.generator;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import net.reiga7953.crossforge.project.Diagnostic;

import java.io.IOException;
import java.util.Map;

/** 翻訳。中立形式のキーは現代版と同じ item.&lt;MOD ID&gt;.&lt;パス&gt; と block.&lt;MOD ID&gt;.&lt;パス&gt;。 */
enum Lang implements Generator {
    /** 1.13 より前の key=value 形式。名前のキーには .name が付き、ブロックは tile で始まる。 */
    PROPERTIES {
        @Override
        void write(Generation gen, NeutralResources.Resource lang, JsonObject entries) throws IOException {
            StringBuilder text = new StringBuilder();
            for (Map.Entry<String, JsonElement> entry : entries.entrySet()) {
                String value = entry.getValue().getAsString();
                if (value.indexOf('\n') >= 0) {
                    gen.diagnostics().add(Diagnostic.error("CF1303",
                            entry.getKey() + " は改行を含むため、" + gen.target() + " の .lang では表せません", lang.at(entry.getKey()),
                            "改行を使わず、複数のキーに分けます"));
                }
                text.append(key(entry.getKey(), gen.project().id())).append('=').append(value).append('\n');
            }
            gen.files().write(gen.assets("lang/" + lang.name() + ".lang"), text.toString());
        }

        private static String key(String neutral, String modId) {
            if (neutral.startsWith("block." + modId + ".")) {
                return "tile" + neutral.substring("block".length()) + ".name";
            }
            return neutral.startsWith("item." + modId + ".") ? neutral + ".name" : neutral;
        }
    },
    JSON {
        @Override
        void write(Generation gen, NeutralResources.Resource lang, JsonObject entries) throws IOException {
            gen.files().write(gen.assets("lang/" + lang.name() + ".json"), Json.text(entries));
        }
    };

    abstract void write(Generation gen, NeutralResources.Resource lang, JsonObject entries) throws IOException;

    @Override
    public void generate(Generation gen) throws IOException {
        for (NeutralResources.Resource lang : gen.resources().all(NeutralResources.Kind.LANG)) {
            JsonObject entries = lang.json();
            boolean valid = true;
            for (String key : entries.keySet()) {
                valid &= Json.string(gen, lang, entries, key) != null;
            }
            if (valid) {
                write(gen, lang, entries);
            }
        }
    }
}
