package net.reiga7953.crossforge2.tck;

import net.reiga7953.crossforge2.api.Id;
import net.reiga7953.crossforge2.api.event.Hand;
import net.reiga7953.crossforge2.api.item.CrossItemStack;
import net.reiga7953.crossforge2.api.item.DataKey;
import net.reiga7953.crossforge2.api.registry.BlockMaterial;
import net.reiga7953.crossforge2.api.world.BlockPosition;
import net.reiga7953.crossforge2.runtime.CrossForgeRuntime;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.UncheckedIOException;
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

    /**
     * ワールドに前回の保存があれば再起動後の確認を、無ければ最初の確認をする。tckCompat と tckSoak のときと、MOD の検査（{@link TckSuite}）があるときは、その手順だけをする。
     *
     * @return 続きの、サーバーの tick をまたぐ手順。すべて終わったら、サーバーを止める
     */
    public static TckSteps run(TckHost host, Path results) throws IOException {
        Files.createDirectories(results);
        stopSpawning(host);
        TckSteps steps = new TckSteps();
        Map<String, Object> machines = new LinkedHashMap<>();
        Map<String, Object> living = new LinkedHashMap<>();
        Map<String, Object> nature = new LinkedHashMap<>();
        Map<String, Object> mobs = new LinkedHashMap<>();
        Map<String, Object> gear = new LinkedHashMap<>();
        Map<String, Object> plants = new LinkedHashMap<>();
        Map<String, Object> projectiles = new LinkedHashMap<>();
        Map<String, Object> equipment = new LinkedHashMap<>();
        Map<String, Object> loot = new LinkedHashMap<>();
        Map<String, Object> enchantments = new LinkedHashMap<>();
        if (TckSuite.FOUND != null) {
            suite(TckSuite.FOUND, host, results, steps);
        } else if (TckCompat.MODE != null) {
            write(results.resolve("compat-" + TckCompat.MODE + ".json"), TckCompat.run(host));
        } else if (Boolean.getBoolean("crossforge.tck.removed")) {
            new TckEquipment(host).removed(steps, machines);
            steps.then(() -> write(results.resolve("removed.json"), machines));
        } else if (TckSuite.SOAK != null) {
            Map<String, Object> soak = new LinkedHashMap<>();
            new TckSoak(host, soak).run(steps, TckSuite.SOAK);
            steps.then(() -> write(results.resolve("soak.json"), soak));
        } else if (host.restore(0)) {
            write(results.resolve("after-restart.json"), afterRestart(host));
            new TckMachines(host, machines).afterRestart(steps);
            new TckBlockEntities(host, machines).afterRestart(steps);
            new TckEnergy(host, machines).afterRestart(steps);
            new TckRecipes(host, machines).afterRestart(steps);
            new TckConnections(host, machines).afterRestart(steps);
            steps.then(() -> write(results.resolve("machines-after-restart.json"), machines));
            Map<String, Object> fluids = new LinkedHashMap<>();
            if (TckFluids.available) {
                new TckFluids(host, fluids).afterRestart(steps);
            }
            steps.then(() -> write(results.resolve("fluids-after-restart.json"), fluids));
            new TckLiving(host, living).afterRestart(steps);
            steps.then(() -> write(results.resolve("living-after-restart.json"), living));
            new TckNature(host, nature).afterRestart(steps);
            steps.then(() -> write(results.resolve("nature-after-restart.json"), nature));
            new TckMobs(host, mobs).afterRestart(steps);
            new TckMobStages(host, mobs).afterRestart(steps);
            steps.then(() -> write(results.resolve("mobs-after-restart.json"), mobs));
            new TckGear(host, gear).afterRestart(steps);
            steps.then(() -> write(results.resolve("gear-after-restart.json"), gear));
            new TckPlants(host, plants).afterRestart(steps);
            steps.then(() -> write(results.resolve("plants-after-restart.json"), plants));
            new TckProjectiles(host, projectiles).afterRestart(steps);
            steps.then(() -> write(results.resolve("projectiles-after-restart.json"), projectiles));
            new TckEquipment(host).afterRestart(steps, equipment, enchantments);
            steps.then(() -> write(results.resolve("equipment-after-restart.json"), equipment));
            steps.then(() -> write(results.resolve("enchantments-after-restart.json"), enchantments));
        } else {
            write(results.resolve("first-run.json"), firstRun(host));
            if (TckModern.isAvailable()) {
                write(results.resolve("modern.json"), TckModern.run(host));
            }
            new TckMachines(host, machines).firstRun(steps);
            new TckBlockEntities(host, machines).firstRun(steps);
            new TckScreens(host, machines).firstRun(steps);
            new TckEnergy(host, machines).firstRun(steps);
            new TckRecipes(host, machines).firstRun(steps);
            new TckContent(host, machines).firstRun(steps);
            new TckConnections(host, machines).firstRun(steps);
            steps.then(() -> write(results.resolve("machines.json"), machines));
            Map<String, Object> fluids = new LinkedHashMap<>();
            if (TckFluids.available) {
                new TckFluids(host, fluids).firstRun(steps);
            }
            steps.then(() -> write(results.resolve("fluids.json"), fluids));
            new TckLiving(host, living).firstRun(steps);
            steps.then(() -> write(results.resolve("living.json"), living));
            new TckNature(host, nature).firstRun(steps);
            steps.then(() -> write(results.resolve("nature.json"), nature));
            new TckMobs(host, mobs).firstRun(steps);
            new TckMobStages(host, mobs).firstRun(steps);
            steps.then(() -> write(results.resolve("mobs.json"), mobs));
            new TckGear(host, gear).firstRun(steps);
            steps.then(() -> write(results.resolve("gear.json"), gear));
            new TckPlants(host, plants).firstRun(steps);
            steps.then(() -> write(results.resolve("plants.json"), plants));
            new TckProjectiles(host, projectiles).firstRun(steps);
            steps.then(() -> write(results.resolve("projectiles.json"), projectiles));
            new TckEquipment(host).firstRun(steps, equipment, loot, enchantments);
            steps.then(() -> write(results.resolve("equipment.json"), equipment));
            steps.then(() -> write(results.resolve("loot.json"), loot));
            steps.then(() -> write(results.resolve("enchantments.json"), enchantments));
        }
        // shortcut: チャンクの生成中に止めると、ゲームの終了処理が進まなくなる（1.21.1 で確認）。2 秒で足りなくなったら、生成の終わりを待つ
        steps.ticks(40);
        return steps;
    }

    /** 平らなワールドにはスライムが湧き、時間のかかる環境では、検査の途中でプレイヤーが倒される。 */
    static void stopSpawning(TckHost host) {
        // 1.21.1 は前の名前、1.21.11 は後の名前。そのターゲットに無いほうは、ログに出るだけ
        host.world().command("gamerule doMobSpawning false");
        host.world().command("gamerule spawn_mobs false");
    }

    private static void suite(TckSuite suite, TckHost host, Path results, TckSteps steps) {
        Map<String, Object> seen = new LinkedHashMap<>();
        suite.on(host, seen);
        String file;
        if (TckSuite.SOAK != null) {
            file = "soak.json";
            suite.soak(steps, TckSuite.SOAK);
        } else if (host.restore(0)) {
            file = "after-restart.json";
            suite.afterRestart(steps);
        } else {
            file = "first-run.json";
            // 次の起動が、再起動後の手順になるようにする
            host.holdNew(TckMod.PROBE);
            host.store(0);
            suite.firstRun(steps);
        }
        steps.then(() -> write(results.resolve(file), seen));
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
        for (Id block : Arrays.asList(TckMod.TIERED, TckMod.CUSTOM)) {
            properties(host, seen, block, "stone_pickaxe", "iron_pickaxe", "iron_shovel");
        }
        properties(host, seen, Id.of(TckWand.MOD, "tile"), "stone_shovel", "iron_shovel", "iron_axe");
        // tile の写しから、道具と音を変えたもの
        properties(host, seen, Id.of(TckWand.MOD, "crate_heavy"), "stone_axe", "iron_axe", "iron_shovel");
        List<String> sounds = new ArrayList<>();
        for (String block : Arrays.asList("pointer", "watcher", "arrow", "hook")) {
            host.holdNew(Id.of(TckWand.MOD, block));
            sounds.add(block + " " + placeSound(host));
            host.breakBlock(1);
        }
        seen.put("properties.sounds", sounds);
        seen.put("content.unusable", unusableContent(host));
        // 対応表のすべてのアイテムのスタックを、Registrar.vanillaItem から作る
        List<String> wrong = new ArrayList<>();
        TckMod.VANILLA_ITEMS.forEach((id, item) -> {
            CrossItemStack made = item.get().stack(1);
            if (!made.itemId().toString().equals(id) || made.count() != 1) {
                wrong.add(id + " -> " + made.itemId() + " x" + made.count());
            }
        });
        seen.put("content.wrongStacks", wrong);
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

        // Showyard を前提にする MOD（annex）が、初期化のときに Showyard のクラスを呼んでいる
        seen.put("guests", new TckWand(host).ask("guests", BlockPosition.of(0, 100, 0)));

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
        for (BlockMaterial material : TckMod.MATERIALS) {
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
    private static void properties(TckHost host, Map<String, Object> seen, Id block, String... tools) {
        List<String> results = new ArrayList<>();
        for (String tool : tools) {
            host.holdNew(block);
            String sound = placeSound(host);
            if (results.isEmpty()) {
                seen.put("properties." + block.path() + ".placeSound", sound);
            }
            host.holdNew(Id.of("minecraft", tool));
            int ticks = Math.round(1 / host.breakProgress(1));
            results.add(tool + " " + ticks + " ticks" + (host.breakBlock(1).isEmpty() ? ", no drop" : ", drops"));
        }
        seen.put("properties." + block.path(), results);
    }

    /** 手のブロックを置いたときの音。1.12.2 の羊毛の音は、名前が違う。 */
    private static String placeSound(TckHost host) {
        host.drainSounds();
        host.rightClickColumn(0);
        return String.join(", ", host.drainSounds()).replace("block.cloth.", "block.wool.");
    }

    /** コンテンツID対応表のうち、このゲームで使えない行。生成した一覧を読むので、行が増えてもこのテストは変わらない。 */
    private static List<String> unusableContent(TckHost host) throws IOException {
        List<String> unusable = new ArrayList<>();
        for (String[] cells : content()) {
            if (!host.hasContent(cells[0], cells[2])) {
                unusable.add(cells[1]);
            }
        }
        return unusable;
    }

    /** コンテンツID対応表の、このターゲットの行。種類、{@code cf:} の ID、このターゲットでの ID の順。 */
    static List<String[]> content() throws IOException {
        String resource = "/crossforge/content/" + CrossForgeRuntime.get().backend().target() + ".tsv";
        List<String[]> table = new ArrayList<>();
        try (BufferedReader rows = new BufferedReader(new InputStreamReader(
                TckScenario.class.getResourceAsStream(resource), StandardCharsets.UTF_8))) {
            for (String row = rows.readLine(); row != null; row = rows.readLine()) {
                table.add(row.split("\t", -1));
            }
        }
        return table;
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
    static void write(Path file, Map<String, Object> seen) {
        StringBuilder text = new StringBuilder("{\n");
        String separator = "";
        for (Map.Entry<String, Object> entry : seen.entrySet()) {
            text.append(separator).append("  ").append(json(entry.getKey())).append(": ").append(json(entry.getValue()));
            separator = ",\n";
        }
        try {
            Files.write(file, text.append("\n}\n").toString().getBytes(StandardCharsets.UTF_8));
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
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
