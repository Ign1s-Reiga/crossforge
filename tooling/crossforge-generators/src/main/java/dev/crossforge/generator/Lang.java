package dev.crossforge.generator;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import dev.crossforge.project.Diagnostic;

import java.io.IOException;
import java.util.Map;

/** 翻訳。中立形式のキーは現代版と同じ item.&lt;MOD ID&gt;.&lt;パス&gt;。 */
enum Lang implements Generator {
    /** 1.13 より前の key=value 形式。アイテム名のキーには .name が付く。 */
    PROPERTIES {
        @Override
        void write(Generation gen, NeutralResources.Resource lang, JsonObject entries) throws IOException {
            StringBuilder text = new StringBuilder();
            for (Map.Entry<String, JsonElement> entry : entries.entrySet()) {
                String value = entry.getValue().getAsString();
                if (value.indexOf('\n') >= 0) {
                    gen.diagnostics().add(Diagnostic.error("CF1303",
                            entry.getKey() + " は改行を含むため、" + gen.target() + " の .lang では表せません", lang.location()));
                }
                boolean itemName = entry.getKey().startsWith("item." + gen.project().id() + ".");
                text.append(entry.getKey()).append(itemName ? ".name=" : "=").append(value).append('\n');
            }
            gen.files().write(gen.assets("lang/" + lang.name() + ".lang"), text.toString());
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
