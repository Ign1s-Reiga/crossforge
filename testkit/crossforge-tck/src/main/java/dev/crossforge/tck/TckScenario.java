package dev.crossforge.tck;

import dev.crossforge.api.Id;
import dev.crossforge.api.item.CrossItemStack;
import dev.crossforge.api.item.DataKey;
import dev.crossforge.runtime.CrossForgeRuntime;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** 全ターゲットで同じ手順。観測結果を JSON に書き出す。 */
public final class TckScenario {
    private static final Id HAMMER = Id.of("examplemod", "copper_hammer");
    private static final String IRON = "minecraft:iron_ingot";
    private static final String STICK = "minecraft:stick";

    private TckScenario() {
    }

    /** ワールドに前回の保存があれば再起動後の確認を、無ければ最初の確認をする。 */
    public static void run(TckHost host, Path results) throws IOException {
        Files.createDirectories(results);
        if (host.restore(0)) {
            write(results.resolve("after-restart.json"), afterRestart(host));
        } else {
            write(results.resolve("first-run.json"), firstRun(host));
        }
    }

    private static Map<String, Object> firstRun(TckHost host) {
        Map<String, Object> seen = new LinkedHashMap<>();
        seen.put("craft", host.craft(
                IRON, IRON, IRON,
                IRON, STICK, IRON,
                "", STICK, ""));

        host.holdNew(HAMMER);
        seen.put("hammer.new.count", host.held().count());
        seen.put("hammer.new.damage", host.held().damage());
        seen.put("hammer.new.maxDamage", host.held().maxDamage());
        seen.put("hammer.new.uses", uses(host.held()));

        host.drainSounds();
        for (int i = 0; i < 3; i++) {
            host.rightClick();
        }
        seen.put("hammer.used3.damage", host.held().damage());
        seen.put("hammer.used3.uses", uses(host.held()));
        List<String> sounds = new ArrayList<>(host.drainSounds());
        sounds.removeIf(sound -> !sound.startsWith(HAMMER.namespace() + ":"));
        seen.put("hammer.used3.sounds", sounds);
        host.store(0);

        host.holdNew(HAMMER);
        int uses = 0;
        while (!host.held().isEmpty() && uses < 1000) {
            host.rightClick();
            uses++;
        }
        seen.put("hammer.usesUntilBroken", uses);

        host.holdNew(TckMod.PROBE);
        seen.put("probe.default", TckMod.describe(host.held()));
        TckMod.fill(host.held());
        seen.put("probe.set", TckMod.describe(host.held()));
        TckMod.clear(host.held());
        seen.put("probe.removed", TckMod.describe(host.held()));
        TckMod.fill(host.held());
        host.store(1);
        return seen;
    }

    private static Map<String, Object> afterRestart(TckHost host) {
        Map<String, Object> seen = new LinkedHashMap<>();
        seen.put("hammer.damage", host.held().damage());
        seen.put("hammer.uses", uses(host.held()));
        host.restore(1);
        seen.put("probe", TckMod.describe(host.held()));
        return seen;
    }

    private static Object uses(CrossItemStack stack) {
        DataKey<?> key = CrossForgeRuntime.get().dataKey(Id.of("examplemod", "uses"));
        return stack.get(key);
    }

    /** 期待値のファイルと 1 文字ずつ比べるため、書式を固定して自前で書く。 */
    static void write(Path file, Map<String, Object> seen) throws IOException {
        StringBuilder text = new StringBuilder("{\n");
        String separator = "";
        for (Map.Entry<String, Object> entry : seen.entrySet()) {
            text.append(separator).append("  ").append(json(entry.getKey())).append(": ").append(json(entry.getValue()));
            separator = ",\n";
        }
        Files.write(file, text.append("\n}\n").toString().getBytes(StandardCharsets.UTF_8));
    }

    private static String json(Object value) {
        if (value instanceof List) {
            List<String> items = new ArrayList<>();
            ((List<?>) value).forEach(item -> items.add(json(item)));
            return "[" + String.join(", ", items) + "]";
        }
        return value instanceof String ? '"' + ((String) value).replace("\\", "\\\\").replace("\"", "\\\"") + '"' : String.valueOf(value);
    }
}
