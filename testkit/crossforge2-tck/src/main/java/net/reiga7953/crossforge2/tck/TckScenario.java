package net.reiga7953.crossforge2.tck;

import net.reiga7953.crossforge2.api.Id;
import net.reiga7953.crossforge2.api.event.Hand;
import net.reiga7953.crossforge2.api.item.CrossItemStack;
import net.reiga7953.crossforge2.api.item.DataKey;
import net.reiga7953.crossforge2.api.registry.BlockMaterial;
import net.reiga7953.crossforge2.runtime.CrossForgeRuntime;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** 全ターゲットで同じ手順。観測結果を JSON に書き出す。 */
public final class TckScenario {
    private static final Id HAMMER = Id.of("examplemod", "copper_hammer");
    private static final String IRON = "minecraft:iron_ingot";
    private static final String STICK = "minecraft:stick";
    private static final Id BELL = Id.of("examplemod", "copper_bell");
    private static final List<String> TOOLS = Arrays.asList("iron_pickaxe", "iron_axe", "iron_shovel", "stick");

    private TckScenario() {
    }

    /** ワールドに前回の保存があれば再起動後の確認を、無ければ最初の確認をする。tckCompat のときは、その手順だけをする。 */
    public static void run(TckHost host, Path results) throws IOException {
        Files.createDirectories(results);
        if (TckCompat.MODE != null) {
            write(results.resolve("compat-" + TckCompat.MODE + ".json"), TckCompat.run(host));
        } else if (host.restore(0)) {
            write(results.resolve("after-restart.json"), afterRestart(host));
        } else {
            write(results.resolve("first-run.json"), firstRun(host));
            if (TckModern.isAvailable()) {
                write(results.resolve("modern.json"), TckModern.run(host));
            }
        }
    }

    private static Map<String, Object> firstRun(TckHost host) throws IOException {
        Map<String, Object> seen = new LinkedHashMap<>();
        seen.put("craft", host.craft(
                IRON, IRON, IRON,
                IRON, STICK, IRON,
                "", STICK, ""));

        seen.put("craft.bell", host.craft(
                "", STICK, "",
                IRON, IRON, IRON,
                IRON, "", IRON));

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
        seen.put("hammer.used3.sounds", modSounds(host));
        // 耐久が減っていても素材として使える
        seen.put("craft.bellFromUsedHammer", host.craft(
                TckHost.HELD, "", "",
                "minecraft:iron_block", "", "",
                "", "", ""));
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

        for (Id id : Arrays.asList(HAMMER, BELL, TckMod.NESTED)) {
            host.holdNew(id);
            seen.put("nameKey." + id.path(), host.nameKey());
        }
        hands(host, seen);
        edges(host, seen);
        bell(host, seen);
        materials(host, seen);
        properties(host, seen);
        seen.put("content.unusable", unusableContent(host));
        // TCK の MOD の recipe-results.properties。上限の内にある行と、読めない行がある
        List<String> checked = new ArrayList<>();
        for (String recipe : CrossForgeRuntime.get().checkedRecipes()) {
            if (recipe.startsWith(TckMod.MOD_ID + ":")) {
                checked.add(recipe);
            }
        }
        // MOD のアイテムは初期化の中で、バニラのアイテムはあとで調べるので、順に意味は無い
        checked.sort(null);
        seen.put("recipes.checked", checked);

        // 再起動後の確認のために残しておく
        host.holdNew(BELL);
        host.rightClickColumn(0);
        return seen;
    }

    private static void hands(TckHost host, Map<String, Object> seen) {
        host.useHand(Hand.OFF_HAND);
        host.holdNew(TckMod.PROBE);
        host.rightClick();
        seen.put("offHand.hand", TckMod.lastHand.name());
        host.holdNew(HAMMER);
        host.rightClick();
        seen.put("offHand.hammer.uses", uses(host.held()));
        seen.put("offHand.hammer.damage", host.held().damage());
        host.holdNothing();
        host.useHand(Hand.MAIN_HAND);
    }

    /** 耐久の増減の端と、空のスタック。 */
    private static void edges(TckHost host, Map<String, Object> seen) {
        host.holdNew(TckMod.FRAGILE);
        seen.put("damage.repaired", damage(host, 10, -4));
        seen.put("damage.repairedTooMuch", damage(host, -100));
        seen.put("damage.tooMuch", damage(host, 1000));
        host.holdWorn(TckMod.FRAGILE);
        seen.put("damage.noneOnWorn", damage(host, 0));
        host.holdNew(TckMod.PROBE);
        seen.put("damage.withoutDurability", damage(host, 1));

        host.holdNothing();
        TckMod.fill(host.held());
        TckMod.clear(host.held());
        TckMod.fill(host.held());
        seen.put("empty", host.held().itemId() + " x" + host.held().count() + " " + TckMod.describe(host.held()));
    }

    /** 手のアイテムの耐久を順に変える。 @return 最後の変更で壊れたか、残った個数、減った耐久 */
    private static String damage(TckHost host, int... amounts) {
        boolean[] broken = {false};
        TckMod.onUse = use -> {
            for (int amount : amounts) {
                broken[0] = use.stack().damage(amount, use.player());
            }
        };
        host.rightClick();
        TckMod.onUse = use -> { };
        return broken[0] + " x" + host.held().count() + " " + host.held().damage();
    }

    private static void bell(TckHost host, Map<String, Object> seen) {
        host.holdNew(BELL);
        host.rightClickColumn(0);
        seen.put("bell.placed", host.blockAt(1));
        seen.put("bell.itemsLeft", host.held().count());
        seen.put("bell.explosionResistance", host.explosionResistance(1));

        host.drainSounds();
        host.holdNew(HAMMER);
        host.rightClickColumn(1);
        seen.put("bell.hammered.uses", uses(host.held()));
        seen.put("bell.hammered.damage", host.held().damage());
        seen.put("bell.hammered.sounds", modSounds(host));

        // ほかの MOD のアイテムは、CrossForge では登録できない形の ID を持つことがある
        host.holdForeign();
        host.rightClickColumn(1);
        seen.put("bell.foreignItem", host.held().itemId().toString());

        host.holdNew(HAMMER);
        host.sneak(true);
        host.rightClickColumn(1);
        host.sneak(false);
        seen.put("bell.sneaking.uses", uses(host.held()));
        seen.put("bell.ignored.sounds", modSounds(host));

        // PASS を返したら、手に持っているブロックの設置に進む
        host.holdNew(BELL);
        host.rightClickColumn(1);
        seen.put("bell.passed.placed", host.blockAt(2));
        seen.put("bell.passed.sounds", modSounds(host));

        host.holdNew(Id.parse("minecraft:stick"));
        seen.put("bell.brokenWithStick", host.breakBlock(2));
        host.holdNew(Id.parse("minecraft:iron_pickaxe"));
        seen.put("bell.brokenWithPickaxe", host.breakBlock(1));
        seen.put("bell.afterBreak", host.blockAt(1));
    }

    /** 材質ごとに、道具による掘る速さとドロップの有無を調べる。 */
    private static void materials(TckHost host, Map<String, Object> seen) {
        for (BlockMaterial material : BlockMaterial.values()) {
            List<String> results = new ArrayList<>();
            for (String tool : TOOLS) {
                host.holdNew(TckMod.blockId(material));
                host.rightClickColumn(0);
                host.holdNew(Id.of("minecraft", tool));
                int ticks = Math.round(1 / host.breakProgress(1));
                results.add(tool + " " + ticks + " ticks" + (host.breakBlock(1).isEmpty() ? ", no drop" : ", drops"));
            }
            seen.put("material." + material, results);
        }
    }

    /** 個別に指定した性質。置いたときの音と、道具ごとの掘る速さとドロップの有無を調べる。 */
    private static void properties(TckHost host, Map<String, Object> seen) {
        for (Id block : Arrays.asList(TckMod.TIERED, TckMod.CUSTOM)) {
            List<String> results = new ArrayList<>();
            for (String tool : Arrays.asList("stone_pickaxe", "iron_pickaxe", "iron_shovel")) {
                host.holdNew(block);
                host.drainSounds();
                host.rightClickColumn(0);
                if (results.isEmpty()) {
                    seen.put("properties." + block.path() + ".placeSound", String.join(", ", host.drainSounds()));
                }
                host.holdNew(Id.of("minecraft", tool));
                int ticks = Math.round(1 / host.breakProgress(1));
                results.add(tool + " " + ticks + " ticks" + (host.breakBlock(1).isEmpty() ? ", no drop" : ", drops"));
            }
            seen.put("properties." + block.path(), results);
        }
    }

    /** コンテンツID対応表のうち、このゲームで使えない行。生成した一覧を読むので、行が増えてもこのテストは変わらない。 */
    private static List<String> unusableContent(TckHost host) throws IOException {
        String resource = "/crossforge/content/" + CrossForgeRuntime.get().backend().target() + ".tsv";
        List<String> unusable = new ArrayList<>();
        try (BufferedReader rows = new BufferedReader(new InputStreamReader(
                TckScenario.class.getResourceAsStream(resource), StandardCharsets.UTF_8))) {
            for (String row = rows.readLine(); row != null; row = rows.readLine()) {
                String[] cells = row.split("\t", -1);
                if (!host.hasContent(cells[0], cells[2])) {
                    unusable.add(cells[1]);
                }
            }
        }
        return unusable;
    }

    /** テストMOD が鳴らした音だけを取り出す。ブロックの設置音などは除く。 */
    private static List<String> modSounds(TckHost host) {
        List<String> sounds = new ArrayList<>(host.drainSounds());
        sounds.removeIf(sound -> !sound.startsWith(HAMMER.namespace() + ":"));
        return sounds;
    }

    /** 2 回目の起動は crossforge.strict を有効にしているので、窓口の検査が入っても動作が変わらないことも確かめる。 */
    private static Map<String, Object> afterRestart(TckHost host) {
        Map<String, Object> seen = new LinkedHashMap<>();
        seen.put("hammer.damage", host.held().damage());
        seen.put("hammer.uses", uses(host.held()));
        host.rightClick();
        host.rightClickColumn(1);
        seen.put("strict.hammer.damage", host.held().damage());
        seen.put("strict.hammer.uses", uses(host.held()));
        seen.put("strict.hammer.sounds", modSounds(host));
        host.restore(1);
        seen.put("probe", TckMod.describe(host.held()));
        seen.put("bell", host.blockAt(1));
        host.rightClick();
        seen.put("strict.retainedWrapper", TckMod.useRetained());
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
