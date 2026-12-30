package net.reiga7953.crossforge.generator;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonPrimitive;
import net.reiga7953.crossforge.project.Diagnostic;

import java.io.IOException;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.Set;

/** 鉱石の塊と鉱脈、草花の群れ。どのターゲットでも同じ一覧にし、CrossForge のランタイムが読んでチャンクに書く。上限は、ランタイムの OreBlobs、OreVein、PlantPatches と同じ。 */
final class Ores implements Generator {
    private static final String EXAMPLE = "例: { \"type\": \"crossforge:blob\", \"block\": \"%s:tin_ore\", \"size\": 8, \"count\": 10, \"min_y\": 0, \"max_y\": 63 }";
    private static final String VEIN_EXAMPLE = "例: { \"type\": \"crossforge:vein\", \"spacing\": 96, \"chance\": 0.5, \"radius\": 12, \"thickness\": 6, \"density\": 0.3, "
            + "\"min_y\": 10, \"max_y\": 60, \"blocks\": [{ \"block\": \"%s:tin_ore\", \"weight\": 5 }] }";
    private static final String PATCH_EXAMPLE = "例: { \"type\": \"crossforge:patch\", \"block\": \"%s:amber_tuft\", \"chance\": 0.1, \"count\": 8 }";
    /** すべてのバージョンのオーバーワールドで、石がある高さ。 */
    private static final int MAX_Y = 127;

    @Override
    public void generate(Generation gen) throws IOException {
        StringBuilder list = new StringBuilder();
        for (NeutralResources.Resource ore : gen.resources().all(NeutralResources.Kind.ORE)) {
            JsonObject json = ore.json();
            if (json.get("type") instanceof JsonPrimitive type && type.getAsString().equals("crossforge:vein")) {
                list.append(vein(gen, ore, json));
                continue;
            }
            if (!Json.hasType(gen, ore, json, "crossforge:blob")) {
                continue;
            }
            Json.onlyKeys(gen, ore, json, "CF1303", "type", "block", "size", "count", "min_y", "max_y");
            String block = Json.string(gen, ore, json, "block");
            if (block != null) {
                checkBlock(gen, ore.at("block"), block, EXAMPLE);
            }
            int size = integer(gen, ore.at("size"), json, "size", 1, 64, "塊 1 つのブロックの数です", EXAMPLE);
            int count = integer(gen, ore.at("count"), json, "count", 1, 64, "1 つのチャンクに作る塊の数です", EXAMPLE);
            int minY = integer(gen, ore.at("min_y"), json, "min_y", 0, MAX_Y, "塊ができるいちばん下の高さです", EXAMPLE);
            int maxY = integer(gen, ore.at("max_y"), json, "max_y", minY, MAX_Y, "塊ができるいちばん上の高さです", EXAMPLE);
            list.append("%s=%s %d %d %d %d\n".formatted(ore.name(), block, size, count, minY, maxY));
        }
        for (NeutralResources.Resource plant : gen.resources().all(NeutralResources.Kind.PLANT)) {
            JsonObject json = plant.json();
            if (gen.resources().has(NeutralResources.Kind.ORE, plant.name())) {
                gen.diagnostics().add(Diagnostic.error("CF1303", "ores/ にも、同じ名前のファイルがあります: " + plant.name(), plant.location(),
                        "名前は場所を決めるのに使うので、片方のファイルの名前を変えます"));
            } else if (Json.hasType(gen, plant, json, "crossforge:patch")) {
                list.append(patch(gen, plant, json));
            }
        }
        if (!list.isEmpty()) {
            gen.files().write(gen.metaInf("ores.properties"), "# 鉱石の名前=ブロック 大きさ 回数 高さの下限 高さの上限\n" + list);
        }
    }

    private static String patch(Generation gen, NeutralResources.Resource plant, JsonObject json) {
        Json.onlyKeys(gen, plant, json, "CF1303", "type", "block", "chance", "count");
        String block = Json.string(gen, plant, json, "block");
        if (block != null) {
            checkBlock(gen, plant.at("block"), block, PATCH_EXAMPLE);
        }
        int chance = millionths(gen, plant, json, "chance", "1 つのチャンクに群れができる割合です", PATCH_EXAMPLE);
        int count = integer(gen, plant.at("count"), json, "count", 1, 32, "群れ 1 つで、置いてみる回数です", PATCH_EXAMPLE);
        return "%s=patch %s %d %d\n".formatted(plant.name(), block, chance, count);
    }

    private static String vein(Generation gen, NeutralResources.Resource ore, JsonObject json) {
        Json.onlyKeys(gen, ore, json, "CF1303", "type", "spacing", "chance", "radius", "thickness", "density", "min_y", "max_y", "blocks");
        int spacing = integer(gen, ore.at("spacing"), json, "spacing", 16, 1024, "この大きさの正方形の区画ごとに、多くて 1 つの鉱脈ができます", VEIN_EXAMPLE);
        int chance = millionths(gen, ore, json, "chance", "1 つの区画に鉱脈ができる割合です", VEIN_EXAMPLE);
        int radius = integer(gen, ore.at("radius"), json, "radius", 1, 32, "鉱脈の、横に広がる長さです", VEIN_EXAMPLE);
        int thickness = integer(gen, ore.at("thickness"), json, "thickness", 1, 32, "鉱脈の、いちばん厚い所の高さです", VEIN_EXAMPLE);
        int density = millionths(gen, ore, json, "density", "鉱脈の中の石のうち、鉱石に替わる割合です", VEIN_EXAMPLE);
        int minY = integer(gen, ore.at("min_y"), json, "min_y", 0, MAX_Y, "鉱脈ができるいちばん下の高さです", VEIN_EXAMPLE);
        int maxY = integer(gen, ore.at("max_y"), json, "max_y", minY + thickness - 1, MAX_Y, "鉱脈ができるいちばん上の高さで、厚さが収まるようにします", VEIN_EXAMPLE);
        String line = "%s=vein %d %d %d %d %d %d %d".formatted(ore.name(), spacing, chance, radius, thickness, density, minY, maxY);
        if (!(json.get("blocks") instanceof JsonArray blocks) || blocks.isEmpty() || blocks.size() > 16) {
            gen.diagnostics().add(Diagnostic.error("CF1303", "blocks には、1 から 16 個を [ ] で並べます", ore.at("blocks"), VEIN_EXAMPLE.formatted(gen.project().id())));
            return line + "\n";
        }
        for (int i = 0; i < blocks.size(); i++) {
            String at = "$.blocks[" + i + "]";
            if (!(blocks.get(i) instanceof JsonObject entry) || !entry.keySet().equals(Set.of("block", "weight"))
                    || !(entry.get("block") instanceof JsonPrimitive block) || !block.isString()) {
                gen.diagnostics().add(Diagnostic.error("CF1303", "鉱石は { \"block\": \"...\", \"weight\": ... } の形で書きます: " + blocks.get(i), ore.atPath(at),
                        VEIN_EXAMPLE.formatted(gen.project().id())));
                continue;
            }
            checkBlock(gen, ore.atPath(at + ".block"), block.getAsString(), VEIN_EXAMPLE);
            line += " " + block.getAsString() + "*" + integer(gen, ore.atPath(at + ".weight"), entry, "weight", 1, 1000, "ほかの鉱石と比べた、選ばれやすさです", VEIN_EXAMPLE);
        }
        return line + "\n";
    }

    private static void checkBlock(Generation gen, String at, String block, String example) {
        if (!block.matches(gen.project().id() + ":[a-z0-9_]+(/[a-z0-9_]+)*")) {
            gen.diagnostics().add(Diagnostic.error("CF1303", "block には、この MOD のブロックを書きます: " + block, at,
                    "Registrar.block に渡した名前に \"" + gen.project().id() + ":\" を付けます。" + example.formatted(gen.project().id())));
        }
    }

    /** 0 より大きく 1 以下の小数を、100 万分のいくつかにする。ランタイムは整数だけで計算する。 */
    private static int millionths(Generation gen, NeutralResources.Resource ore, JsonObject json, String key, String meaning, String example) {
        if (json.get(key) instanceof JsonPrimitive value && value.isNumber() && value.getAsBigDecimal().compareTo(BigDecimal.ONE) <= 0) {
            int parts = value.getAsBigDecimal().movePointRight(6).setScale(0, RoundingMode.HALF_UP).intValue();
            if (parts > 0) {
                return parts;
            }
        }
        gen.diagnostics().add(Diagnostic.error("CF1303", key + " は 0.000001 から 1 の数にします: " + json.get(key), ore.at(key),
                meaning + "。" + example.formatted(gen.project().id())));
        return 1;
    }

    private static int integer(Generation gen, String at, JsonObject json, String key, int min, int max, String meaning, String example) {
        JsonElement element = json.get(key);
        if (element instanceof JsonPrimitive value && value.isNumber()) {
            try {
                int number = value.getAsBigDecimal().intValueExact();
                if (number >= min && number <= max) {
                    return number;
                }
            } catch (ArithmeticException e) {
                // 下で知らせる
            }
        }
        gen.diagnostics().add(Diagnostic.error("CF1303", key + " は " + min + " から " + max + " の整数にします: " + element, at,
                meaning + "。" + example.formatted(gen.project().id())));
        return min;
    }
}
