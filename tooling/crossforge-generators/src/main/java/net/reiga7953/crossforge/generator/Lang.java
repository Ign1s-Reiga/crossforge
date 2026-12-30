package net.reiga7953.crossforge.generator;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import net.reiga7953.crossforge.project.Diagnostic;

import java.io.IOException;
import java.util.Map;

/** 翻訳。定数の名前は targets.toml の rules.lang の値と対応する。中立形式のキーは現代版と同じ item、block、entity のどれかと、.&lt;MOD ID&gt;.&lt;パス&gt;。 */
enum Lang implements Generator {
    /** 1.12.2 の key=value 形式。名前のキーには .name が付き、ブロックは tile で始まる。 */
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
                String key = key(entry.getKey(), gen.project().id());
                text.append(key).append('=').append(value).append('\n');
                // item.mymod.dagger.uses は、dagger/uses の名前とも、dagger の説明とも読めるので、元のキーでも書く
                if (!key.equals(entry.getKey()) && entry.getKey().chars().filter(c -> c == '.').count() > 2) {
                    text.append(entry.getKey()).append('=').append(value).append('\n');
                }
            }
            gen.files().write(gen.assets("lang/" + lang.name() + ".lang"), text.toString());
        }

        private static String key(String neutral, String modId) {
            if (neutral.startsWith("block." + modId + ".")) {
                return "tile" + neutral.substring("block".length()) + ".name";
            }
            return neutral.startsWith("item." + modId + ".") || neutral.startsWith("entity." + modId + ".") ? neutral + ".name" : neutral;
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
