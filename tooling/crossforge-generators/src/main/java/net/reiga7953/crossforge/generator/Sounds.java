package net.reiga7953.crossforge.generator;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import net.reiga7953.crossforge.content.ContentDb;

import java.io.IOException;
import java.util.Optional;
import java.util.Set;

/** sounds.json。対応しているのは、バニラの音声を別名で使う crossforge:alias だけ。 */
record Sounds() implements Generator {
    @Override
    public void generate(Generation gen) throws IOException {
        JsonObject events = new JsonObject();
        for (NeutralResources.Resource sound : gen.resources().all(NeutralResources.Kind.SOUND)) {
            JsonObject json = sound.json();
            String source = Json.hasType(gen, sound, json, "crossforge:alias") ? Json.string(gen, sound, json, "sound") : null;
            if (source == null) {
                continue;
            }
            Optional<String> vanilla = gen.content().sound(source, gen.target());
            if (vanilla.isEmpty()) {
                gen.reportUnresolved(source, sound, Set.of(ContentDb.Kind.SOUND));
                continue;
            }
            JsonObject entry = new JsonObject();
            entry.addProperty("name", vanilla.get());
            entry.addProperty("type", "event");
            JsonArray entries = new JsonArray();
            entries.add(entry);
            events.add(sound.name(), Json.object("sounds", entries));
        }
        if (!events.isEmpty()) {
            gen.files().write(gen.assets("sounds.json"), Json.text(events));
        }
    }
}
