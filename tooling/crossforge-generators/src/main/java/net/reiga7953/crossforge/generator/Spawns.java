package net.reiga7953.crossforge.generator;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.google.gson.JsonPrimitive;
import net.reiga7953.crossforge.generator.NeutralResources.Kind;
import net.reiga7953.crossforge.generator.NeutralResources.Resource;
import net.reiga7953.crossforge.project.Diagnostic;

import java.io.IOException;
import java.util.List;

/**
 * 生き物の自然の湧き。1.18.2 までは CrossForge のランタイムが一覧を読んでバイオームに足し、1.19 からはローダーが読む JSON も書く。
 *
 * @param format       {@code biome_modifier} の JSON の形。none は書かない、min-max は minCount と maxCount、count は 26.3 からの count
 * @param loader       JSON の名前空間。NeoForge 1.20.1 は forge
 * @param tagNamespace 平原、山、雪原のタグの名前空間
 */
record Spawns(String format, String loader, String tagNamespace) implements Generator {
    private static final String EXAMPLE = "例: { \"mob\": \"%s:fowl\", \"habitat\": \"mountains\", \"weight\": 8, \"min\": 2, \"max\": 4, \"rarity\": 10 }";
    /** 前提MODの SimpleMobs と MobType にも、同じ名前がある。 */
    private static final List<String> HABITATS = List.of("plains", "mountains", "snowy");

    @Override
    public void generate(Generation gen) throws IOException {
        StringBuilder list = new StringBuilder();
        for (Resource spawn : gen.resources().all(Kind.SPAWN)) {
            JsonObject json = spawn.json();
            Json.onlyKeys(gen, spawn, json, "CF1308", "mob", "habitat", "weight", "min", "max", "rarity");
            String mob = text(json, "mob");
            String prefix = gen.project().id() + ":";
            if (!mob.startsWith(prefix) || !gen.resources().has(Kind.ENTITY_MODEL, mob.substring(prefix.length()))) {
                problem(gen, spawn, "mob", "mob には、entity_models/ にモデルのある、この MOD の生き物を書きます: " + json.get("mob"));
            }
            String habitat = text(json, "habitat");
            if (!HABITATS.contains(habitat)) {
                problem(gen, spawn, "habitat", "habitat に書けるのは " + String.join("、", HABITATS) + " のどれかです: " + json.get("habitat"));
            }
            int weight = integer(gen, spawn, json, "weight", 1, 100);
            int min = integer(gen, spawn, json, "min", 1, 8);
            int max = integer(gen, spawn, json, "max", min, 8);
            int rarity = json.has("rarity") ? integer(gen, spawn, json, "rarity", 1, 1_000) : 1;
            list.append("%s=%s %s %d %d %d%s\n".formatted(spawn.name(), mob, habitat, weight, min, max, rarity == 1 ? "" : " " + rarity));
            if (!format.equals("none")) {
                gen.files().write(gen.data(loader + "/biome_modifier/" + spawn.name() + ".json"), Json.text(modifier(mob, habitat, weight, min, max)));
            }
        }
        if (!list.isEmpty()) {
            gen.files().write(gen.metaInf("spawns.properties"), "# 名前=生き物 場所 重み 数の下限 数の上限 まれさ（1 なら書かない）\n" + list);
        }
    }

    JsonObject modifier(String mob, String habitat, int weight, int min, int max) {
        JsonObject spawner = new JsonObject();
        spawner.addProperty("type", mob);
        spawner.addProperty("weight", weight);
        if (format.equals("min-max")) {
            spawner.addProperty("minCount", min);
            spawner.addProperty("maxCount", max);
        } else if (min == max) {
            spawner.addProperty("count", min);
        } else {
            JsonObject count = new JsonObject();
            count.addProperty("type", "minecraft:uniform");
            count.addProperty("min_inclusive", min);
            count.addProperty("max_inclusive", max);
            spawner.add("count", count);
        }
        JsonArray spawners = new JsonArray();
        spawners.add(spawner);
        JsonObject modifier = new JsonObject();
        modifier.addProperty("type", loader + ":add_spawns");
        modifier.addProperty("biomes", "#" + tagNamespace + ":is_" + (habitat.equals("mountains") ? "mountain" : habitat));
        modifier.add("spawners", spawners);
        return modifier;
    }

    private static String text(JsonObject json, String key) {
        return json.get(key) instanceof JsonPrimitive value && value.isString() ? value.getAsString() : "";
    }

    private static int integer(Generation gen, Resource spawn, JsonObject json, String key, int min, int max) {
        if (json.get(key) instanceof JsonPrimitive value && value.isNumber()) {
            try {
                int number = value.getAsBigDecimal().intValueExact();
                if (number >= min && number <= max) {
                    return number;
                }
            } catch (ArithmeticException e) {
                // 下で知らせる
            }
        }
        problem(gen, spawn, key, key + " は " + min + " から " + max + " の整数にします: " + json.get(key));
        return min;
    }

    private static void problem(Generation gen, Resource spawn, String key, String message) {
        gen.diagnostics().add(Diagnostic.error("CF1308", message, spawn.at(key), EXAMPLE.formatted(gen.project().id())));
    }
}
