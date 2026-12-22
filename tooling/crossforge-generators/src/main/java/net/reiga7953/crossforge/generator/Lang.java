package net.reiga7953.crossforge.generator;

import com.google.gson.JsonObject;

import java.io.IOException;

/** 翻訳。中立形式のキーは現代版と同じ item.&lt;MOD ID&gt;.&lt;パス&gt; と block.&lt;MOD ID&gt;.&lt;パス&gt;。 */
enum Lang implements Generator {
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
